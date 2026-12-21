package com.aurenor.payments.adapter.persistence;

import com.aurenor.payments.application.port.AuditLog;
import com.aurenor.payments.domain.Actor;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/** Append-only. The database user for this service has INSERT and SELECT on audit_entry, never UPDATE or DELETE. */
@Entity
@Table(name = "audit_entry")
public class AuditEntryEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "payment_id", nullable = false)
    private UUID paymentId;

    @Column(nullable = false)
    private String action;

    @Column(name = "actor_id", nullable = false)
    private String actorId;

    @Column(name = "actor_type", nullable = false)
    private String actorType;

    @Column(length = 1000)
    private String detail;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    protected AuditEntryEntity() {
    }

    static AuditEntryEntity from(AuditLog.Entry entry) {
        AuditEntryEntity e = new AuditEntryEntity();
        e.paymentId = entry.paymentId();
        e.action = entry.action();
        e.actorId = entry.actor().id();
        e.actorType = entry.actor().type().name();
        String detail = entry.detail();
        e.detail = detail == null || detail.length() <= 1000 ? detail : detail.substring(0, 1000);
        e.occurredAt = entry.at();
        return e;
    }

    AuditLog.Entry toDomain() {
        return new AuditLog.Entry(paymentId, action, new Actor(actorId, Actor.Type.valueOf(actorType)), detail, occurredAt);
    }
}
