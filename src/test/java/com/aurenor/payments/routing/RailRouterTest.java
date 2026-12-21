package com.aurenor.payments.routing;

import com.aurenor.payments.TestData;
import com.aurenor.payments.domain.AccountRef;
import com.aurenor.payments.domain.PaymentRail;
import com.aurenor.payments.domain.Priority;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RailRouterTest {

    private static final LocalDate MONDAY = LocalDate.of(2026, 12, 21);

    private static RailRouter routerAt(String newYorkTime) {
        return new RailRouter(RoutingPolicy.defaults(), new BusinessCalendar(), TestData.newYorkClock(newYorkTime));
    }

    @Test
    void creditorAtAurenorIsBookTransfer() {
        RoutingDecision decision = routerAt("2026-12-21T10:00:00").route(TestData.domesticPayment("500.00", MONDAY)
                .creditorAccount(AccountRef.domestic("4001002002", TestData.AURENOR_ROUTING)).build());
        assertEquals(PaymentRail.BOOK, decision.rail());
        assertEquals(MONDAY, decision.settlementDate());
    }

    @Test
    void nonUsdPaymentGoesBySwift() {
        RoutingDecision decision = routerAt("2026-12-21T10:00:00").route(TestData.crossBorderPayment("9800.00", MONDAY).build());
        assertEquals(PaymentRail.SWIFT, decision.rail());
    }

    @Test
    void largePaymentGoesByFedwireSameDay() {
        RoutingDecision decision = routerAt("2026-12-21T10:00:00").route(TestData.domesticPayment("250000.00", MONDAY).build());
        assertEquals(PaymentRail.FEDWIRE, decision.rail());
        assertEquals(MONDAY, decision.settlementDate());
        assertTrue(decision.sameDay());
    }

    @Test
    void urgentSmallPaymentGoesByFedwire() {
        RoutingDecision decision = routerAt("2026-12-21T10:00:00").route(TestData.domesticPayment("1200.00", MONDAY)
                .priority(Priority.HIGH).build());
        assertEquals(PaymentRail.FEDWIRE, decision.rail());
    }

    @Test
    void wireAfterCutoffRollsToNextBusinessDay() {
        RoutingDecision decision = routerAt("2026-12-21T17:45:00").route(TestData.domesticPayment("300000.00", MONDAY).build());
        assertEquals(PaymentRail.FEDWIRE, decision.rail());
        assertEquals(LocalDate.of(2026, 12, 22), decision.settlementDate());
        assertFalse(decision.sameDay());
    }

    @Test
    void wireAfterCutoffBeforeHolidaySkipsHoliday() {
        // Thursday 24 Dec 2026 after cut-off; Friday 25 Dec is a Federal Reserve holiday.
        LocalDate thursday = LocalDate.of(2026, 12, 24);
        RoutingDecision decision = routerAt("2026-12-24T18:30:00").route(TestData.domesticPayment("300000.00", thursday).build());
        assertEquals(LocalDate.of(2026, 12, 28), decision.settlementDate());
    }

    @Test
    void smallPaymentBeforeCutoffIsSameDayAch() {
        RoutingDecision decision = routerAt("2026-12-21T15:59:00").route(TestData.domesticPayment("4200.00", MONDAY).build());
        assertEquals(PaymentRail.ACH, decision.rail());
        assertEquals(MONDAY, decision.settlementDate());
        assertTrue(decision.sameDay());
    }

    @Test
    void smallPaymentAfterCutoffIsNextDayAch() {
        RoutingDecision decision = routerAt("2026-12-21T16:30:00").route(TestData.domesticPayment("4200.00", MONDAY).build());
        assertEquals(PaymentRail.ACH, decision.rail());
        assertEquals(LocalDate.of(2026, 12, 22), decision.settlementDate());
        assertFalse(decision.sameDay());
    }

    @Test
    void amountAboveSameDayLimitIsNextDayAchWhenWireThresholdIsHigher() {
        RoutingPolicy policy = new RoutingPolicy(TestData.AURENOR_ROUTING, new BigDecimal("5000000.00"),
                new BigDecimal("1000000.00"), RoutingPolicy.defaults().sameDayAchCutoff(),
                RoutingPolicy.defaults().fedwireCutoff(), TestData.NEW_YORK);
        RailRouter router = new RailRouter(policy, new BusinessCalendar(), TestData.newYorkClock("2026-12-21T09:00:00"));
        RoutingDecision decision = router.route(TestData.domesticPayment("1500000.00", MONDAY).build());
        assertEquals(PaymentRail.ACH, decision.rail());
        assertFalse(decision.sameDay());
    }

    @Test
    void futureDatedPaymentOnWeekendSettlesMonday() {
        LocalDate saturday = LocalDate.of(2027, 1, 2);
        RoutingDecision decision = routerAt("2026-12-21T10:00:00").route(TestData.domesticPayment("4200.00", saturday).build());
        assertEquals(PaymentRail.ACH, decision.rail());
        assertEquals(LocalDate.of(2027, 1, 4), decision.settlementDate());
    }

    @Test
    void calendarKnowsWeekendsAndFedHolidays() {
        BusinessCalendar calendar = new BusinessCalendar();
        assertFalse(calendar.isBusinessDay(LocalDate.of(2026, 12, 25)));
        assertFalse(calendar.isBusinessDay(LocalDate.of(2026, 12, 26)));
        assertTrue(calendar.isBusinessDay(LocalDate.of(2026, 12, 28)));
        assertEquals(LocalDate.of(2027, 7, 6), calendar.nextBusinessDay(LocalDate.of(2027, 7, 2)));
    }
}
