# NimbusTravel Settlement Reconciliation API

Backend service that reconciles Yuno transaction records against acquirer settlement reports, detects discrepancies, and surfaces financial insights for NimbusTravel's finance team.

Built with **Java 21** and **Spring Boot 3.3**. Data is stored in-memory behind repository interfaces so a database implementation can be swapped in later.

> **Built with AI assistance (Cursor)**  
> This project was implemented with an AI coding agent guided by human prompts. See [How this was built (AI-assisted)](#how-this-was-built-ai-assisted) for the prompt history and design decisions driven by reviewer input.

---

## What was built

| Capability | Description |
|------------|-------------|
| **Settlement ingestion** | Upload acquirer reports via JSON or CSV; each upload gets a unique `settlementReportId` |
| **Transaction matching** | Match settlement entries to Yuno transactions by `transactionId` |
| **Expected settlement** | Compute expected USD payout using settlement-date FX + acquirer fee % |
| **Discrepancy detection** | Flag gaps above a configurable threshold (default 1%) |
| **Categorization** | `CURRENCY_DRIFT`, `FEE_MISMATCH`, `MISSING_TRANSACTION`, `AMOUNT_ERROR` |
| **Historical audit trail** | Discrepancies are append-only, keyed by `settlementReportId` and `reconciliationRunId` |
| **Summary API** | Aggregated metrics per date range, per upload, or per reconciliation run |
| **Query API** | Filter discrepancies by date, currency, type, acquirer, min USD amount |
| **Multi-currency** | Transactions stored in source currency; discrepancy reports always in USD |
| **Test data** | 320 seeded transactions + 2 settlement reports with intentional mismatches |

---

## Prerequisites

- Java 21+
- Maven 3.9+
- Python 3 (optional, to regenerate settlement report JSON)

---

## Setup and run

```bash
# Clone / open the project, then:
mvn -s .mvn/settings.xml spring-boot:run
```

If your environment uses a corporate Maven mirror, the `-s .mvn/settings.xml` flag forces Maven Central.

On first startup the service automatically seeds:

- **320 transactions** across 6 currencies (THB, BRL, CLP, PHP, MXN, VND) and 4 acquirers
- **Historical exchange rates** for Jan 1–20, 2024 (mock provider, cache-aside)
- **Reconciliation settings** (thresholds, per-acquirer fees)

Settlement reports are **not** auto-loaded — upload them via the API (see [DEMO.md](DEMO.md)).

### Health check

```bash
curl http://localhost:8080/api/v1/health
# → {"status":"UP"}
```

### Run unit tests

```bash
mvn -s .mvn/settings.xml test
```

### Run integration tests (server must be running)

```bash
# Terminal 1
mvn -s .mvn/settings.xml spring-boot:run

# Terminal 2
bash scripts/integration_test.sh
```

### Regenerate settlement report test data

```bash
python3 scripts/generate_settlement_reports.py
```

---

## API endpoints

### `POST /api/v1/settlements/reports`

Upload a settlement report (JSON). Triggers reconciliation automatically.

**Response:** `id`, `acquirer`, `reportDate`, `entryCount`, `discrepanciesFound`, `reconciliationRunId`

```json
{
  "acquirer": "ACQUIRER_X",
  "reportDate": "2024-01-14T00:00:00Z",
  "entries": [
    {
      "transactionId": "txn_0001",
      "settledAmount": 340.20,
      "settlementCurrency": "USD",
      "settlementDate": "2024-01-05T00:00:00Z",
      "feesDeducted": 9.80,
      "originalTransactionDate": "2024-01-03T00:00:00Z"
    }
  ]
}
```

### `POST /api/v1/settlements/reports/csv`

Upload via multipart form: `acquirer`, `reportDate`, `file` (CSV).

### `POST /api/v1/reconciliation/run`

Re-run reconciliation across all ingested reports. Returns a new `reconciliationRunId`.

### `GET /api/v1/reconciliation/summary`

| Parameter | Description |
|-----------|-------------|
| `from` | Range start (UTC ISO-8601 or date-only) |
| `to` | Range end (date-only `to` is end of UTC day, inclusive) |
| `settlementReportId` | Scope to a single upload (optional) |
| `reconciliationRunId` | Scope to a single reconciliation run (optional) |

### `GET /api/v1/reconciliation/discrepancies`

| Parameter | Description |
|-----------|-------------|
| `from` / `to` | Settlement date range |
| `currency` | Source currency filter (e.g. `BRL`) |
| `type` | `CURRENCY_DRIFT`, `FEE_MISMATCH`, `MISSING_TRANSACTION`, `AMOUNT_ERROR` |
| `acquirer` | e.g. `ACQUIRER_X` |
| `minAmountUsd` | Minimum absolute difference in USD |
| `settlementReportId` | Filter by upload |
| `reconciliationRunId` | Filter by run |

### `GET /api/v1/transactions`

List all seeded Yuno transaction records. Amounts are in **source currency** (`sourceCurrency` field).

### `GET /api/v1/health`

Service health check.

---

## Reconciliation logic

For each settlement entry:

1. **Match** by `transactionId` to a Yuno transaction
2. **Compute expected settlement (USD)**: captured amount × FX on **settlement date** − acquirer fee %
3. **Compute actual settlement (USD)** from settled amount and currency
4. **Flag** if `|actual − expected| / expected` exceeds threshold (default **1%**)
5. **Categorize** (in order):
   - `FEE_MISMATCH` — reported fees are materially higher and explain the gap
   - `CURRENCY_DRIFT` — FX-scale gap (≤15% of expected), fees are not the driver
   - `AMOUNT_ERROR` — large unexplained mismatch (e.g. ~50% short settlement)
6. **Missing transactions** — any `CAPTURED` transaction with no settlement entry across all uploads

Discrepancy amounts are always in **USD** (`reportingCurrency: "USD"`). The original transaction currency is preserved as `sourceCurrency`.

### Settings (repository-backed, not in `application.yml`)

| Setting | Default |
|---------|---------|
| `discrepancyThresholdPercent` | 1.0% |
| `currencyDriftThresholdPercent` | 3.0% |
| `feeMismatchMinDeltaUsd` | $0.50 |
| `feeMismatchAttributionPercent` | 50% |
| `amountErrorThresholdPercent` | 5.0% |
| Acquirer fees | X: 2.8%, Y: 2.5%, Z: 3.0%, W: 2.6% |

---

## Architecture

```
Controller → Service → Repository (interface)
                          └── InMemory* (current)
                          └── Jpa* (future)

ExchangeRateService → ExchangeRateRepository (cache)
                   → ExchangeRateProvider (mock | API)
```

All timestamps are stored and processed in **UTC**. See [DEMO.md](DEMO.md) for a full walkthrough.

---

## Planted test data discrepancies

Upload both reports from `src/main/resources/data/settlement-reports/`:

| Type | Transaction IDs | Description |
|------|-----------------|-------------|
| Missing settlement | `txn_0158`, `txn_0159`, `txn_0160` | Captured but excluded from report 1 |
| Currency drift (>3%) | `txn_0020`–`txn_0027`, `txn_0180`–`txn_0187` | Settled ~6% below expected |
| Fee mismatch | `txn_0030`–`txn_0034`, `txn_0190`–`txn_0194` | Reported fees ~80% higher |
| Amount error | `txn_0035`, `txn_0036`, `txn_0195`, `txn_0196` | Settled at ~50% of expected |

```bash
curl -X POST http://localhost:8080/api/v1/settlements/reports \
  -H "Content-Type: application/json" \
  -d @src/main/resources/data/settlement-reports/report-acquirer-x.json

curl -X POST http://localhost:8080/api/v1/settlements/reports \
  -H "Content-Type: application/json" \
  -d @src/main/resources/data/settlement-reports/report-acquirer-y.json

curl "http://localhost:8080/api/v1/reconciliation/discrepancies?type=MISSING_TRANSACTION"
```

---

## How this was built (AI-assisted)

This solution was developed as the [Yuno Engineering Challenge](test.html) using **Cursor** (AI pair-programming). The human author directed architecture and acceptance criteria; the AI agent implemented code, tests, and documentation iteratively.

### Prompts that shaped the application

These are the key questions and instructions **I (the author) gave the AI** to improve the build:

1. **Initial implementation** — *"Build the Settlement Reconciliation API from the challenge spec (`test.html`): Spring Boot, in-memory repos, seeded test data, reconciliation + summary + query APIs."*

2. **CSV support** — *"Add CSV upload for settlement reports, not just JSON."*

3. **UTC everywhere** — *"Standardize all dates to UTC instants; no `LocalDate` in domain models."*

4. **Historical discrepancies** — *"Don't delete all discrepancy records on re-run. Keep history and identify which settlement upload each discrepancy belongs to. Same report uploaded twice should be treated as separate uploads."*

5. **Currency model** — *"Transactions must be stored in source currency with the currency type persisted. Discrepancy reports should always be in USD."*

6. **Per-upload summary** — *"Can we get reconciliation summary scoped to a specific settlement report upload? Duplicate uploads should each have their own ID."*

7. **Spec audit** — *"Check if everything from `test.html` is implemented; call out gaps."*

8. **Live verification** — *"Spin up the server and run curl tests to verify expected results."*

9. **Bug fixes (this iteration)** — *"Fix missing-transaction queries (not returned by API) and fee-mismatch categorization. Update README with setup, what was built, and document the AI-assisted process with my prompts."*

### Design choices driven by those prompts

- **Append-only discrepancies** with `settlementReportId` + `reconciliationRunId` instead of wipe-and-replace
- **`CurrencyCode` enum** + `sourceCurrency` on transactions, `reportingCurrency: USD` on discrepancies
- **`ReconciliationRun` metadata** so summary can be scoped per upload or per run
- **Missing transactions use capture date** as `settlementDate` so date-filtered queries include them
- **Improved categorization** — fee mismatch when fees explain the gap; currency drift capped at plausible FX range (≤15%); amount errors for large unexplained gaps

---

## Project structure

```
src/main/java/com/nimbus/reconciliation/
├── config/          # Seeding, UTC/Jackson, FX provider wiring
├── controller/      # REST endpoints
├── domain/          # Entities, enums, settings
├── dto/             # Request/response records
├── exception/       # Global error handling
├── fx/              # Exchange rate providers
├── repository/      # Interfaces + in-memory implementations
├── service/         # Reconciliation, summary, FX, CSV parser
└── time/            # UTC parsing utilities

scripts/
├── generate_settlement_reports.py
└── integration_test.sh
```

---

## Configuration

See `.env.example` for optional FX API variables. `application.yml` only configures the FX provider:

```yaml
reconciliation:
  exchange-rate:
    provider: mock   # or api
```
