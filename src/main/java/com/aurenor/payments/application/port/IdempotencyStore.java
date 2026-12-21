package com.aurenor.payments.application.port;

import java.util.Optional;
import java.util.UUID;

/** Port: remembers which payment was created for an Idempotency-Key so retries do not double-pay. */
public interface IdempotencyStore {

    Optional<UUID> find(String idempotencyKey);

    void remember(String idempotencyKey, UUID paymentId);
}
