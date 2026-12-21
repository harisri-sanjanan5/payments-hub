# ADR 0001: ISO 20022 as the canonical payment model

- Status: Accepted
- Date: 2026-03-02

## Context

Aurenor receives payments as JSON from digital channels, as pain.001 files from corporates, and must emit
Nacha files, Fedwire messages and SWIFT messages. Fedwire Funds moved to ISO 20022 in July 2025 and
SWIFT cross-border payments use ISO 20022 (CBPR+). Mapping every input to every output directly would
create N x M translations.

## Decision

The internal `PaymentInstruction` follows ISO 20022 credit-transfer semantics (end-to-end ID, UETR,
debtor/creditor/agents, instructed amount, purpose, unstructured remittance). Every inbound format maps
into it, and every outbound format maps out of it. Reason codes use the ISO 20022 external code sets.

## Consequences

- Adding a rail means one new outbound mapper.
- Nacha is the exception: it is not ISO 20022, so `NachaFileBuilder` maps from the canonical model and
  loses fields Nacha cannot carry (purpose code, most remittance information beyond addenda).
- Field lengths follow ISO 20022 limits (Max35Text, Max140Text), which are checked at intake.
