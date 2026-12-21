package com.aurenor.payments.adapter.persistence;

import com.aurenor.payments.validation.InternalAccount;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Read model of Aurenor deposit accounts, replicated from core-ledger. */
@Entity
@Table(name = "account")
public class AccountEntity {

    @Id
    @Column(name = "account_number")
    private String accountNumber;

    @Column(name = "holder_name", nullable = false)
    private String holderName;

    @Column(nullable = false)
    private String status;

    @Column(nullable = false)
    private String currency;

    protected AccountEntity() {
    }

    InternalAccount toDomain() {
        return new InternalAccount(accountNumber, holderName, InternalAccount.Status.valueOf(status), currency);
    }
}
