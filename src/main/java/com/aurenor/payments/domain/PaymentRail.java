package com.aurenor.payments.domain;

/** Settlement rails available to Aurenor Bank's payments hub. */
public enum PaymentRail {
    /** Internal transfer between two Aurenor accounts, posted directly to core-ledger. */
    BOOK,
    /** Nacha ACH credit via FedACH, standard or same-day. */
    ACH,
    /** Fedwire Funds Service, ISO 20022 pacs.008 (live format since July 2025). */
    FEDWIRE,
    /** Cross-border via SWIFT, ISO 20022 pacs.008 over the CBPR+ usage guidelines. */
    SWIFT
}
