package com.nimbus.reconciliation.fx;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Deterministic mock FX rates shared by {@link MockExchangeRateProvider} and test-data tooling.
 * Uses the same sequential {@link Random} sequence as the original {@code DataSeeder}.
 */
public final class MockExchangeRateSource {

    public static final String[] SUPPORTED_CURRENCIES = {"THB", "BRL", "CLP", "PHP", "MXN", "VND"};
    private static final LocalDate RATE_START = LocalDate.of(2024, 1, 1);
    private static final LocalDate RATE_END = LocalDate.of(2024, 1, 20);

    private static final Map<String, BigDecimal> BASE_RATES_TO_USD = Map.of(
            "THB", new BigDecimal("0.02850"),
            "BRL", new BigDecimal("0.20500"),
            "CLP", new BigDecimal("0.00112"),
            "PHP", new BigDecimal("0.01800"),
            "MXN", new BigDecimal("0.05850"),
            "VND", new BigDecimal("0.000041")
    );

    private static final Map<String, BigDecimal> CACHE = new ConcurrentHashMap<>();

    private MockExchangeRateSource() {
    }

    public static BigDecimal rateToUsd(String fromCurrency, LocalDate date) {
        if ("USD".equalsIgnoreCase(fromCurrency)) {
            return BigDecimal.ONE;
        }
        if (!BASE_RATES_TO_USD.containsKey(fromCurrency)
                || date.isBefore(RATE_START)
                || date.isAfter(RATE_END)) {
            return null;
        }
        String key = fromCurrency + "|" + date;
        return CACHE.computeIfAbsent(key, k -> computeRate(fromCurrency, date));
    }

    private static BigDecimal computeRate(String fromCurrency, LocalDate date) {
        Random random = new Random(42);
        for (LocalDate d = RATE_START; !d.isAfter(RATE_END); d = d.plusDays(1)) {
            for (String currency : SUPPORTED_CURRENCIES) {
                BigDecimal base = BASE_RATES_TO_USD.get(currency);
                double jitter = 1.0 + (random.nextDouble() - 0.5) * 0.02;
                BigDecimal rate = base.multiply(BigDecimal.valueOf(jitter))
                        .setScale(8, RoundingMode.HALF_UP);
                if (d.equals(date) && currency.equals(fromCurrency)) {
                    return rate;
                }
            }
        }
        return null;
    }
}
