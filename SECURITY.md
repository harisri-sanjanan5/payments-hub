# Security policy

`payments-hub` is a demonstration system for a fictional bank. It holds only synthetic data and is not
deployed to production. We still treat security reports seriously, because the patterns here are meant
to be copied.

## Reporting a vulnerability

Report privately via **Security → Report a vulnerability** on this repository (GitHub private
vulnerability reporting). Do not open a public issue.

Please include the affected endpoint or class, a reproduction using synthetic data, and the impact.
We aim to acknowledge reports within three business days.

## Supported versions

Only the `main` branch is supported.

## Security controls in this repository

| Control | Where |
|---|---|
| CodeQL static analysis on every PR and weekly | `.github/workflows/codeql.yml` |
| Dependabot version and security updates | `.github/dependabot.yml` |
| Secret scanning and push protection | Repository settings |
| Branch protection: PR, passing checks and CODEOWNER review required for `main` | Repository rulesets |
| XXE-hardened XML parsing for ISO 20022 input | `iso20022/XmlSupport.java` |
| Sanctions screening fails closed | `adapter/screening/SanctionsServiceClient.java` |
| Maker-checker and human-only sanctions release | `application/PaymentService.java` |
| Account identifiers masked in API responses and audit | `domain/AccountRef.java` |

## Known limitations (tracked as issues)

- API caller identity is taken from request headers for demo purposes; production requires OAuth2/JWT.
