#!/usr/bin/env bash
# Walks through the main flows against a running payments-hub (default http://localhost:8080).
# Usage: ./scripts/demo.sh [base-url]
set -euo pipefail

BASE="${1:-http://localhost:8080}"
TODAY="$(date +%F)"
NEXT_WEEK="$(date -d '+7 days' +%F 2>/dev/null || date -v+7d +%F)"

json() { python3 -m json.tool; }

payment() {
  local e2e="$1" creditor="$2" amount="$3" date="$4" extra="${5:-}"
  cat <<EOF
{
  "endToEndId": "$e2e",
  "debtor": {"name": "Brightwater Orchard Supply Co", "country": "US"},
  "debtorAccount": {"accountNumber": "4001002001", "routingNumber": "152073419"},
  "creditor": {"name": "$creditor", "country": "US"},
  "creditorAccount": {"accountNumber": "778812340", "routingNumber": "159300266"},
  "amount": $amount,
  "currency": "USD",
  "requestedExecutionDate": "$date",
  "remittanceInformation": "Demo $e2e"$extra
}
EOF
}

echo "== 1. Same-day ACH payment"
payment "DEMO-ACH-$RANDOM" "Lindqvist Irrigation Services" 4200.00 "$TODAY" \
  | curl -s -X POST "$BASE/api/v1/payments" -H 'Content-Type: application/json' \
      -H "Idempotency-Key: $(uuidgen 2>/dev/null || date +%s%N)" -H 'X-Actor-Id: ops.analyst.jmorrow' -d @- | json

echo "== 2. Large payment routed to Fedwire"
WIRE_ID=$(payment "DEMO-WIRE-$RANDOM" "Coldwell Valley Land Trust" 300000.00 "$TODAY" \
  | curl -s -X POST "$BASE/api/v1/payments" -H 'Content-Type: application/json' -H 'X-Actor-Id: ops.analyst.jmorrow' -d @- \
  | python3 -c 'import json,sys; print(json.load(sys.stdin)["id"])')
curl -s "$BASE/api/v1/payments/$WIRE_ID/pacs008"; echo

echo "== 3. Sanctions hit is held for human review"
HELD_ID=$(payment "DEMO-HOLD-$RANDOM" "Kestrin, Borislav" 900.00 "$NEXT_WEEK" \
  | curl -s -X POST "$BASE/api/v1/payments" -H 'Content-Type: application/json' -H 'X-Actor-Id: ops.analyst.jmorrow' -d @- \
  | python3 -c 'import json,sys; print(json.load(sys.stdin)["id"])')
curl -s "$BASE/api/v1/reviews" | json

echo "== 4. An agent tries to release it (refused: 403)"
curl -s -o /dev/null -w '%{http_code}\n' -X POST "$BASE/api/v1/reviews/$HELD_ID" -H 'Content-Type: application/json' \
  -H 'X-Actor-Id: aava-payments-agent' -H 'X-Actor-Type: AGENT' -d '{"decision":"RELEASE","note":"auto"}'

echo "== 5. A human sanctions reviewer releases it"
curl -s -X POST "$BASE/api/v1/reviews/$HELD_ID" -H 'Content-Type: application/json' \
  -H 'X-Actor-Id: sanctions.reviewer.adeyemi' -d '{"decision":"RELEASE","note":"False positive: DOB and nationality differ"}' | json

echo "== 6. Audit trail"
curl -s "$BASE/api/v1/payments/$HELD_ID/audit" | json

echo "== 7. Nacha file for today's ACH payments"
curl -s -X POST "$BASE/api/v1/ach/files?settlementDate=$TODAY&modifier=A" -H 'X-Actor-Id: ops.analyst.jmorrow'; echo
