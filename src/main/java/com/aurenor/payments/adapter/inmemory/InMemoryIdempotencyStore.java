package com.aurenor.payments.adapter.inmemory;

import com.aurenor.payments.application.port.IdempotencyStore;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class InMemoryIdempotencyStore implements IdempotencyStore {

    private final Map<String, UUID> keys = new ConcurrentHashMap<>();

    @Override
    public Optional<UUID> find(String idempotencyKey) {
        return Optional.ofNullable(keys.get(idempotencyKey));
    }

    @Override
    public void remember(String idempotencyKey, UUID paymentId) {
        keys.putIfAbsent(idempotencyKey, paymentId);
    }
}
