package com.aurenor.payments.application;

import com.aurenor.payments.TestData;
import com.aurenor.payments.ach.NachaFileBuilder;
import com.aurenor.payments.adapter.inmemory.InMemoryAuditLog;
import com.aurenor.payments.adapter.inmemory.InMemoryIdempotencyStore;
import com.aurenor.payments.adapter.inmemory.InMemoryPaymentRepository;
import com.aurenor.payments.adapter.inmemory.RecordingEventPublisher;
import com.aurenor.payments.application.port.AuditLog;
import com.aurenor.payments.domain.AccountRef;
import com.aurenor.payments.domain.Party;
import com.aurenor.payments.domain.PaymentInstruction;
import com.aurenor.payments.domain.PaymentRail;
import com.aurenor.payments.domain.PaymentStatus;
import com.aurenor.payments.routing.BusinessCalendar;
import com.aurenor.payments.routing.RailRouter;
import com.aurenor.payments.routing.RoutingPolicy;
import com.aurenor.payments.screening.LocalWatchlistScreening;
import com.aurenor.payments.validation.PaymentLimits;
import com.aurenor.payments.validation.PaymentValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PaymentServiceTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 21);

    private InMemoryPaymentRepository repository;
    private InMemoryAuditLog audit;
    private RecordingEventPublisher events;
    private PaymentService service;
    private AchSubmissionService achSubmission;

    @BeforeEach
    void setUp() {
        Clock clock = TestData.newYorkClock("2026-12-21T11:00:00");
        repository = new InMemoryPaymentRepository();
        audit = new InMemoryAuditLog();
        events = new RecordingEventPublisher();
        service = new PaymentService(
                new PaymentValidator(TestData.accounts(), PaymentLimits.defaults(), clock),
                LocalWatchlistScreening.withDemoWatchlist(),
                new RailRouter(RoutingPolicy.defaults(), new BusinessCalendar(), clock),
                repository, new InMemoryIdempotencyStore(), audit, events, clock);
        achSubmission = new AchSubmissionService(repository,
                new NachaFileBuilder("150000015", "SYNTHETIC ACH OPERATOR", "152073419", "AURENOR BANK NA"),
                audit, events, clock);
    }

    @Test
    void cleanDomesticPaymentIsRoutedToSameDayAch() {
        PaymentInstruction payment = service.submit(TestData.domesticPayment("4200.00", TODAY).build(), "key-1");

        assertEquals(PaymentStatus.ROUTED, payment.status());
        assertEquals(PaymentRail.ACH, payment.rail());
        assertEquals(TODAY, payment.settlementDate());
        assertEquals(List.of(PaymentStatus.VALIDATED, PaymentStatus.SCREENED, PaymentStatus.ROUTED),
                payment.history().stream().map(c -> c.to()).toList());
        assertEquals("PaymentRouted", events.published().get(0).type());

        List<String> actions = audit.forPayment(payment.id()).stream().map(AuditLog.Entry::action).toList();
        assertEquals(List.of("RECEIVED", "ROUTED"), actions);
    }

    @Test
    void auditNeverContainsFullAccountNumber() {
        PaymentInstruction payment = service.submit(TestData.domesticPayment("4200.00", TODAY).build(), null);
        for (AuditLog.Entry entry : audit.forPayment(payment.id())) {
            assertTrue(entry.detail() == null || !entry.detail().contains("778812340"), entry.detail());
        }
    }

    @Test
    void invalidPaymentIsRejectedWithIsoReason() {
        PaymentInstruction payment = service.submit(TestData.domesticPayment("4200.00", TODAY)
                .debtorAccount(AccountRef.domestic(TestData.CLOSED_ACCOUNT, TestData.AURENOR_ROUTING)).build(), null);

        assertEquals(PaymentStatus.REJECTED, payment.status());
        assertEquals("AC04", payment.rejectionReason());
        assertTrue(events.published().isEmpty());
    }

    @Test
    void sanctionsHitIsHeldNotRouted() {
        PaymentInstruction payment = service.submit(TestData.domesticPayment("4200.00", TODAY)
                .creditor(new Party("Kestrin, Borislav", "US")).build(), null);

        assertEquals(PaymentStatus.HELD_FOR_REVIEW, payment.status());
        assertNull(payment.rail());
        assertEquals(1, service.heldForReview().size());
        assertEquals("PaymentHeld", events.published().get(0).type());
    }

    @Test
    void humanReviewerCanReleaseHeldPayment() {
        PaymentInstruction held = service.submit(TestData.domesticPayment("4200.00", TODAY)
                .creditor(new Party("Kestrin, Borislav", "US")).build(), null);

        PaymentInstruction released = service.review(held.id(), true, TestData.SANCTIONS_REVIEWER,
                "False positive: different date of birth and nationality");

        assertEquals(PaymentStatus.ROUTED, released.status());
        assertEquals(TestData.SANCTIONS_REVIEWER, released.history().get(2).actor());
    }

    @Test
    void humanReviewerCanRejectHeldPayment() {
        PaymentInstruction held = service.submit(TestData.domesticPayment("4200.00", TODAY)
                .creditor(new Party("Kestrin, Borislav", "US")).build(), null);

        PaymentInstruction rejected = service.review(held.id(), false, TestData.SANCTIONS_REVIEWER, "Confirmed match");

        assertEquals(PaymentStatus.REJECTED, rejected.status());
        assertEquals("RR04", rejected.rejectionReason());
    }

    @Test
    void agentCannotClearSanctionsHit() {
        PaymentInstruction held = service.submit(TestData.domesticPayment("4200.00", TODAY)
                .creditor(new Party("Kestrin, Borislav", "US")).build(), null);

        assertThrows(PolicyViolationException.class,
                () -> service.review(held.id(), true, TestData.CODING_AGENT, "looks fine"));
        assertEquals(PaymentStatus.HELD_FOR_REVIEW, service.get(held.id()).status());
    }

    @Test
    void initiatorCannotReviewOwnPayment() {
        PaymentInstruction held = service.submit(TestData.domesticPayment("4200.00", TODAY)
                .creditor(new Party("Kestrin, Borislav", "US")).build(), null);

        assertThrows(PolicyViolationException.class,
                () -> service.review(held.id(), true, TestData.OPS_ANALYST, "mine"));
    }

    @Test
    void retryWithSameIdempotencyKeyReturnsOriginalPayment() {
        PaymentInstruction first = service.submit(TestData.domesticPayment("4200.00", TODAY).build(), "retry-key");
        PaymentInstruction second = service.submit(TestData.domesticPayment("4200.00", TODAY).build(), "retry-key");

        assertEquals(first.id(), second.id());
        assertEquals(1, events.published().size());
    }

    @Test
    void unknownPaymentThrowsNotFound() {
        assertThrows(PaymentNotFoundException.class, () -> service.get(java.util.UUID.randomUUID()));
    }

    @Test
    void achFileSubmitsRoutedPaymentsForTheDay() {
        PaymentInstruction a = service.submit(TestData.domesticPayment("4200.00", TODAY).build(), null);
        PaymentInstruction b = service.submit(TestData.domesticPayment("80.15", TODAY).build(), null);
        service.submit(TestData.domesticPayment("300000.00", TODAY).build(), null); // Fedwire, not in file

        AchSubmissionService.AchFile file = achSubmission.createFile(TODAY, 'A', TestData.OPS_ANALYST);

        assertEquals(2, file.paymentIds().size());
        assertEquals(1, file.batchCount());
        assertTrue(file.content().contains("5220BRIGHTWATER ORCH"));
        assertEquals(PaymentStatus.SUBMITTED, service.get(a.id()).status());
        assertEquals(PaymentStatus.SUBMITTED, service.get(b.id()).status());
    }

    @Test
    void emptyAchFileWhenNothingRouted() {
        assertTrue(achSubmission.createFile(TODAY, 'A', TestData.OPS_ANALYST).isEmpty());
    }
}
