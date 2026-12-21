package com.aurenor.payments.adapter.web;

import com.aurenor.payments.domain.AccountRef;
import com.aurenor.payments.domain.Actor;
import com.aurenor.payments.domain.Money;
import com.aurenor.payments.domain.Party;
import com.aurenor.payments.domain.PaymentInstruction;
import com.aurenor.payments.domain.Priority;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Currency;

/** JSON payment initiation. Field names follow ISO 20022 semantics in plain English. */
public record PaymentRequest(
        @NotBlank @Size(max = 35) String endToEndId,
        @NotNull @Valid PartyDto debtor,
        @NotNull @Valid AccountDto debtorAccount,
        @NotNull @Valid PartyDto creditor,
        @NotNull @Valid AccountDto creditorAccount,
        @NotNull @Positive BigDecimal amount,
        @NotBlank @Pattern(regexp = "[A-Z]{3}") String currency,
        @NotNull LocalDate requestedExecutionDate,
        @Pattern(regexp = "NORM|HIGH") String priority,
        @Size(max = 140) String remittanceInformation,
        @Size(max = 4) String purposeCode) {

    public record PartyDto(@NotBlank @Size(max = 140) String name, @Pattern(regexp = "[A-Z]{2}") String country) {
    }

    public record AccountDto(@Size(max = 34) String accountNumber, @Size(max = 34) String iban,
                             @Size(max = 9) String routingNumber, @Size(max = 11) String bic) {
        AccountRef toDomain() {
            return new AccountRef(accountNumber, iban, routingNumber, bic);
        }
    }

    PaymentInstruction toDomain(Actor initiatedBy) {
        return PaymentInstruction.builder()
                .endToEndId(endToEndId)
                .debtor(new Party(debtor.name(), debtor.country()))
                .debtorAccount(debtorAccount.toDomain())
                .creditor(new Party(creditor.name(), creditor.country()))
                .creditorAccount(creditorAccount.toDomain())
                .amount(new Money(amount, Currency.getInstance(currency)))
                .requestedExecutionDate(requestedExecutionDate)
                .priority(Priority.fromIso(priority))
                .remittanceInformation(remittanceInformation)
                .purposeCode(purposeCode)
                .initiatedBy(initiatedBy)
                .build();
    }
}
