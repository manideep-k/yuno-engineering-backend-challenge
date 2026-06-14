package com.nimbus.reconciliation.fx;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;

/**
 * Fetches FX rates from an external source. Implementations may call a live API
 * or return deterministic mock rates for development.
 */
public interface ExchangeRateProvider {

    /**
     * @return the rate to convert one unit of {@code fromCurrency} into {@code toCurrency}
     *         on the given UTC instant (calendar day is derived in UTC), or empty if unavailable.
     */
    Optional<BigDecimal> fetchRate(String fromCurrency, String toCurrency, Instant at);
}
