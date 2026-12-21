# Contributing

Humans and AI agents follow the same workflow. Agents additionally follow [AGENTS.md](AGENTS.md).

1. Start from an issue. If there isn't one, open it first, with acceptance criteria.
2. Branch from `main`: `feat/<n>-slug`, `fix/<n>-slug`, or `agent/<n>-slug` for agent work.
3. Keep domain code framework-free (see the code map in AGENTS.md).
4. Add or update tests. `mvn -B verify` must pass.
5. Open a PR with the template. CI, CodeQL and a CODEOWNER approval are required to merge.
6. Squash-merge with a Conventional Commit title.

## Local setup

Requirements: JDK 21, Maven 3.9+, Docker (optional).

```bash
mvn spring-boot:run           # in-memory H2, seeded with synthetic accounts
open http://localhost:8080/swagger-ui.html
```

## Data rules

Only synthetic data. Routing numbers in this repo use the unassigned `15`–`19` ABA prefix range,
BICs use test-BIC format (location code ending in `0`), and every name is invented.
