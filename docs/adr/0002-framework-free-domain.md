# ADR 0002: Framework-free domain core (ports and adapters)

- Status: Accepted
- Date: 2026-03-09

## Context

Payment rules (validation, cut-offs, file formats) change for regulatory reasons and must be tested
exhaustively. Tests that start a Spring context take seconds each, which discourages thorough testing.
We also expect AI coding agents to make many small, well-tested changes to these rules.

## Decision

Domain and application code is plain Java. It depends on ports (`PaymentRepository`, `AuditLog`,
`EventPublisher`, `IdempotencyStore`, `AccountDirectory`, `SanctionsScreening`), never on Spring or JPA.
Adapters in `adapter.*` implement the ports; `config.PaymentsConfiguration` wires them together.

## Consequences

- The domain test suite runs in under a second with in-memory adapters.
- Transaction boundaries live in the web adapter (`PaymentOperations`), not in the domain.
- Contributors must not add framework annotations below `adapter` and `config`. AGENTS.md states this rule.
