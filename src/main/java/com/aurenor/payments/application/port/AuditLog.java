package com.aurenor.payments.application.port;

import com.aurenor.payments.domain.Actor;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Port: append-only audit trail. Entries are never updated or deleted. */
public interface AuditLog {

    void append(Entry entry);

    List<Entry> forPayment(UUID paymentId);

    record Entry(UUID paymentId, String action, Actor actor, String detail, Instant at) {
    }
}
