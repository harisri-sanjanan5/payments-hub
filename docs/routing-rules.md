# Routing rules

`RailRouter` picks a rail in this order: book transfer, SWIFT, Fedwire, ACH.

Thresholds and cut-offs are in `application.yml` under `aurenor.payments`.

TODO: document each rule with examples, the cut-off behaviour around weekends and holidays, and how
Same Day ACH eligibility is decided.
