package com.nimbus.reconciliation.fx;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;

@Component
@ConditionalOnProperty(name = "reconciliation.exchange-rate.provider", havingValue = "mock", matchIfMissing = true)
public class MockExchangeRateProvider implements ExchangeRateProvider {

    @Override
    public Optional<BigDecimal> fetchRate(String fromCurrency, String toCurrency, Instant at) {
        if (fromCurrency.equalsIgnoreCase(toCurrency)) {
            return Optional.of(BigDecimal.ONE);
        }
        if (!"USD".equalsIgnoreCase(toCurrency)) {
            return Optional.empty();
        }
        LocalDate utcDay = com.nimbus.reconciliation.time.UtcDateTime.utcLocalDate(at);
        BigDecimal rate = MockExchangeRateSource.rateToUsd(fromCurrency, utcDay);
        return rate == null ? Optional.empty() : Optional.of(rate);
    }
}
