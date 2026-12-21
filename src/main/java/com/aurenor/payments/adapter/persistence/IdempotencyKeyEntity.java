package com.aurenor.payments.adapter.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "idempotency_key")
public class IdempotencyKeyEntity {

    @Id
    @Column(name = "idempotency_key")
    private String idempotencyKey;

    @Column(name = "payment_id", nullable = false)
    private UUID paymentId;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected IdempotencyKeyEntity() {
    }

    IdempotencyKeyEntity(String key, UUID paymentId, Instant createdAt) {
        this.idempotencyKey = key;
        this.paymentId = paymentId;
        this.createdAt = createdAt;
    }

    UUID getPaymentId() {
        return paymentId;
    }
}
