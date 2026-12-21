package com.aurenor.payments.domain;

import java.util.EnumSet;
import java.util.Set;

/**
 * Lifecycle of a payment inside the hub. Transitions are explicit so that every
 * status change is deliberate and auditable.
 */
public enum PaymentStatus {
    RECEIVED,
    VALIDATED,
    HELD_FOR_REVIEW,
    SCREENED,
    ROUTED,
    SUBMITTED,
    SETTLED,
    REJECTED,
    RETURNED;

    private Set<PaymentStatus> next;

    static {
        RECEIVED.next = EnumSet.of(VALIDATED, REJECTED);
        VALIDATED.next = EnumSet.of(SCREENED, HELD_FOR_REVIEW, REJECTED);
        HELD_FOR_REVIEW.next = EnumSet.of(SCREENED, REJECTED);
        SCREENED.next = EnumSet.of(ROUTED, REJECTED);
        ROUTED.next = EnumSet.of(SUBMITTED, REJECTED);
        SUBMITTED.next = EnumSet.of(SETTLED, REJECTED, RETURNED);
        SETTLED.next = EnumSet.of(RETURNED);
        REJECTED.next = EnumSet.noneOf(PaymentStatus.class);
        RETURNED.next = EnumSet.noneOf(PaymentStatus.class);
    }

    public boolean canTransitionTo(PaymentStatus target) {
        return next.contains(target);
    }

    public boolean isTerminal() {
        return next.isEmpty();
    }

    /** ISO 20022 transaction status (ExternalPaymentTransactionStatus1Code) reported in pacs.002. */
    public String isoTransactionStatus() {
        return switch (this) {
            case RECEIVED -> "RCVD";
            case VALIDATED, SCREENED, ROUTED -> "ACTC";
            case HELD_FOR_REVIEW -> "PDNG";
            case SUBMITTED -> "ACSP";
            case SETTLED -> "ACSC";
            case REJECTED, RETURNED -> "RJCT";
        };
    }
}
