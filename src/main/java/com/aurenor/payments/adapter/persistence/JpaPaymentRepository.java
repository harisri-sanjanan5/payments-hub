package com.aurenor.payments.adapter.persistence;

import com.aurenor.payments.application.port.PaymentRepository;
import com.aurenor.payments.domain.PaymentInstruction;
import com.aurenor.payments.domain.PaymentRail;
import com.aurenor.payments.domain.PaymentStatus;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
@Transactional
class JpaPaymentRepository implements PaymentRepository {

    private final PaymentJpaRepository jpa;

    JpaPaymentRepository(PaymentJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public PaymentInstruction save(PaymentInstruction payment) {
        Optional<PaymentEntity> existing = jpa.findById(payment.id());
        if (existing.isPresent()) {
            existing.get().updateFrom(payment);
            jpa.save(existing.get());
        } else {
            jpa.save(PaymentEntity.from(payment));
        }
        return payment;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PaymentInstruction> findById(UUID id) {
        return jpa.findById(id).map(PaymentEntity::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PaymentInstruction> findByRailAndStatusAndSettlementDate(PaymentRail rail, PaymentStatus status,
                                                                          LocalDate date) {
        return jpa.findByRailAndStatusAndSettlementDate(rail.name(), status.name(), date).stream()
                .map(PaymentEntity::toDomain)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<PaymentInstruction> findByStatus(PaymentStatus status) {
        return jpa.findByStatus(status.name()).stream().map(PaymentEntity::toDomain).toList();
    }
}
