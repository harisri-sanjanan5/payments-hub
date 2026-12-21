package com.aurenor.payments.routing;

import com.aurenor.payments.domain.AccountRef;
import com.aurenor.payments.domain.PaymentInstruction;
import com.aurenor.payments.domain.PaymentRail;
import com.aurenor.payments.domain.Priority;
import com.aurenor.payments.domain.identifiers.Bic;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Chooses the settlement rail and settlement date for a validated, screened payment.
 *
 * Order of precedence:
 *   1. Creditor banks with Aurenor            -> BOOK
 *   2. Non-USD or non-US creditor             -> SWIFT
 *   3. HIGH priority or amount >= threshold   -> FEDWIRE
 *   4. Everything else                        -> ACH (same-day when eligible)
 */
public class RailRouter {

    private final RoutingPolicy policy;
    private final BusinessCalendar calendar;
    private final Clock clock;

    public RailRouter(RoutingPolicy policy, BusinessCalendar calendar, Clock clock) {
        this.policy = policy;
        this.calendar = calendar;
        this.clock = clock;
    }

    public RoutingDecision route(PaymentInstruction payment) {
        AccountRef creditor = payment.creditorAccount();
        LocalDateTime now = LocalDateTime.now(clock);
        LocalDate today = now.toLocalDate();
        LocalDate requested = payment.requestedExecutionDate();

        if (creditor.hasRoutingNumber() && policy.bankRoutingNumber().equals(creditor.routingNumber())) {
            return new RoutingDecision(PaymentRail.BOOK, requested, requested.equals(today),
                    "Creditor account is held at Aurenor Bank");
        }

        if (isCrossBorder(payment)) {
            return new RoutingDecision(PaymentRail.SWIFT, calendar.onOrAfter(requested), false,
                    "Cross-border or non-USD payment");
        }

        if (payment.priority() == Priority.HIGH || payment.amount().isAtLeast(policy.wireThreshold())) {
            boolean dueToday = !requested.isAfter(today);
            if (dueToday && now.toLocalTime().isAfter(policy.fedwireCutoff())) {
                return new RoutingDecision(PaymentRail.FEDWIRE, calendar.nextBusinessDay(today), false,
                        "Fedwire after cut-off; rolled to next business day");
            }
            LocalDate settlement = calendar.onOrAfter(dueToday ? today : requested);
            return new RoutingDecision(PaymentRail.FEDWIRE, settlement, settlement.equals(today),
                    payment.priority() == Priority.HIGH ? "Urgent payment" : "Amount at or above wire threshold");
        }

        boolean dueToday = !requested.isAfter(today);
        if (dueToday) {
            boolean sameDayEligible = calendar.isBusinessDay(today)
                    && !payment.amount().isGreaterThan(policy.sameDayAchLimit())
                    && now.toLocalTime().isBefore(policy.sameDayAchCutoff());
            if (sameDayEligible) {
                return new RoutingDecision(PaymentRail.ACH, today, true, "Same Day ACH");
            }
            return new RoutingDecision(PaymentRail.ACH, calendar.nextBusinessDay(today), false,
                    "Same Day ACH window missed; next-day ACH");
        }
        return new RoutingDecision(PaymentRail.ACH, calendar.onOrAfter(requested), false, "Future-dated ACH");
    }

    private boolean isCrossBorder(PaymentInstruction payment) {
        AccountRef creditor = payment.creditorAccount();
        if (!payment.amount().isUsd()) {
            return true;
        }
        if (!payment.creditor().isDomestic()) {
            return true;
        }
        if (creditor.hasIban()) {
            return true;
        }
        return creditor.hasBic() && !creditor.hasRoutingNumber() && !"US".equals(Bic.countryCode(creditor.bic()));
    }
}
