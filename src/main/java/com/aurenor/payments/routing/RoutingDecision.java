package com.aurenor.payments.routing;

import com.aurenor.payments.domain.PaymentRail;

import java.time.LocalDate;

/** The outcome of rail selection, with a human-readable reason kept in the audit trail. */
public record RoutingDecision(PaymentRail rail, LocalDate settlementDate, boolean sameDay, String reason) {
}
