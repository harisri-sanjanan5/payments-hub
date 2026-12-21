package com.aurenor.payments.adapter.persistence;

import com.aurenor.payments.application.port.AuditLog;
import com.aurenor.payments.application.port.EventPublisher;
import com.aurenor.payments.application.port.IdempotencyStore;
import com.aurenor.payments.validation.AccountDirectory;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** JPA implementations of the application ports. */
@Configuration
class PersistenceAdapters {

    @Bean
    AccountDirectory accountDirectory(AccountJpaRepository accounts) {
        return accountNumber -> accounts.findById(accountNumber).map(AccountEntity::toDomain);
    }

    @Bean
    AuditLog auditLog(AuditEntryJpaRepository entries) {
        return new JpaAuditLog(entries);
    }

    @Bean
    IdempotencyStore idempotencyStore(IdempotencyKeyJpaRepository keys, Clock clock) {
        return new JpaIdempotencyStore(keys, clock);
    }

    @Bean
    EventPublisher eventPublisher(OutboxEventJpaRepository outbox, ObjectMapper objectMapper, Clock clock) {
        return new OutboxEventPublisher(outbox, objectMapper, clock);
    }

    @Bean
    OutboxRelay outboxRelay(OutboxEventJpaRepository outbox, Clock clock) {
        return new OutboxRelay(outbox, clock);
    }

    static class JpaAuditLog implements AuditLog {
        private final AuditEntryJpaRepository entries;

        JpaAuditLog(AuditEntryJpaRepository entries) {
            this.entries = entries;
        }

        @Override
        public void append(Entry entry) {
            entries.save(AuditEntryEntity.from(entry));
        }

        @Override
        public List<Entry> forPayment(UUID paymentId) {
            return entries.findByPaymentIdOrderByIdAsc(paymentId).stream().map(AuditEntryEntity::toDomain).toList();
        }
    }

    static class JpaIdempotencyStore implements IdempotencyStore {
        private final IdempotencyKeyJpaRepository keys;
        private final Clock clock;

        JpaIdempotencyStore(IdempotencyKeyJpaRepository keys, Clock clock) {
            this.keys = keys;
            this.clock = clock;
        }

        @Override
        public Optional<UUID> find(String idempotencyKey) {
            return keys.findById(idempotencyKey).map(IdempotencyKeyEntity::getPaymentId);
        }

        @Override
        public void remember(String idempotencyKey, UUID paymentId) {
            if (!keys.existsById(idempotencyKey)) {
                keys.save(new IdempotencyKeyEntity(idempotencyKey, paymentId, clock.instant()));
            }
        }
    }

    /** Writes events to the outbox table in the same transaction as the payment change. */
    static class OutboxEventPublisher implements EventPublisher {
        private final OutboxEventJpaRepository outbox;
        private final ObjectMapper objectMapper;
        private final Clock clock;

        OutboxEventPublisher(OutboxEventJpaRepository outbox, ObjectMapper objectMapper, Clock clock) {
            this.outbox = outbox;
            this.objectMapper = objectMapper;
            this.clock = clock;
        }

        @Override
        public void publish(PaymentEvent event) {
            try {
                outbox.save(new OutboxEventEntity(event.type(), event.paymentId(),
                        objectMapper.writeValueAsString(event), clock.instant()));
            } catch (JsonProcessingException e) {
                throw new IllegalStateException("Could not serialise event " + event.type(), e);
            }
        }
    }

    /**
     * Relays outbox events to downstream consumers.
     * TODO: publish to the event bus (Kafka topic payments.events.v1); today it only logs.
     */
    static class OutboxRelay {
        private static final Logger log = LoggerFactory.getLogger(OutboxRelay.class);

        private final OutboxEventJpaRepository outbox;
        private final Clock clock;

        OutboxRelay(OutboxEventJpaRepository outbox, Clock clock) {
            this.outbox = outbox;
            this.clock = clock;
        }

        @Scheduled(fixedDelayString = "${aurenor.payments.outbox-relay-interval-ms:5000}")
        @Transactional
        public void relay() {
            for (OutboxEventEntity event : outbox.findTop100ByPublishedAtIsNullOrderByCreatedAtAsc()) {
                log.info("Relaying {} for payment {}", event.getEventType(), event.getAggregateId());
                event.markPublished(clock.instant());
            }
        }
    }
}
