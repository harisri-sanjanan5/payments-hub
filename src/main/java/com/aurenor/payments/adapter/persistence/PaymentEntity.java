package com.aurenor.payments.adapter.persistence;

import com.aurenor.payments.domain.AccountRef;
import com.aurenor.payments.domain.Actor;
import com.aurenor.payments.domain.Money;
import com.aurenor.payments.domain.Party;
import com.aurenor.payments.domain.PaymentInstruction;
import com.aurenor.payments.domain.PaymentRail;
import com.aurenor.payments.domain.PaymentStatus;
import com.aurenor.payments.domain.Priority;
import com.aurenor.payments.domain.StatusChange;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Currency;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "payment")
public class PaymentEntity {

    @Id
    private UUID id;

    @Column(name = "end_to_end_id", nullable = false)
    private String endToEndId;

    @Column(nullable = false)
    private UUID uetr;

    @Column(name = "message_id")
    private String messageId;

    @Column(name = "debtor_name", nullable = false)
    private String debtorName;

    @Column(name = "debtor_country", nullable = false)
    private String debtorCountry;

    @Column(name = "debtor_account_number")
    private String debtorAccountNumber;

    @Column(name = "debtor_routing_number")
    private String debtorRoutingNumber;

    @Column(name = "creditor_name", nullable = false)
    private String creditorName;

    @Column(name = "creditor_country", nullable = false)
    private String creditorCountry;

    @Column(name = "creditor_account_number")
    private String creditorAccountNumber;

    @Column(name = "creditor_iban")
    private String creditorIban;

    @Column(name = "creditor_routing_number")
    private String creditorRoutingNumber;

    @Column(name = "creditor_bic")
    private String creditorBic;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false)
    private String currency;

    @Column(name = "requested_execution_date", nullable = false)
    private LocalDate requestedExecutionDate;

    @Column(nullable = false)
    private String priority;

    @Column(name = "remittance_information")
    private String remittanceInformation;

    @Column(name = "purpose_code")
    private String purposeCode;

    @Column(name = "initiated_by_id", nullable = false)
    private String initiatedById;

    @Column(name = "initiated_by_type", nullable = false)
    private String initiatedByType;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column
    private String rail;

    @Column(name = "settlement_date")
    private LocalDate settlementDate;

    @Column(nullable = false)
    private String status;

    @Version
    private Long version;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "payment_status_history", joinColumns = @JoinColumn(name = "payment_id"))
    @OrderColumn(name = "seq")
    private List<StatusChangeEmbeddable> history = new ArrayList<>();

    protected PaymentEntity() {
    }

    static PaymentEntity from(PaymentInstruction p) {
        PaymentEntity e = new PaymentEntity();
        e.id = p.id();
        e.endToEndId = p.endToEndId();
        e.uetr = p.uetr();
        e.messageId = p.messageId();
        e.debtorName = p.debtor().name();
        e.debtorCountry = p.debtor().country();
        e.debtorAccountNumber = p.debtorAccount().accountNumber();
        e.debtorRoutingNumber = p.debtorAccount().routingNumber();
        e.creditorName = p.creditor().name();
        e.creditorCountry = p.creditor().country();
        e.creditorAccountNumber = p.creditorAccount().accountNumber();
        e.creditorIban = p.creditorAccount().iban();
        e.creditorRoutingNumber = p.creditorAccount().routingNumber();
        e.creditorBic = p.creditorAccount().bic();
        e.amount = p.amount().amount();
        e.currency = p.amount().currency().getCurrencyCode();
        e.requestedExecutionDate = p.requestedExecutionDate();
        e.priority = p.priority().name();
        e.remittanceInformation = p.remittanceInformation();
        e.purposeCode = p.purposeCode();
        e.initiatedById = p.initiatedBy().id();
        e.initiatedByType = p.initiatedBy().type().name();
        e.createdAt = p.createdAt();
        e.updateFrom(p);
        return e;
    }

    /** Copies the mutable part of the payment (status, route, history) onto a managed entity. */
    void updateFrom(PaymentInstruction p) {
        this.rail = p.rail() == null ? null : p.rail().name();
        this.settlementDate = p.settlementDate();
        this.status = p.status().name();
        List<StatusChange> changes = p.history();
        for (int i = history.size(); i < changes.size(); i++) {
            history.add(StatusChangeEmbeddable.from(changes.get(i)));
        }
    }

    PaymentInstruction toDomain() {
        return PaymentInstruction.builder()
                .id(id)
                .endToEndId(endToEndId)
                .uetr(uetr)
                .messageId(messageId)
                .debtor(new Party(debtorName, debtorCountry))
                .debtorAccount(new AccountRef(debtorAccountNumber, null, debtorRoutingNumber, null))
                .creditor(new Party(creditorName, creditorCountry))
                .creditorAccount(new AccountRef(creditorAccountNumber, creditorIban, creditorRoutingNumber, creditorBic))
                .amount(new Money(amount, Currency.getInstance(currency)))
                .requestedExecutionDate(requestedExecutionDate)
                .priority(Priority.valueOf(priority))
                .remittanceInformation(remittanceInformation)
                .purposeCode(purposeCode)
                .initiatedBy(new Actor(initiatedById, Actor.Type.valueOf(initiatedByType)))
                .createdAt(createdAt)
                .rail(rail == null ? null : PaymentRail.valueOf(rail))
                .settlementDate(settlementDate)
                .status(PaymentStatus.valueOf(status))
                .history(history.stream().map(StatusChangeEmbeddable::toDomain).toList())
                .build();
    }

    public UUID getId() {
        return id;
    }
}
