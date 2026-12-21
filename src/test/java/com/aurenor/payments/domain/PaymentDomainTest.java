package com.aurenor.payments.domain;

import com.aurenor.payments.TestData;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PaymentDomainTest {

    @Test
    void moneyRejectsZeroAndNegativeAmounts() {
        assertThrows(IllegalArgumentException.class, () -> Money.usd("0.00"));
        assertThrows(IllegalArgumentException.class, () -> Money.usd("-5.00"));
    }

    @Test
    void moneyConvertsToMinorUnits() {
        assertEquals(1234567L, Money.usd("12345.67").minorUnits());
        assertEquals(500L, Money.of("500", "JPY").minorUnits());
    }

    @Test
    void moneyDetectsExcessPrecision() {
        assertTrue(Money.usd("10.005").exceedsCurrencyPrecision());
        assertFalse(Money.usd("10.50").exceedsCurrencyPrecision());
        assertFalse(Money.usd("10.5000").exceedsCurrencyPrecision());
        assertTrue(Money.of("100.5", "JPY").exceedsCurrencyPrecision());
    }

    @Test
    void moneyComparisons() {
        Money amount = Money.usd("250000.00");
        assertTrue(amount.isAtLeast(new BigDecimal("250000")));
        assertFalse(amount.isGreaterThan(new BigDecimal("250000")));
    }

    @Test
    void statusMachineAllowsHappyPath() {
        assertTrue(PaymentStatus.RECEIVED.canTransitionTo(PaymentStatus.VALIDATED));
        assertTrue(PaymentStatus.VALIDATED.canTransitionTo(PaymentStatus.SCREENED));
        assertTrue(PaymentStatus.SCREENED.canTransitionTo(PaymentStatus.ROUTED));
        assertTrue(PaymentStatus.ROUTED.canTransitionTo(PaymentStatus.SUBMITTED));
        assertTrue(PaymentStatus.SUBMITTED.canTransitionTo(PaymentStatus.SETTLED));
        assertTrue(PaymentStatus.SETTLED.canTransitionTo(PaymentStatus.RETURNED));
    }

    @Test
    void statusMachineBlocksSkippingScreening() {
        assertFalse(PaymentStatus.VALIDATED.canTransitionTo(PaymentStatus.ROUTED));
        assertFalse(PaymentStatus.HELD_FOR_REVIEW.canTransitionTo(PaymentStatus.ROUTED));
        assertTrue(PaymentStatus.REJECTED.isTerminal());
    }

    @Test
    void transitionRecordsHistoryAndRejectsIllegalMoves() {
        PaymentInstruction payment = TestData.domesticPayment("100.00", LocalDate.of(2026, 12, 21)).build();
        payment.transitionTo(PaymentStatus.VALIDATED, null, null, Actor.SYSTEM, Instant.EPOCH);
        payment.transitionTo(PaymentStatus.REJECTED, "AC04", "closed", Actor.SYSTEM, Instant.EPOCH);

        assertEquals(2, payment.history().size());
        assertEquals("AC04", payment.rejectionReason());
        assertThrows(IllegalStateException.class,
                () -> payment.transitionTo(PaymentStatus.ROUTED, null, null, Actor.SYSTEM, Instant.EPOCH));
    }

    @Test
    void rejectionReasonIsNullWhenNeverRejected() {
        PaymentInstruction payment = TestData.domesticPayment("100.00", LocalDate.of(2026, 12, 21)).build();
        assertNull(payment.rejectionReason());
    }

    @Test
    void accountMasksAllButLastFour() {
        assertEquals("*****2001", AccountRef.domestic("400102001", "152073419").masked());
        assertEquals("****", AccountRef.domestic("12", "152073419").masked());
    }

    @Test
    void isoStatusCodes() {
        assertEquals("ACSC", PaymentStatus.SETTLED.isoTransactionStatus());
        assertEquals("RJCT", PaymentStatus.REJECTED.isoTransactionStatus());
        assertEquals("PDNG", PaymentStatus.HELD_FOR_REVIEW.isoTransactionStatus());
    }
}
