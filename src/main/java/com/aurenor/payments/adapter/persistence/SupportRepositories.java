package com.aurenor.payments.adapter.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

interface AccountJpaRepository extends JpaRepository<AccountEntity, String> {
}

interface AuditEntryJpaRepository extends JpaRepository<AuditEntryEntity, Long> {
    List<AuditEntryEntity> findByPaymentIdOrderByIdAsc(UUID paymentId);
}

interface OutboxEventJpaRepository extends JpaRepository<OutboxEventEntity, UUID> {
    List<OutboxEventEntity> findTop100ByPublishedAtIsNullOrderByCreatedAtAsc();
}

interface IdempotencyKeyJpaRepository extends JpaRepository<IdempotencyKeyEntity, String> {
}
