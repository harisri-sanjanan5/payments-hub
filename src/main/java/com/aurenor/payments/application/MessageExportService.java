package com.aurenor.payments.application;

import com.aurenor.payments.domain.PaymentInstruction;
import com.aurenor.payments.iso20022.Pacs002Writer;
import com.aurenor.payments.iso20022.Pacs008Writer;

import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/** Renders ISO 20022 interbank messages for a payment. */
public class MessageExportService {

    private static final DateTimeFormatter BASIC_DATE = DateTimeFormatter.BASIC_ISO_DATE;

    private final PaymentService payments;
    private final Pacs008Writer pacs008;
    private final Pacs002Writer pacs002;
    private final Clock clock;

    public MessageExportService(PaymentService payments, Pacs008Writer pacs008, Pacs002Writer pacs002, Clock clock) {
        this.payments = payments;
        this.pacs008 = pacs008;
        this.pacs002 = pacs002;
        this.clock = clock;
    }

    public String pacs008(UUID paymentId) {
        PaymentInstruction payment = payments.get(paymentId);
        return pacs008.write(payment, newMessageId("P8"), clock.instant());
    }

    public String pacs002(UUID paymentId) {
        PaymentInstruction payment = payments.get(paymentId);
        return pacs002.write(payment, newMessageId("P2"), clock.instant());
    }

    private String newMessageId(String type) {
        long suffix = ThreadLocalRandom.current().nextLong(1_000_000_000L, 9_999_999_999L);
        return "AURN" + type + BASIC_DATE.format(LocalDate.now(clock)) + suffix;
    }
}
