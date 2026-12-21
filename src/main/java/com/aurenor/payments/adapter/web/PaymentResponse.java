package com.aurenor.payments.adapter.web;

import com.aurenor.payments.domain.PaymentInstruction;
import com.aurenor.payments.domain.StatusChange;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Payment view returned by the API. Account identifiers are masked. */
public record PaymentResponse(
        UUID id,
        String endToEndId,
        UUID uetr,
        String status,
        String isoStatus,
        String rejectionReason,
        String rail,
        LocalDate settlementDate,
        BigDecimal amount,
        String currency,
        String creditorName,
        String creditorAccount,
        String initiatedBy,
        List<HistoryEntry> history) {

    public record HistoryEntry(String from, String to, String reasonCode, String detail, String actor, Instant at) {
        static HistoryEntry from(StatusChange change) {
            return new HistoryEntry(change.from().name(), change.to().name(), change.reasonCode(), change.detail(),
                    change.actor().toString(), change.at());
        }
    }

    static PaymentResponse from(PaymentInstruction p) {
        return new PaymentResponse(
                p.id(),
                p.endToEndId(),
                p.uetr(),
                p.status().name(),
                p.status().isoTransactionStatus(),
                p.rejectionReason(),
                p.rail() == null ? null : p.rail().name(),
                p.settlementDate(),
                p.amount().amount(),
                p.amount().currency().getCurrencyCode(),
                p.creditor().name(),
                p.creditorAccount().masked(),
                p.initiatedBy().toString(),
                p.history().stream().map(HistoryEntry::from).toList());
    }
}
