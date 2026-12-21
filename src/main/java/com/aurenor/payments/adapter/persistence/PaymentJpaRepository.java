package com.aurenor.payments.adapter.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

interface PaymentJpaRepository extends JpaRepository<PaymentEntity, UUID> {

    List<PaymentEntity> findByRailAndStatusAndSettlementDate(String rail, String status, LocalDate settlementDate);

    List<PaymentEntity> findByStatus(String status);
}
