# Demo Walkthrough

Start the service:

```bash
mvn spring-boot:run
```

## 1. Verify health and seeded data

```bash
curl -s http://localhost:8080/api/v1/health | jq
curl -s "http://localhost:8080/api/v1/transactions" | jq 'length'
# Expected: 320
```

## 2. Upload settlement report 1 (AcquirerX)

```bash
curl -s -X POST http://localhost:8080/api/v1/settlements/reports \
  -H "Content-Type: application/json" \
  -d @src/main/resources/data/settlement-reports/report-acquirer-x.json | jq
```

## 3. Upload settlement report 2 (AcquirerY)

```bash
curl -s -X POST http://localhost:8080/api/v1/settlements/reports \
  -H "Content-Type: application/json" \
  -d @src/main/resources/data/settlement-reports/report-acquirer-y.json | jq
```

## 4. View reconciliation summary

```bash
curl -s "http://localhost:8080/api/v1/reconciliation/summary?from=2024-01-01&to=2024-01-20" | jq
```

Expected fields:
- `totalTransactionsCaptured` — transactions in date range
- `totalExpectedSettlementUsd` vs `totalActualSettlementUsd`
- `netCurrencyDriftLossUsd` — sum of currency drift discrepancies
- `discrepanciesByType` — counts per category

## 5. Query discrepancies with filters

All currency drift issues:

```bash
curl -s "http://localhost:8080/api/v1/reconciliation/discrepancies?type=CURRENCY_DRIFT" | jq
```

BRL discrepancies over $20:

```bash
curl -s "http://localhost:8080/api/v1/reconciliation/discrepancies?currency=BRL&minAmountUsd=20" | jq
```

Missing settlements:

```bash
curl -s "http://localhost:8080/api/v1/reconciliation/discrepancies?type=MISSING_TRANSACTION" | jq
# Expected: txn_0158, txn_0159, txn_0160
```

Fee mismatches from AcquirerX:

```bash
curl -s "http://localhost:8080/api/v1/reconciliation/discrepancies?type=FEE_MISMATCH&acquirer=ACQUIRER_X" | jq
```

## 6. Re-run reconciliation manually

```bash
curl -s -X POST http://localhost:8080/api/v1/reconciliation/run | jq
```
