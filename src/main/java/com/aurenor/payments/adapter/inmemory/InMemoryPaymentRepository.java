package com.aurenor.payments.adapter.inmemory;

import com.aurenor.payments.application.port.PaymentRepository;
import com.aurenor.payments.domain.PaymentInstruction;
import com.aurenor.payments.domain.PaymentRail;
import com.aurenor.payments.domain.PaymentStatus;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** In-memory repository for unit tests and the zero-dependency "demo" profile. */
public class InMemoryPaymentRepository implements PaymentRepository {

    private final Map<UUID, PaymentInstruction> store = new ConcurrentHashMap<>();

    @Override
    public PaymentInstruction save(PaymentInstruction payment) {
        store.put(payment.id(), payment);
        return payment;
    }

    @Override
    public Optional<PaymentInstruction> findById(UUID id) {
        return Optional.ofNullable(store.get(id));
    }

    @Override
    public List<PaymentInstruction> findByRailAndStatusAndSettlementDate(PaymentRail rail, PaymentStatus status,
                                                                          LocalDate date) {
        return store.values().stream()
                .filter(p -> p.rail() == rail && p.status() == status && date.equals(p.settlementDate()))
                .toList();
    }

    @Override
    public List<PaymentInstruction> findByStatus(PaymentStatus status) {
        return store.values().stream().filter(p -> p.status() == status).toList();
    }
}
