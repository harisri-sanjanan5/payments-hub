package com.aurenor.payments.application.port;

import com.aurenor.payments.domain.PaymentInstruction;
import com.aurenor.payments.domain.PaymentRail;
import com.aurenor.payments.domain.PaymentStatus;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Port: persistence for payment instructions. */
public interface PaymentRepository {

    PaymentInstruction save(PaymentInstruction payment);

    Optional<PaymentInstruction> findById(UUID id);

    List<PaymentInstruction> findByRailAndStatusAndSettlementDate(PaymentRail rail, PaymentStatus status, LocalDate date);

    List<PaymentInstruction> findByStatus(PaymentStatus status);
}
