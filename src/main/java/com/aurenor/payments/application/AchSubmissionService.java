package com.aurenor.payments.application;

import com.aurenor.payments.ach.AchBatch;
import com.aurenor.payments.ach.AchEntry;
import com.aurenor.payments.ach.NachaFileBuilder;
import com.aurenor.payments.application.port.AuditLog;
import com.aurenor.payments.application.port.EventPublisher;
import com.aurenor.payments.application.port.PaymentRepository;
import com.aurenor.payments.domain.Actor;
import com.aurenor.payments.domain.PaymentInstruction;
import com.aurenor.payments.domain.PaymentRail;
import com.aurenor.payments.domain.PaymentStatus;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Collects routed ACH payments for a settlement date into a Nacha file and marks them submitted.
 * One batch per originating customer, so each receiver sees the originator's name on their statement.
 */
public class AchSubmissionService {

    private final PaymentRepository payments;
    private final NachaFileBuilder fileBuilder;
    private final AuditLog audit;
    private final EventPublisher events;
    private final Clock clock;

    public AchSubmissionService(PaymentRepository payments, NachaFileBuilder fileBuilder, AuditLog audit,
                                EventPublisher events, Clock clock) {
        this.payments = payments;
        this.fileBuilder = fileBuilder;
        this.audit = audit;
        this.events = events;
        this.clock = clock;
    }

    public AchFile createFile(LocalDate settlementDate, char fileIdModifier, Actor requestedBy) {
        List<PaymentInstruction> routed = payments.findByRailAndStatusAndSettlementDate(
                PaymentRail.ACH, PaymentStatus.ROUTED, settlementDate);
        if (routed.isEmpty()) {
            return new AchFile(settlementDate, null, List.of(), 0);
        }

        Map<String, List<PaymentInstruction>> byOriginator = new LinkedHashMap<>();
        for (PaymentInstruction payment : routed) {
            byOriginator.computeIfAbsent(payment.debtorAccount().accountNumber(), k -> new ArrayList<>()).add(payment);
        }

        List<AchBatch> batches = new ArrayList<>();
        for (List<PaymentInstruction> group : byOriginator.values()) {
            PaymentInstruction first = group.get(0);
            List<AchEntry> entries = group.stream()
                    .map(p -> new AchEntry(AchEntry.CHECKING_CREDIT, p.creditorAccount().routingNumber(),
                            p.creditorAccount().accountNumber(), p.amount().minorUnits(),
                            truncate(p.endToEndId(), 15), truncate(p.creditor().name(), 22)))
                    .toList();
            String companyId = "1" + lastDigits(first.debtorAccount().accountNumber(), 9);
            batches.add(new AchBatch(first.debtor().name(), companyId, "CCD", "PAYMENT", settlementDate, entries));
        }

        String content = fileBuilder.build(batches, LocalDateTime.now(clock), fileIdModifier);

        List<UUID> ids = new ArrayList<>();
        for (PaymentInstruction payment : routed) {
            payment.transitionTo(PaymentStatus.SUBMITTED, null, "Included in ACH file " + fileIdModifier,
                    requestedBy, clock.instant());
            payments.save(payment);
            audit.append(new AuditLog.Entry(payment.id(), "SUBMITTED", requestedBy,
                    "ACH file for " + settlementDate + ", modifier " + fileIdModifier, clock.instant()));
            events.publish(new EventPublisher.PaymentEvent("PaymentSubmitted", payment.id(), payment.endToEndId(),
                    payment.rail(), payment.amount().amount(), payment.amount().currency().getCurrencyCode(),
                    payment.settlementDate(), clock.instant()));
            ids.add(payment.id());
        }
        return new AchFile(settlementDate, content, ids, batches.size());
    }

    private static String truncate(String value, int max) {
        return value.length() <= max ? value : value.substring(0, max);
    }

    private static String lastDigits(String value, int count) {
        String digits = value.replaceAll("\\D", "");
        String padded = "0".repeat(Math.max(0, count - digits.length())) + digits;
        return padded.substring(padded.length() - count);
    }

    public record AchFile(LocalDate settlementDate, String content, List<UUID> paymentIds, int batchCount) {
        public boolean isEmpty() {
            return paymentIds.isEmpty();
        }
    }
}
