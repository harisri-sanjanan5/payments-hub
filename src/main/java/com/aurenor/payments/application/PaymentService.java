package com.aurenor.payments.application;

import com.aurenor.payments.application.port.AuditLog;
import com.aurenor.payments.application.port.EventPublisher;
import com.aurenor.payments.application.port.EventPublisher.PaymentEvent;
import com.aurenor.payments.application.port.IdempotencyStore;
import com.aurenor.payments.application.port.PaymentRepository;
import com.aurenor.payments.domain.Actor;
import com.aurenor.payments.domain.PaymentInstruction;
import com.aurenor.payments.domain.PaymentStatus;
import com.aurenor.payments.routing.RailRouter;
import com.aurenor.payments.routing.RoutingDecision;
import com.aurenor.payments.screening.SanctionsScreening;
import com.aurenor.payments.screening.ScreeningResult;
import com.aurenor.payments.validation.PaymentValidator;
import com.aurenor.payments.validation.ValidationError;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Orchestrates intake: validate -> screen -> route. Each step is a status transition
 * recorded in the payment history and the audit log.
 *
 * Controls enforced here:
 *   - Idempotency: a retried submission with the same key returns the original payment.
 *   - Sanctions hits are never auto-cleared; they wait for a human reviewer.
 *   - Maker-checker: the reviewer must be a human and must not be the initiator.
 */
public class PaymentService {

    /** ISO 20022 RR04 RegulatoryReason, used when a sanctions reviewer rejects a payment. */
    static final String REGULATORY_REASON = "RR04";

    private final PaymentValidator validator;
    private final SanctionsScreening screening;
    private final RailRouter router;
    private final PaymentRepository payments;
    private final IdempotencyStore idempotency;
    private final AuditLog audit;
    private final EventPublisher events;
    private final Clock clock;

    public PaymentService(PaymentValidator validator, SanctionsScreening screening, RailRouter router,
                          PaymentRepository payments, IdempotencyStore idempotency, AuditLog audit,
                          EventPublisher events, Clock clock) {
        this.validator = validator;
        this.screening = screening;
        this.router = router;
        this.payments = payments;
        this.idempotency = idempotency;
        this.audit = audit;
        this.events = events;
        this.clock = clock;
    }

    public PaymentInstruction submit(PaymentInstruction payment, String idempotencyKey) {
        if (idempotencyKey != null) {
            Optional<UUID> existing = idempotency.find(idempotencyKey);
            if (existing.isPresent()) {
                return get(existing.get());
            }
        }

        Actor initiator = payment.initiatedBy();
        record(payment, "RECEIVED", initiator, "Amount " + payment.amount() + ", creditor account "
                + payment.creditorAccount().masked());

        List<ValidationError> errors = validator.validate(payment);
        if (!errors.isEmpty()) {
            String detail = errors.stream()
                    .map(e -> e.reasonCode() + " " + e.field() + ": " + e.message())
                    .collect(Collectors.joining("; "));
            payment.transitionTo(PaymentStatus.REJECTED, errors.get(0).reasonCode(), detail, Actor.SYSTEM, now());
            return persist(payment, idempotencyKey, "REJECTED", detail);
        }
        payment.transitionTo(PaymentStatus.VALIDATED, null, null, Actor.SYSTEM, now());

        ScreeningResult debtorResult = screening.screen(payment.debtor());
        ScreeningResult creditorResult = screening.screen(payment.creditor());
        ScreeningResult hit = debtorResult.isPotentialMatch() ? debtorResult
                : creditorResult.isPotentialMatch() ? creditorResult : null;
        if (hit != null) {
            String detail = String.format("Potential sanctions match: '%s' ~ '%s' (score %.2f)",
                    hit.screenedName(), hit.matchedEntry(), hit.score());
            payment.transitionTo(PaymentStatus.HELD_FOR_REVIEW, null, detail, Actor.SYSTEM, now());
            PaymentInstruction held = persist(payment, idempotencyKey, "HELD_FOR_REVIEW", detail);
            publish("PaymentHeld", held);
            return held;
        }
        payment.transitionTo(PaymentStatus.SCREENED, null, null, Actor.SYSTEM, now());

        return route(payment, idempotencyKey);
    }

    /**
     * Decision on a payment held for sanctions review.
     *
     * @throws PolicyViolationException if the reviewer is not a human or is the initiator
     */
    public PaymentInstruction review(UUID paymentId, boolean release, Actor reviewer, String note) {
        PaymentInstruction payment = get(paymentId);
        if (payment.status() != PaymentStatus.HELD_FOR_REVIEW) {
            throw new IllegalStateException("Payment " + paymentId + " is " + payment.status() + ", not held for review");
        }
        if (reviewer.type() != Actor.Type.HUMAN) {
            throw new PolicyViolationException("Sanctions decisions require a human reviewer; " + reviewer + " is not");
        }
        if (reviewer.id().equals(payment.initiatedBy().id())) {
            throw new PolicyViolationException("Maker-checker: the initiator cannot review their own payment");
        }

        if (!release) {
            payment.transitionTo(PaymentStatus.REJECTED, REGULATORY_REASON, note, reviewer, now());
            PaymentInstruction rejected = persist(payment, null, "REVIEW_REJECTED", note);
            publish("PaymentRejected", rejected);
            return rejected;
        }
        payment.transitionTo(PaymentStatus.SCREENED, null, note, reviewer, now());
        record(payment, "REVIEW_RELEASED", reviewer, note);
        return route(payment, null);
    }

    public PaymentInstruction get(UUID id) {
        return payments.findById(id).orElseThrow(() -> new PaymentNotFoundException(id));
    }

    public List<PaymentInstruction> heldForReview() {
        return payments.findByStatus(PaymentStatus.HELD_FOR_REVIEW);
    }

    public List<AuditLog.Entry> auditTrail(UUID id) {
        get(id);
        return audit.forPayment(id);
    }

    private PaymentInstruction route(PaymentInstruction payment, String idempotencyKey) {
        RoutingDecision decision = router.route(payment);
        payment.assignRoute(decision.rail(), decision.settlementDate());
        String detail = decision.rail() + " settling " + decision.settlementDate() + " (" + decision.reason() + ")";
        payment.transitionTo(PaymentStatus.ROUTED, null, detail, Actor.SYSTEM, now());
        PaymentInstruction routed = persist(payment, idempotencyKey, "ROUTED", detail);
        publish("PaymentRouted", routed);
        return routed;
    }

    private PaymentInstruction persist(PaymentInstruction payment, String idempotencyKey, String action, String detail) {
        PaymentInstruction saved = payments.save(payment);
        if (idempotencyKey != null) {
            idempotency.remember(idempotencyKey, saved.id());
        }
        record(saved, action, Actor.SYSTEM, detail);
        return saved;
    }

    private void record(PaymentInstruction payment, String action, Actor actor, String detail) {
        audit.append(new AuditLog.Entry(payment.id(), action, actor, detail, now()));
    }

    private void publish(String type, PaymentInstruction payment) {
        events.publish(new PaymentEvent(type, payment.id(), payment.endToEndId(), payment.rail(),
                payment.amount().amount(), payment.amount().currency().getCurrencyCode(),
                payment.settlementDate(), now()));
    }

    private Instant now() {
        return clock.instant();
    }
}
