package com.aurenor.payments;

import com.aurenor.payments.adapter.inmemory.InMemoryAccountDirectory;
import com.aurenor.payments.domain.AccountRef;
import com.aurenor.payments.domain.Actor;
import com.aurenor.payments.domain.Money;
import com.aurenor.payments.domain.Party;
import com.aurenor.payments.domain.PaymentInstruction;
import com.aurenor.payments.validation.InternalAccount;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.concurrent.atomic.AtomicInteger;

/** Synthetic fixtures. Every name, account and routing number here is fictional. */
public final class TestData {

    public static final ZoneId NEW_YORK = ZoneId.of("America/New_York");

    /** Aurenor Bank's fictional routing number (unassigned 15xx ABA prefix). */
    public static final String AURENOR_ROUTING = "152073419";
    /** A fictional external bank, also in an unassigned ABA prefix range. */
    public static final String EXTERNAL_ROUTING = "159300266";
    public static final String EXTERNAL_ROUTING_2 = "164488128";

    public static final String ACTIVE_ACCOUNT = "4001002001";
    public static final String SECOND_ACTIVE_ACCOUNT = "4001002002";
    public static final String CLOSED_ACCOUNT = "4001002999";
    public static final String BLOCKED_ACCOUNT = "4001003000";

    public static final Actor OPS_ANALYST = Actor.human("ops.analyst.jmorrow");
    public static final Actor SANCTIONS_REVIEWER = Actor.human("sanctions.reviewer.adeyemi");
    public static final Actor CODING_AGENT = Actor.agent("aava-payments-agent");

    private static final AtomicInteger SEQUENCE = new AtomicInteger();

    private TestData() {
    }

    /** A clock fixed at the given New York local time. */
    public static Clock newYorkClock(String localDateTime) {
        return Clock.fixed(LocalDateTime.parse(localDateTime).atZone(NEW_YORK).toInstant(), NEW_YORK);
    }

    public static InMemoryAccountDirectory accounts() {
        return new InMemoryAccountDirectory()
                .add(new InternalAccount(ACTIVE_ACCOUNT, "Brightwater Orchard Supply Co", InternalAccount.Status.ACTIVE, "USD"))
                .add(new InternalAccount(SECOND_ACTIVE_ACCOUNT, "Kestrel Ridge Freight LLC", InternalAccount.Status.ACTIVE, "USD"))
                .add(new InternalAccount(CLOSED_ACCOUNT, "Former Customer Holdings", InternalAccount.Status.CLOSED, "USD"))
                .add(new InternalAccount(BLOCKED_ACCOUNT, "Frozen Account Trading", InternalAccount.Status.BLOCKED, "USD"));
    }

    /** A domestic USD credit from an active Aurenor account to an external US bank. */
    public static PaymentInstruction.Builder domesticPayment(String amount, LocalDate executionDate) {
        return PaymentInstruction.builder()
                .endToEndId("E2E-" + SEQUENCE.incrementAndGet())
                .debtor(new Party("Brightwater Orchard Supply Co", "US"))
                .debtorAccount(AccountRef.domestic(ACTIVE_ACCOUNT, AURENOR_ROUTING))
                .creditor(new Party("Lindqvist Irrigation Services", "US"))
                .creditorAccount(AccountRef.domestic("778812340", EXTERNAL_ROUTING))
                .amount(Money.usd(amount))
                .requestedExecutionDate(executionDate)
                .remittanceInformation("INV-2026-1184")
                .initiatedBy(OPS_ANALYST);
    }

    /** A EUR credit to a German IBAN (the ISO 13616 documentation example IBAN). */
    public static PaymentInstruction.Builder crossBorderPayment(String amount, LocalDate executionDate) {
        return PaymentInstruction.builder()
                .endToEndId("XB-" + SEQUENCE.incrementAndGet())
                .debtor(new Party("Brightwater Orchard Supply Co", "US"))
                .debtorAccount(AccountRef.domestic(ACTIVE_ACCOUNT, AURENOR_ROUTING))
                .creditor(new Party("Feldmann Agrartechnik GmbH", "DE"))
                .creditorAccount(AccountRef.international("DE89370400440532013000", "EXMPDEF0XXX"))
                .amount(Money.of(amount, "EUR"))
                .requestedExecutionDate(executionDate)
                .initiatedBy(OPS_ANALYST);
    }
}
