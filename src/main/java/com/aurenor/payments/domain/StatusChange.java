package com.aurenor.payments.domain;

import java.time.Instant;

/** One entry in a payment's status history. */
public record StatusChange(PaymentStatus from, PaymentStatus to, String reasonCode, String detail, Actor actor, Instant at) {
}
