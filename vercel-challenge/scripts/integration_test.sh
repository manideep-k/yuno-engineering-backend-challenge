#!/usr/bin/env bash
set -euo pipefail

BASE="${BASE_URL:-http://localhost:8080/api/v1}"
PY="${PYTHON:-python3}"
PASS=0
FAIL=0

check() {
  local name="$1" cond="$2"
  if eval "$cond"; then
    echo "✅ PASS: $name"
    PASS=$((PASS + 1))
  else
    echo "❌ FAIL: $name"
    FAIL=$((FAIL + 1))
  fi
}

echo "=== 1. Health ==="
HEALTH=$(curl -sf "$BASE/health")
echo "$HEALTH"
check "health UP" 'echo "$HEALTH" | grep -q UP'

echo ""
echo "=== 2. Transactions (expect 320) ==="
TXN_COUNT=$(curl -sf "$BASE/transactions" | "$PY" -c "import sys,json; print(len(json.load(sys.stdin)))")
echo "Count: $TXN_COUNT"
check "320 transactions" '[ "$TXN_COUNT" = "320" ]'

SAMPLE=$(curl -sf "$BASE/transactions" | "$PY" -c "import sys,json; print(json.dumps(json.load(sys.stdin)[0]))")
echo "Sample: $SAMPLE"
"$PY" -c "import json; d=json.loads('''$SAMPLE'''); assert 'sourceCurrency' in d and 'amount' in d; print('✅ PASS: transaction has sourceCurrency + amount')"
PASS=$((PASS + 1))

echo ""
echo "=== 3. Upload report 1 (AcquirerX) ==="
UPLOAD1=$(curl -sf -X POST "$BASE/settlements/reports" -H "Content-Type: application/json" -d @src/main/resources/data/settlement-reports/report-acquirer-x.json)
echo "$UPLOAD1" | "$PY" -m json.tool
REPORT1_ID=$(echo "$UPLOAD1" | "$PY" -c "import sys,json; print(json.load(sys.stdin)['id'])")
RUN1_ID=$(echo "$UPLOAD1" | "$PY" -c "import sys,json; print(json.load(sys.stdin)['reconciliationRunId'])")
ENTRY1=$(echo "$UPLOAD1" | "$PY" -c "import sys,json; print(json.load(sys.stdin)['entryCount'])")
DISC1=$(echo "$UPLOAD1" | "$PY" -c "import sys,json; print(json.load(sys.stdin)['discrepanciesFound'])")
check "157 entries" '[ "$ENTRY1" = "157" ]'
check "discrepancies on upload" '[ "$DISC1" -gt 0 ]'

echo ""
echo "=== 4. Upload report 2 (AcquirerY) ==="
UPLOAD2=$(curl -sf -X POST "$BASE/settlements/reports" -H "Content-Type: application/json" -d @src/main/resources/data/settlement-reports/report-acquirer-y.json)
echo "$UPLOAD2" | "$PY" -m json.tool
REPORT2_ID=$(echo "$UPLOAD2" | "$PY" -c "import sys,json; print(json.load(sys.stdin)['id'])")
RUN2_ID=$(echo "$UPLOAD2" | "$PY" -c "import sys,json; print(json.load(sys.stdin)['reconciliationRunId'])")
ENTRY2=$(echo "$UPLOAD2" | "$PY" -c "import sys,json; print(json.load(sys.stdin)['entryCount'])")
check "160 entries" '[ "$ENTRY2" = "160" ]'
check "unique upload ids" '[ "$REPORT1_ID" != "$REPORT2_ID" ] && [ "$RUN1_ID" != "$RUN2_ID" ]'

echo ""
echo "=== 5. Global summary ==="
SUMMARY=$(curl -sf "$BASE/reconciliation/summary?from=2024-01-01&to=2024-01-20")
echo "$SUMMARY" | "$PY" -m json.tool
SUMMARY_JSON="$SUMMARY" "$PY" <<'PY'
import json, os
s = json.loads(os.environ["SUMMARY_JSON"])
assert s["totalSettlementsProcessed"] == 317, s["totalSettlementsProcessed"]
assert s["totalDiscrepancies"] > 0
assert float(s["totalExpectedSettlementUsd"]) > 0
assert float(s["totalActualSettlementUsd"]) > 0
types = {b["type"]: b["count"] for b in s["discrepanciesByType"]}
assert types.get("CURRENCY_DRIFT", 0) >= 10
assert types.get("FEE_MISMATCH", 0) >= 5
assert types.get("MISSING_TRANSACTION", 0) >= 3
assert types.get("AMOUNT_ERROR", 0) >= 2
print("✅ PASS: global summary metrics and discrepancy breakdown")
PY
PASS=$((PASS + 1))

echo ""
echo "=== 6. Per-upload summary ==="
SUM1=$(curl -sf "$BASE/reconciliation/summary?from=2024-01-01&to=2024-01-20&settlementReportId=$REPORT1_ID")
REPORT1_ID="$REPORT1_ID" SUM1_JSON="$SUM1" "$PY" <<'PY'
import json, os
s = json.loads(os.environ["SUM1_JSON"])
assert s["settlementReportId"] == os.environ["REPORT1_ID"]
assert s["totalSettlementsProcessed"] == 157
assert s["totalDiscrepancies"] > 0
print("✅ PASS: report 1 scoped summary (157 settlements)")
PY
PASS=$((PASS + 1))

echo ""
echo "=== 7. Discrepancy filters ==="
DRIFT_COUNT=$(curl -sf "$BASE/reconciliation/discrepancies?type=CURRENCY_DRIFT" | "$PY" -c "import sys,json; print(len(json.load(sys.stdin)))")
echo "CURRENCY_DRIFT: $DRIFT_COUNT"
check "drift count >= 10" '[ "$DRIFT_COUNT" -ge 10 ]'

MISSING=$(curl -sf "$BASE/reconciliation/discrepancies?type=MISSING_TRANSACTION")
MISSING_JSON="$MISSING" "$PY" <<'PY'
import json, os
ids = {d["transactionId"] for d in json.loads(os.environ["MISSING_JSON"])}
expected = {"txn_0158", "txn_0159", "txn_0160"}
assert expected.issubset(ids), f"got {ids}"
print("✅ PASS: missing txns include txn_0158, txn_0159, txn_0160")
PY
PASS=$((PASS + 1))

FEE_COUNT=$(curl -sf "$BASE/reconciliation/discrepancies?type=FEE_MISMATCH&acquirer=ACQUIRER_X" | "$PY" -c "import sys,json; print(len(json.load(sys.stdin)))")
echo "FEE_MISMATCH ACQUIRER_X: $FEE_COUNT"
check "fee mismatches >= 3" '[ "$FEE_COUNT" -ge 3 ]'

BRL_COUNT=$(curl -sf "$BASE/reconciliation/discrepancies?currency=BRL&minAmountUsd=20" | "$PY" -c "import sys,json; print(len(json.load(sys.stdin)))")
echo "BRL > \$20: $BRL_COUNT"
check "BRL filter has results" '[ "$BRL_COUNT" -gt 0 ]'

echo ""
echo "=== 8. USD reporting on discrepancies ==="
SAMPLE_D=$(curl -sf "$BASE/reconciliation/discrepancies?type=CURRENCY_DRIFT" | "$PY" -c "import sys,json; print(json.dumps(json.load(sys.stdin)[0]))")
SAMPLE_D_JSON="$SAMPLE_D" "$PY" <<'PY'
import json, os
d = json.loads(os.environ["SAMPLE_D_JSON"])
assert d["reportingCurrency"] == "USD"
assert d["sourceCurrency"] in {"THB", "BRL", "CLP", "PHP", "MXN", "VND", "USD"}
assert "expectedAmountUsd" in d
print("✅ PASS: discrepancy uses USD reporting + sourceCurrency")
PY
PASS=$((PASS + 1))

echo ""
echo "=== 9. Manual reconciliation run ==="
RUN=$(curl -sf -X POST "$BASE/reconciliation/run")
echo "$RUN" | "$PY" -m json.tool
RUN_JSON="$RUN" "$PY" <<'PY'
import json, os
r = json.loads(os.environ["RUN_JSON"])
assert r["reconciliationRunId"]
assert r["discrepanciesFound"] > 0
print("✅ PASS: manual run returns run id + discrepancy count")
PY
PASS=$((PASS + 1))

echo ""
echo "=== 10. CSV upload ==="
CSV=$(curl -sf -X POST "$BASE/settlements/reports/csv" -F "acquirer=ACQUIRER_X" -F "reportDate=2024-01-14" -F "file=@src/main/resources/data/settlement-reports/report-acquirer-x.csv")
echo "$CSV" | "$PY" -m json.tool
check "csv upload works" 'echo "$CSV" | '"$PY"' -c "import sys,json; d=json.load(sys.stdin); exit(0 if d.get(\"entryCount\",0)>0 else 1)"'

echo ""
echo "========================================"
echo "TOTAL: $PASS passed, $FAIL failed"
[ "$FAIL" -eq 0 ]
