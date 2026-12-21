package com.aurenor.payments.application.port;

import com.aurenor.payments.domain.PaymentRail;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Port: publishes domain events for downstream systems (core-ledger posts on PaymentRouted
 * and PaymentReturned; aml-transaction-monitoring consumes everything). Implemented with a
 * transactional outbox so events are never lost or emitted for rolled-back work.
 */
public interface EventPublisher {

    void publish(PaymentEvent event);

    record PaymentEvent(String type, UUID paymentId, String endToEndId, PaymentRail rail,
                        BigDecimal amount, String currency, LocalDate settlementDate, Instant occurredAt) {
    }
}
