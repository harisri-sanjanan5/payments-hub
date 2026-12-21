## What and why

<!-- One or two sentences. Link the issue: "Closes #123". -->

Closes #

## Author

- [ ] Human
- [ ] AI agent (name/version): <!-- e.g. aava-payments-agent v2.3 -->

## Change type

- [ ] Bug fix
- [ ] Feature / story
- [ ] Tests only
- [ ] Refactor (no behaviour change)
- [ ] Dependency / security remediation
- [ ] Documentation

## Controls checklist

- [ ] No real customer data, credentials or client names in code, tests, commits or this description
- [ ] Maker-checker, sanctions-hold and audit behaviour unchanged, or the change is called out below
- [ ] Applied Flyway migrations untouched; schema changes are in a new `V<n>__*.sql`
- [ ] `mvn verify` passes locally; new behaviour has tests
- [ ] Money handled as `BigDecimal` / minor units, never `double`

## Risk and rollback

<!-- What could go wrong in production, and how is it reverted? -->

## Evidence

<!-- Test output, sample pacs.008 / Nacha output, screenshots of API responses. -->
