# payments-hub

[![CI](https://github.com/harisri-sanjanan5/payments-hub/actions/workflows/ci.yml/badge.svg)](https://github.com/harisri-sanjanan5/payments-hub/actions/workflows/ci.yml)
[![CodeQL](https://github.com/harisri-sanjanan5/payments-hub/actions/workflows/codeql.yml/badge.svg)](https://github.com/harisri-sanjanan5/payments-hub/actions/workflows/codeql.yml)

**Aurenor Bank's payments hub.** It takes customer credit transfers in (ISO 20022 pain.001 or JSON),
validates them, screens both parties for sanctions, and routes each payment to the right US or
cross-border rail: book transfer, ACH (standard or Same Day), Fedwire, or SWIFT. Every step is an explicit
status transition with an actor, a reason code and an audit entry.

> Aurenor Bank is fictional. All data in this repository is synthetic.
> This estate was built and is maintained with AI coding agents working under human review.

```mermaid
flowchart LR
    C[Corporate / retail channel] -->|pain.001 or JSON| V[Validate<br/>ISO reason codes]
    V -->|rejected| R[(REJECTED<br/>pacs.002 RJCT)]
    V --> S[Sanctions screening]
    S -->|potential match| H[HELD_FOR_REVIEW]
    H -->|human reviewer<br/>maker-checker| S2[SCREENED]
    S -->|clear| S2
    S2 --> RT{Rail router}
    RT -->|Aurenor creditor| BOOK[Book transfer]
    RT -->|USD, small| ACH[ACH / Same Day ACH<br/>Nacha file]
    RT -->|USD, urgent or large| FW[Fedwire<br/>pacs.008]
    RT -->|non-USD or non-US| SW[SWIFT<br/>pacs.008]
    RT -.->|PaymentRouted| O[(Outbox)] -.-> L[core-ledger<br/>aml-transaction-monitoring]
```

## What it does

| Capability | Detail |
|---|---|
| Intake | JSON API and ISO 20022 `pain.001.001.09` / `.11`, with group-header count and control-sum checks |
| Validation | ABA checksum, IBAN MOD 97, BIC format, account status, currency precision, limits, dates; failures return ISO 20022 reason codes (`AC01`, `AC04`, `AM02`, `DT01`, `RC01`, ...) |
| Sanctions | Debtor and creditor screened; hits held for a **human** reviewer, never auto-cleared; remote screening fails closed |
| Routing | Book / ACH / Same Day ACH / Fedwire / SWIFT, with ET cut-offs and the Federal Reserve holiday calendar |
| Messages | `pacs.008.001.08` for Fedwire (ABA agents) and SWIFT (BIC agents), `pacs.002.001.10` status reports |
| ACH | Nacha files: 94-character records, batch and file control totals, entry hash, blocking factor 10 |
| Controls | Maker-checker, agent restrictions, idempotency keys, masked identifiers, append-only audit, transactional outbox |

## Run it

```bash
# Zero dependencies: in-memory H2 with synthetic accounts
mvn spring-boot:run

# Or the full stack with PostgreSQL
docker compose up --build

# Walk through the main flows
./scripts/demo.sh
```

API docs: <http://localhost:8080/swagger-ui.html>

| Endpoint | Purpose |
|---|---|
| `POST /api/v1/payments` | Initiate a credit transfer (supports `Idempotency-Key`) |
| `POST /api/v1/payments/pain001` | Upload a pain.001 file |
| `GET /api/v1/payments/{id}` | Status, rail, settlement date, full history |
| `GET /api/v1/payments/{id}/audit` | Audit trail |
| `GET /api/v1/payments/{id}/pacs008` | Interbank message (Fedwire / SWIFT) |
| `GET /api/v1/payments/{id}/pacs002` | Status report |
| `GET /api/v1/reviews` | Payments held for sanctions review |
| `POST /api/v1/reviews/{id}` | Release or reject (human reviewers only) |
| `POST /api/v1/ach/files?settlementDate=` | Build the Nacha file for a settlement date |

## Design

- **Hexagonal core.** Everything under `domain`, `validation`, `screening`, `routing`, `iso20022`, `ach` and
  `application` is plain Java with no framework imports. Spring and JPA live only in `adapter` and `config`.
  The core unit tests run in well under a second.
- **Controls in the application layer**, not the UI or the database, so every channel gets them.
- **Agents are first-class actors.** `Actor.Type.AGENT` is recorded on every action they take, and the
  service refuses agent decisions where a human is required.

See [docs/architecture.md](docs/architecture.md) and the [decision records](docs/adr/).

## Working with agents

[AGENTS.md](AGENTS.md) defines what agents may and may not change. Issues labelled `agent-ready` carry
acceptance criteria an agent can satisfy. Every agent PR is reviewed and merged by a human CODEOWNER, with
CI and CodeQL required.

## Part of the Aurenor Bank estate

| Domain | Repositories |
|---|---|
| Retail | `digital-banking-portal`, `cards-platform`, `retail-lending-los`, **`payments-hub`** |
| Corporate | `cash-management`, `corporate-onboarding-kyc` |
| Trade finance | `trade-finance-lc` |
| Treasury | `fx-dealing`, `alm-liquidity` |
| Risk and compliance | `aml-transaction-monitoring`, `sanctions-screening` |
| Core and platform | `core-ledger`, `bank-platform-infra`, `agent-guardrails` |

## License

Demo use only; all rights reserved. See [LICENSE](LICENSE).
