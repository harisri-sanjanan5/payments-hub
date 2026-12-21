# payments-hub architecture

## Context

`payments-hub` sits between Aurenor's customer channels and the payment rails. It owns the payment
lifecycle from receipt to submission. It does not hold balances (that is `core-ledger`) and it does not
own sanctions lists (that is `sanctions-screening`).

```mermaid
flowchart TB
    subgraph Channels
        DBP[digital-banking-portal]
        CM[cash-management]
    end
    subgraph Hub[payments-hub]
        API[REST API] --> APP[Application services]
        APP --> DOM[Domain: validation, routing, ISO 20022, Nacha]
        APP --> DB[(PostgreSQL: payments, history, audit, outbox)]
    end
    DBP --> API
    CM --> API
    APP -->|screen| SS[sanctions-screening]
    DB -.->|outbox relay| EV{{payments.events.v1}}
    EV -.-> CL[core-ledger]
    EV -.-> AML[aml-transaction-monitoring]
    APP -->|Nacha file| FEDACH[FedACH]
    APP -->|pacs.008| FW[Fedwire Funds]
    APP -->|pacs.008| SWIFT[SWIFT]
```

## Payment lifecycle

```mermaid
stateDiagram-v2
    [*] --> RECEIVED
    RECEIVED --> VALIDATED
    RECEIVED --> REJECTED
    VALIDATED --> SCREENED
    VALIDATED --> HELD_FOR_REVIEW
    HELD_FOR_REVIEW --> SCREENED: human release
    HELD_FOR_REVIEW --> REJECTED: human reject (RR04)
    SCREENED --> ROUTED
    ROUTED --> SUBMITTED
    SUBMITTED --> SETTLED
    SUBMITTED --> RETURNED
    SETTLED --> RETURNED
    REJECTED --> [*]
    RETURNED --> [*]
```

Transitions are enforced by `PaymentStatus.canTransitionTo`. Every transition records the actor
(human, agent or system), an optional ISO 20022 reason code, and a timestamp from the injected `Clock`.

## Consistency

A single use case (for example "submit a payment") runs in one database transaction that covers the
payment row, its status history, its audit entries and its outbox events. Downstream systems learn about
changes only through the outbox, so they never see a payment that was rolled back.

## Identity and controls

| Control | Enforced in | Notes |
|---|---|---|
| Validation before anything else | `PaymentService.submit` | All errors returned at once |
| Sanctions hold | `PaymentService.submit` | Debtor and creditor both screened |
| Human-only release, maker-checker | `PaymentService.review` | Agents receive HTTP 403 |
| Idempotency | `PaymentService.submit` + `idempotency_key` table | |
| Fail-closed screening | `SanctionsServiceClient` | Outage = hold, never release |
| Masking | `AccountRef.masked()` | API responses and audit details |

## Rail selection

See [routing-rules.md](routing-rules.md).
