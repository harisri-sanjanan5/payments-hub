package com.aurenor.payments.validation;

import com.aurenor.payments.domain.AccountRef;
import com.aurenor.payments.domain.PaymentInstruction;
import com.aurenor.payments.domain.identifiers.AbaRoutingNumber;
import com.aurenor.payments.domain.identifiers.Bic;
import com.aurenor.payments.domain.identifiers.Iban;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Structural and business validation of a payment at intake.
 * Returns every error found rather than stopping at the first, so that operations
 * teams can fix a rejected file in one pass.
 */
public class PaymentValidator {

    static final int MAX35_TEXT = 35;
    static final int MAX140_TEXT = 140;

    private final AccountDirectory accounts;
    private final PaymentLimits limits;
    private final Clock clock;

    public PaymentValidator(AccountDirectory accounts, PaymentLimits limits, Clock clock) {
        this.accounts = accounts;
        this.limits = limits;
        this.clock = clock;
    }

    public List<ValidationError> validate(PaymentInstruction payment) {
        List<ValidationError> errors = new ArrayList<>();
        validateIdentifiers(payment, errors);
        validateAmount(payment, errors);
        validateDebtorAccount(payment, errors);
        validateCreditorAccount(payment.creditorAccount(), errors);
        validateExecutionDate(payment, errors);
        return errors;
    }

    private void validateIdentifiers(PaymentInstruction payment, List<ValidationError> errors) {
        if (payment.endToEndId().isBlank() || payment.endToEndId().length() > MAX35_TEXT) {
            errors.add(new ValidationError(ValidationError.FORMALLY_INCORRECT, "endToEndId",
                    "End-to-end ID must be 1-35 characters"));
        }
        String remittance = payment.remittanceInformation();
        if (remittance != null && remittance.length() > MAX140_TEXT) {
            errors.add(new ValidationError(ValidationError.FORMALLY_INCORRECT, "remittanceInformation",
                    "Unstructured remittance information is limited to 140 characters"));
        }
    }

    private void validateAmount(PaymentInstruction payment, List<ValidationError> errors) {
        String currency = payment.amount().currency().getCurrencyCode();
        if (!limits.supportedCurrencies().contains(currency)) {
            errors.add(new ValidationError(ValidationError.NOT_ALLOWED_CURRENCY, "amount.currency",
                    "Currency " + currency + " is not supported"));
        }
        if (payment.amount().exceedsCurrencyPrecision()) {
            errors.add(new ValidationError(ValidationError.INVALID_AMOUNT, "amount",
                    "Amount has more decimal places than " + currency + " allows"));
        }
        if (payment.amount().isGreaterThan(limits.maxSingleAmount())) {
            errors.add(new ValidationError(ValidationError.NOT_ALLOWED_AMOUNT, "amount",
                    "Amount exceeds the single-payment limit of " + limits.maxSingleAmount().toPlainString()));
        }
    }

    private void validateDebtorAccount(PaymentInstruction payment, List<ValidationError> errors) {
        String accountNumber = payment.debtorAccount().accountNumber();
        Optional<InternalAccount> account = accountNumber == null ? Optional.empty() : accounts.find(accountNumber);
        if (account.isEmpty()) {
            errors.add(new ValidationError(ValidationError.INCORRECT_ACCOUNT_NUMBER, "debtorAccount",
                    "Debtor account is not an Aurenor account"));
            return;
        }
        switch (account.get().status()) {
            case CLOSED -> errors.add(new ValidationError(ValidationError.CLOSED_ACCOUNT, "debtorAccount",
                    "Debtor account is closed"));
            case BLOCKED -> errors.add(new ValidationError(ValidationError.BLOCKED_ACCOUNT, "debtorAccount",
                    "Debtor account is blocked"));
            case ACTIVE -> {
                // Cross-currency debits are converted by fx-dealing before settlement; nothing to check here.
            }
        }
    }

    private void validateCreditorAccount(AccountRef creditor, List<ValidationError> errors) {
        if (creditor.hasRoutingNumber() && !AbaRoutingNumber.isValid(creditor.routingNumber())) {
            errors.add(new ValidationError(ValidationError.BANK_IDENTIFIER_INCORRECT, "creditorAccount.routingNumber",
                    "Routing number fails the ABA checksum"));
        }
        if (creditor.hasBic() && !Bic.isValid(creditor.bic())) {
            errors.add(new ValidationError(ValidationError.BANK_IDENTIFIER_INCORRECT, "creditorAccount.bic",
                    "BIC is not a valid ISO 9362 code"));
        }
        if (creditor.hasIban() && !Iban.isValid(creditor.iban())) {
            errors.add(new ValidationError(ValidationError.INCORRECT_ACCOUNT_NUMBER, "creditorAccount.iban",
                    "IBAN fails the MOD 97 check"));
        }
        boolean domesticComplete = creditor.hasRoutingNumber() && creditor.accountNumber() != null
                && !creditor.accountNumber().isBlank();
        boolean internationalComplete = creditor.hasBic() && (creditor.hasIban() || creditor.accountNumber() != null);
        if (!domesticComplete && !internationalComplete) {
            errors.add(new ValidationError(ValidationError.INCORRECT_ACCOUNT_NUMBER, "creditorAccount",
                    "Creditor needs routing number + account number, or BIC + IBAN/account number"));
        }
        if (creditor.accountNumber() != null && creditor.accountNumber().length() > 17 && creditor.hasRoutingNumber()) {
            errors.add(new ValidationError(ValidationError.INCORRECT_ACCOUNT_NUMBER, "creditorAccount.accountNumber",
                    "Domestic account numbers are limited to 17 characters"));
        }
    }

    private void validateExecutionDate(PaymentInstruction payment, List<ValidationError> errors) {
        LocalDate today = LocalDate.now(clock);
        LocalDate requested = payment.requestedExecutionDate();
        if (requested.isBefore(today)) {
            errors.add(new ValidationError(ValidationError.INVALID_DATE, "requestedExecutionDate",
                    "Requested execution date is in the past"));
        } else if (requested.isAfter(today.plusDays(limits.maxDaysInFuture()))) {
            errors.add(new ValidationError(ValidationError.INVALID_DATE, "requestedExecutionDate",
                    "Requested execution date is more than " + limits.maxDaysInFuture() + " days ahead"));
        }
    }
}
