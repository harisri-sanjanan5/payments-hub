package com.aurenor.payments.domain;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * A single customer credit transfer as it moves through the hub.
 * Mirrors the ISO 20022 CreditTransferTransaction, flattened to what the hub needs.
 */
public final class PaymentInstruction {

    private final UUID id;
    private final String endToEndId;
    private final UUID uetr;
    private final String messageId;
    private final Party debtor;
    private final AccountRef debtorAccount;
    private final Party creditor;
    private final AccountRef creditorAccount;
    private final Money amount;
    private final LocalDate requestedExecutionDate;
    private final Priority priority;
    private final String remittanceInformation;
    private final String purposeCode;
    private final Actor initiatedBy;
    private final Instant createdAt;

    private PaymentRail rail;
    private LocalDate settlementDate;
    private PaymentStatus status;
    private final List<StatusChange> history;

    private PaymentInstruction(Builder b) {
        this.id = b.id != null ? b.id : UUID.randomUUID();
        this.endToEndId = Objects.requireNonNull(b.endToEndId, "endToEndId");
        this.uetr = b.uetr != null ? b.uetr : UUID.randomUUID();
        this.messageId = b.messageId;
        this.debtor = Objects.requireNonNull(b.debtor, "debtor");
        this.debtorAccount = Objects.requireNonNull(b.debtorAccount, "debtorAccount");
        this.creditor = Objects.requireNonNull(b.creditor, "creditor");
        this.creditorAccount = Objects.requireNonNull(b.creditorAccount, "creditorAccount");
        this.amount = Objects.requireNonNull(b.amount, "amount");
        this.requestedExecutionDate = Objects.requireNonNull(b.requestedExecutionDate, "requestedExecutionDate");
        this.priority = b.priority != null ? b.priority : Priority.NORM;
        this.remittanceInformation = b.remittanceInformation;
        this.purposeCode = b.purposeCode;
        this.initiatedBy = b.initiatedBy != null ? b.initiatedBy : Actor.SYSTEM;
        this.createdAt = b.createdAt != null ? b.createdAt : Instant.now();
        this.rail = b.rail;
        this.settlementDate = b.settlementDate;
        this.status = b.status != null ? b.status : PaymentStatus.RECEIVED;
        this.history = new ArrayList<>(b.history);
    }

    public static Builder builder() {
        return new Builder();
    }

    /**
     * Moves the payment to a new status, recording who did it and why.
     *
     * @throws IllegalStateException if the transition is not allowed from the current status
     */
    public void transitionTo(PaymentStatus target, String reasonCode, String detail, Actor actor, Instant at) {
        if (!status.canTransitionTo(target)) {
            throw new IllegalStateException("Payment " + id + " cannot move from " + status + " to " + target);
        }
        history.add(new StatusChange(status, target, reasonCode, detail, actor, at));
        status = target;
    }

    public void assignRoute(PaymentRail rail, LocalDate settlementDate) {
        this.rail = Objects.requireNonNull(rail, "rail");
        this.settlementDate = Objects.requireNonNull(settlementDate, "settlementDate");
    }

    /** The reason code of the most recent rejection, if any. */
    public String rejectionReason() {
        for (int i = history.size() - 1; i >= 0; i--) {
            StatusChange change = history.get(i);
            if (change.to() == PaymentStatus.REJECTED) {
                return change.reasonCode();
            }
        }
        return null;
    }

    public UUID id() { return id; }
    public String endToEndId() { return endToEndId; }
    public UUID uetr() { return uetr; }
    public String messageId() { return messageId; }
    public Party debtor() { return debtor; }
    public AccountRef debtorAccount() { return debtorAccount; }
    public Party creditor() { return creditor; }
    public AccountRef creditorAccount() { return creditorAccount; }
    public Money amount() { return amount; }
    public LocalDate requestedExecutionDate() { return requestedExecutionDate; }
    public Priority priority() { return priority; }
    public String remittanceInformation() { return remittanceInformation; }
    public String purposeCode() { return purposeCode; }
    public Actor initiatedBy() { return initiatedBy; }
    public Instant createdAt() { return createdAt; }
    public PaymentRail rail() { return rail; }
    public LocalDate settlementDate() { return settlementDate; }
    public PaymentStatus status() { return status; }
    public List<StatusChange> history() { return Collections.unmodifiableList(history); }

    public static final class Builder {
        private UUID id;
        private String endToEndId;
        private UUID uetr;
        private String messageId;
        private Party debtor;
        private AccountRef debtorAccount;
        private Party creditor;
        private AccountRef creditorAccount;
        private Money amount;
        private LocalDate requestedExecutionDate;
        private Priority priority;
        private String remittanceInformation;
        private String purposeCode;
        private Actor initiatedBy;
        private Instant createdAt;
        private PaymentRail rail;
        private LocalDate settlementDate;
        private PaymentStatus status;
        private final List<StatusChange> history = new ArrayList<>();

        private Builder() {
        }

        public Builder id(UUID id) { this.id = id; return this; }
        public Builder endToEndId(String endToEndId) { this.endToEndId = endToEndId; return this; }
        public Builder uetr(UUID uetr) { this.uetr = uetr; return this; }
        public Builder messageId(String messageId) { this.messageId = messageId; return this; }
        public Builder debtor(Party debtor) { this.debtor = debtor; return this; }
        public Builder debtorAccount(AccountRef debtorAccount) { this.debtorAccount = debtorAccount; return this; }
        public Builder creditor(Party creditor) { this.creditor = creditor; return this; }
        public Builder creditorAccount(AccountRef creditorAccount) { this.creditorAccount = creditorAccount; return this; }
        public Builder amount(Money amount) { this.amount = amount; return this; }
        public Builder requestedExecutionDate(LocalDate date) { this.requestedExecutionDate = date; return this; }
        public Builder priority(Priority priority) { this.priority = priority; return this; }
        public Builder remittanceInformation(String text) { this.remittanceInformation = text; return this; }
        public Builder purposeCode(String purposeCode) { this.purposeCode = purposeCode; return this; }
        public Builder initiatedBy(Actor actor) { this.initiatedBy = actor; return this; }
        public Builder createdAt(Instant createdAt) { this.createdAt = createdAt; return this; }
        public Builder rail(PaymentRail rail) { this.rail = rail; return this; }
        public Builder settlementDate(LocalDate settlementDate) { this.settlementDate = settlementDate; return this; }
        public Builder status(PaymentStatus status) { this.status = status; return this; }
        public Builder history(List<StatusChange> history) { this.history.addAll(history); return this; }

        public PaymentInstruction build() {
            return new PaymentInstruction(this);
        }
    }
}
