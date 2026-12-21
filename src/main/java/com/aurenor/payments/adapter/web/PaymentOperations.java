package com.aurenor.payments.adapter.web;

import com.aurenor.payments.application.AchSubmissionService;
import com.aurenor.payments.application.PaymentService;
import com.aurenor.payments.domain.Actor;
import com.aurenor.payments.domain.PaymentInstruction;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Transaction boundary for the web adapter. Each use case runs in one transaction so the
 * payment row, its history, the audit entries and the outbox events commit or roll back together.
 */
@Service
@Transactional
public class PaymentOperations {

    private final PaymentService payments;
    private final AchSubmissionService achSubmission;

    public PaymentOperations(PaymentService payments, AchSubmissionService achSubmission) {
        this.payments = payments;
        this.achSubmission = achSubmission;
    }

    public PaymentInstruction submit(PaymentInstruction payment, String idempotencyKey) {
        return payments.submit(payment, idempotencyKey);
    }

    public List<PaymentInstruction> submitAll(List<PaymentInstruction> instructions, String messageId) {
        List<PaymentInstruction> results = new ArrayList<>();
        for (PaymentInstruction instruction : instructions) {
            results.add(payments.submit(instruction, messageId + ":" + instruction.endToEndId()));
        }
        return results;
    }

    public PaymentInstruction review(UUID id, boolean release, Actor reviewer, String note) {
        return payments.review(id, release, reviewer, note);
    }

    public AchSubmissionService.AchFile createAchFile(LocalDate settlementDate, char modifier, Actor requestedBy) {
        return achSubmission.createFile(settlementDate, modifier, requestedBy);
    }
}
