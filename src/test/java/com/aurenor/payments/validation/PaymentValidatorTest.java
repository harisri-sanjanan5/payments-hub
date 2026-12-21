package com.aurenor.payments.validation;

import com.aurenor.payments.TestData;
import com.aurenor.payments.domain.AccountRef;
import com.aurenor.payments.domain.PaymentInstruction;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PaymentValidatorTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 21);

    private final PaymentValidator validator = new PaymentValidator(
            TestData.accounts(), PaymentLimits.defaults(), TestData.newYorkClock("2026-12-21T10:00:00"));

    @Test
    void validDomesticPaymentHasNoErrors() {
        assertTrue(validator.validate(TestData.domesticPayment("1500.00", TODAY).build()).isEmpty());
    }

    @Test
    void validCrossBorderPaymentHasNoErrors() {
        assertTrue(validator.validate(TestData.crossBorderPayment("9800.00", TODAY).build()).isEmpty());
    }

    @Test
    void rejectsUnknownDebtorAccount() {
        PaymentInstruction payment = TestData.domesticPayment("10.00", TODAY)
                .debtorAccount(AccountRef.domestic("9999999999", TestData.AURENOR_ROUTING)).build();
        assertCodes(validator.validate(payment), "AC01");
    }

    @Test
    void rejectsClosedAndBlockedDebtorAccounts() {
        assertCodes(validator.validate(TestData.domesticPayment("10.00", TODAY)
                .debtorAccount(AccountRef.domestic(TestData.CLOSED_ACCOUNT, TestData.AURENOR_ROUTING)).build()), "AC04");
        assertCodes(validator.validate(TestData.domesticPayment("10.00", TODAY)
                .debtorAccount(AccountRef.domestic(TestData.BLOCKED_ACCOUNT, TestData.AURENOR_ROUTING)).build()), "AC06");
    }

    @Test
    void rejectsBadCreditorRoutingNumber() {
        PaymentInstruction payment = TestData.domesticPayment("10.00", TODAY)
                .creditorAccount(AccountRef.domestic("778812340", "159300267")).build();
        assertCodes(validator.validate(payment), "RC01");
    }

    @Test
    void rejectsBadIban() {
        PaymentInstruction payment = TestData.crossBorderPayment("10.00", TODAY)
                .creditorAccount(AccountRef.international("DE89370400440532013001", "EXMPDEF0XXX")).build();
        assertCodes(validator.validate(payment), "AC01");
    }

    @Test
    void rejectsIncompleteCreditor() {
        PaymentInstruction payment = TestData.domesticPayment("10.00", TODAY)
                .creditorAccount(new AccountRef("778812340", null, null, null)).build();
        assertCodes(validator.validate(payment), "AC01");
    }

    @Test
    void rejectsExcessPrecisionAndOverLimitAmounts() {
        assertCodes(validator.validate(TestData.domesticPayment("10.001", TODAY).build()), "AM12");
        assertCodes(validator.validate(TestData.domesticPayment("50000000.01", TODAY).build()), "AM02");
    }

    @Test
    void rejectsUnsupportedCurrency() {
        assertCodes(validator.validate(TestData.crossBorderPayment("10.00", TODAY)
                .amount(com.aurenor.payments.domain.Money.of("10.00", "NOK")).build()), "AM03");
    }

    @Test
    void rejectsPastAndFarFutureDates() {
        assertCodes(validator.validate(TestData.domesticPayment("10.00", TODAY.minusDays(1)).build()), "DT01");
        assertCodes(validator.validate(TestData.domesticPayment("10.00", TODAY.plusDays(400)).build()), "DT01");
    }

    @Test
    void rejectsOverlongIdentifiers() {
        PaymentInstruction payment = TestData.domesticPayment("10.00", TODAY)
                .endToEndId("E".repeat(36))
                .remittanceInformation("R".repeat(141))
                .build();
        List<ValidationError> errors = validator.validate(payment);
        assertEquals(2, errors.size());
        assertCodes(errors, "CH16", "CH16");
    }

    private static void assertCodes(List<ValidationError> errors, String... expected) {
        List<String> actual = errors.stream().map(ValidationError::reasonCode).toList();
        assertEquals(List.of(expected), actual, "Unexpected validation errors: " + errors);
    }
}
