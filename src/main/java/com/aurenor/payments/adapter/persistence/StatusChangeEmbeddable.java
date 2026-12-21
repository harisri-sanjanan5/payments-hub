package com.aurenor.payments.adapter.persistence;

import com.aurenor.payments.domain.Actor;
import com.aurenor.payments.domain.PaymentStatus;
import com.aurenor.payments.domain.StatusChange;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.time.Instant;

@Embeddable
public class StatusChangeEmbeddable {

    @Column(name = "from_status", nullable = false, length = 20)
    private String fromStatus;

    @Column(name = "to_status", nullable = false, length = 20)
    private String toStatus;

    @Column(name = "reason_code", length = 8)
    private String reasonCode;

    @Column(name = "detail", length = 1000)
    private String detail;

    @Column(name = "actor_id", nullable = false, length = 100)
    private String actorId;

    @Column(name = "actor_type", nullable = false, length = 10)
    private String actorType;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    protected StatusChangeEmbeddable() {
    }

    static StatusChangeEmbeddable from(StatusChange change) {
        StatusChangeEmbeddable e = new StatusChangeEmbeddable();
        e.fromStatus = change.from().name();
        e.toStatus = change.to().name();
        e.reasonCode = change.reasonCode();
        e.detail = change.detail() == null ? null : truncate(change.detail(), 1000);
        e.actorId = change.actor().id();
        e.actorType = change.actor().type().name();
        e.occurredAt = change.at();
        return e;
    }

    StatusChange toDomain() {
        return new StatusChange(PaymentStatus.valueOf(fromStatus), PaymentStatus.valueOf(toStatus), reasonCode, detail,
                new Actor(actorId, Actor.Type.valueOf(actorType)), occurredAt);
    }

    private static String truncate(String value, int max) {
        return value.length() <= max ? value : value.substring(0, max);
    }
}
