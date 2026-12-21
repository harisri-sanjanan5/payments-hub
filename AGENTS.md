# AGENTS.md

Operating rules for AI coding agents working in `payments-hub`. Humans should read it too: it is the
contract that lets agents work here safely.

## What an agent may do

- Pick up issues labelled `agent-ready`. One issue per branch, one branch per PR.
- Branch as `agent/<issue-number>-<short-slug>`, for example `agent/12-ach-entry-hash`.
- Change code, tests and docs needed for the issue. Add new Flyway migrations (`V<n>__description.sql`).
- Open a PR using the template, tick **AI agent** as author, and link the issue with `Closes #<n>`.
- Respond to review comments with further commits on the same branch.

## What an agent must not do

- Merge, approve, or dismiss reviews. Every merge needs a human CODEOWNER approval.
- Push to `main`, force-push, or rewrite history on shared branches.
- Weaken a control: sanctions holds, maker-checker in `PaymentService.review`, payment limits, audit logging,
  or the fail-closed behaviour of `SanctionsServiceClient`. If an issue seems to need this, stop and comment.
- Edit an applied migration (`V1__*`, `V2__*`). Schema changes always go in a new file.
- Modify `.github/workflows`, `CODEOWNERS` or this file unless the issue explicitly asks for it.
- Introduce real data: no real names, account numbers, routing numbers, BICs, client names or logos.
  Use the synthetic fixtures in `TestData` and `V2__synthetic_accounts.sql`.
- Add dependencies without stating why in the PR, and never with a known critical CVE.

## How to build and verify

```bash
mvn -B verify                 # unit + integration tests + coverage (target/site/jacoco)
docker compose up --build     # full stack on http://localhost:8080, Postgres on 5432
./scripts/demo.sh             # exercises the main flows against a running instance
```

A PR is ready for review only when `mvn verify` passes and every acceptance criterion in the issue has a test
or a reproducible piece of evidence in the PR description.

## Code map

| Package | Responsibility | Spring? |
|---|---|---|
| `domain` | Payment, money, parties, status machine, identifier checks (ABA, IBAN, BIC) | No |
| `validation` | Intake validation with ISO 20022 reason codes | No |
| `screening` | Sanctions screening port and local fuzzy matcher | No |
| `routing` | Rail selection, cut-offs, Federal Reserve business calendar | No |
| `iso20022` | pain.001 parsing, pacs.008 / pacs.002 generation | No |
| `ach` | Nacha file builder | No |
| `application` | Use cases and ports; controls are enforced here | No |
| `adapter.persistence` | JPA entities, repositories, outbox | Yes |
| `adapter.web` | REST API, DTOs, transaction boundary | Yes |
| `config` | Wiring and externalised configuration | Yes |

Domain packages are deliberately free of framework code, so they can be unit-tested in milliseconds.
Keep it that way: no Spring or JPA annotations below `adapter` and `config`.

## Conventions

- Money: `BigDecimal` in the domain, minor units (`long` cents) only inside file formats. Never `double`.
- Time: inject `Clock`; never call `LocalDate.now()` or `Instant.now()` without one in production code.
- Reason codes: use ISO 20022 `ExternalStatusReason1Code` values (`AC01`, `AM02`, `RR04`, ...).
- Commits: Conventional Commits (`fix(ach): ...`, `feat(routing): ...`, `test(iso20022): ...`).
- Logs and audit entries: mask account identifiers (`AccountRef.masked()`).

## Glossary

| Term | Meaning |
|---|---|
| pain.001 | Customer-to-bank credit transfer initiation (ISO 20022) |
| pacs.008 | Bank-to-bank customer credit transfer (ISO 20022) |
| pacs.002 | Payment status report (ISO 20022) |
| UETR | Unique end-to-end transaction reference (UUID v4) |
| ODFI / RDFI | Originating / receiving depository financial institution (ACH) |
| Same Day ACH | ACH settling on the business day it is submitted; Nacha per-payment limit applies |
| Maker-checker | The person who initiates an action cannot be the one who approves it |
