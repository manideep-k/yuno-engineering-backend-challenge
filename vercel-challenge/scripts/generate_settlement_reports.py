#!/usr/bin/env python3
"""Generates settlement report JSON files matching DataSeeder transaction IDs."""

import json
import random
from datetime import date, timedelta
from decimal import Decimal, ROUND_HALF_UP
from pathlib import Path

CURRENCIES = ["THB", "BRL", "CLP", "PHP", "MXN", "VND"]
ACQUIRERS = ["ACQUIRER_X", "ACQUIRER_Y", "ACQUIRER_Z", "ACQUIRER_W"]
BASE_RATES = {
    "THB": Decimal("0.02850"),
    "BRL": Decimal("0.20500"),
    "CLP": Decimal("0.00112"),
    "PHP": Decimal("0.01800"),
    "MXN": Decimal("0.05850"),
    "VND": Decimal("0.000041"),
}
FEES = {
    "ACQUIRER_X": Decimal("2.8"),
    "ACQUIRER_Y": Decimal("2.5"),
    "ACQUIRER_Z": Decimal("3.0"),
    "ACQUIRER_W": Decimal("2.6"),
}
START = date(2024, 1, 1)


def to_utc_instant(d: date) -> str:
    return f"{d.isoformat()}T00:00:00Z"


def quantize(value):
    return value.quantize(Decimal("0.01"), rounding=ROUND_HALF_UP)


def rate_on(currency, d, rng):
    base = BASE_RATES[currency]
    jitter = Decimal(str(1.0 + (rng.random() - 0.5) * 0.02))
    return (base * jitter).quantize(Decimal("0.00000001"))


def build_transactions():
    rng = random.Random(42)
    txns = []
    for i in range(1, 321):
        txn_id = f"txn_{i:04d}"
        captured = START + timedelta(days=rng.randint(0, 13))
        currency = CURRENCIES[i % len(CURRENCIES)]
        acquirer = ACQUIRERS[i % len(ACQUIRERS)]
        usd_equiv = Decimal(10 + rng.randint(0, 1989))
        local = quantize(usd_equiv / BASE_RATES[currency])
        txns.append({
            "id": txn_id,
            "capturedAt": to_utc_instant(captured),
            "amount": str(local),
            "currency": currency,
            "acquirer": acquirer,
        })
    return txns


def expected_usd(txn, settlement_date, rates):
    amount = Decimal(txn["amount"])
    currency = txn["currency"]
    rate = rates[(currency, settlement_date)]
    gross = quantize(amount * rate)
    fee_pct = FEES[txn["acquirer"]]
    fee = quantize(gross * fee_pct / Decimal("100"))
    return gross, fee, quantize(gross - fee)


def build_rates(rng):
    rates = {}
    for day in range(20):
        d = START + timedelta(days=day)
        for currency in CURRENCIES:
            rates[(currency, d)] = rate_on(currency, d, rng)
    return rates


def build_entries(txns, exclude, drift, fee_mismatch, amount_error, rates):
    entries = []
    for txn in txns:
        if txn["id"] in exclude:
            continue
        captured = date.fromisoformat(txn["capturedAt"][:10])
        settlement_date = captured + timedelta(days=2)
        gross, fee, expected = expected_usd(txn, settlement_date, rates)
        settled = expected
        fees = fee

        if txn["id"] in drift:
            settled = quantize(expected * Decimal("0.94"))
        elif txn["id"] in fee_mismatch:
            fees = quantize(fee * Decimal("1.8"))
            settled = quantize(expected - (fees - fee))
        elif txn["id"] in amount_error:
            settled = quantize(expected * Decimal("0.50"))

        entries.append({
            "transactionId": txn["id"],
            "settledAmount": float(settled),
            "settlementCurrency": "USD",
            "settlementDate": to_utc_instant(settlement_date),
            "feesDeducted": float(fees),
            "originalTransactionDate": to_utc_instant(captured),
        })
    return entries


def main():
    rng = random.Random(42)
    rates = build_rates(rng)
    txns = build_transactions()

    report1 = {
        "acquirer": "ACQUIRER_X",
        "reportDate": to_utc_instant(date(2024, 1, 14)),
        "entries": build_entries(
            txns[:160],
            exclude={"txn_0158", "txn_0159", "txn_0160"},
            drift={f"txn_{i:04d}" for i in range(20, 28)},
            fee_mismatch={f"txn_{i:04d}" for i in range(30, 35)},
            amount_error={"txn_0035", "txn_0036"},
            rates=rates,
        ),
    }
    report2 = {
        "acquirer": "ACQUIRER_Y",
        "reportDate": to_utc_instant(date(2024, 1, 16)),
        "entries": build_entries(
            txns[160:],
            exclude=set(),
            drift={f"txn_{i:04d}" for i in range(180, 188)},
            fee_mismatch={f"txn_{i:04d}" for i in range(190, 195)},
            amount_error={"txn_0195", "txn_0196"},
            rates=rates,
        ),
    }

    out = Path("src/main/resources/data/settlement-reports")
    out.mkdir(parents=True, exist_ok=True)
    (out / "report-acquirer-x.json").write_text(json.dumps(report1, indent=2))
    (out / "report-acquirer-y.json").write_text(json.dumps(report2, indent=2))
    print(f"Wrote {len(report1['entries'])} + {len(report2['entries'])} settlement entries")


if __name__ == "__main__":
    main()
