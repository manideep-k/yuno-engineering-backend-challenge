package com.nimbus.reconciliation.service;

import com.nimbus.reconciliation.domain.ExchangeRate;
import com.nimbus.reconciliation.domain.enums.CurrencyCode;
import com.nimbus.reconciliation.exception.ResourceNotFoundException;
import com.nimbus.reconciliation.fx.ExchangeRateProvider;
import com.nimbus.reconciliation.repository.ExchangeRateRepository;
import com.nimbus.reconciliation.time.UtcDateTime;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;

@Service
public class ExchangeRateService {

    private final ExchangeRateRepository exchangeRateRepository;
    private final ExchangeRateProvider exchangeRateProvider;

    public ExchangeRateService(ExchangeRateRepository exchangeRateRepository,
                               ExchangeRateProvider exchangeRateProvider) {
        this.exchangeRateRepository = exchangeRateRepository;
        this.exchangeRateProvider = exchangeRateProvider;
    }

    public BigDecimal convertToUsd(BigDecimal amount, CurrencyCode fromCurrency, Instant at) {
        return convertToUsd(amount, fromCurrency.name(), at);
    }

    public BigDecimal convertToUsd(BigDecimal amount, String fromCurrency, Instant at) {
        BigDecimal rate = resolveRate(fromCurrency, "USD", at);
        return amount.multiply(rate).setScale(2, RoundingMode.HALF_UP);
    }

    public BigDecimal getRate(String fromCurrency, String toCurrency, Instant at) {
        return resolveRate(fromCurrency, toCurrency, at);
    }

    public void warmCache(Instant from, Instant to, String... currencies) {
        LocalDate start = UtcDateTime.utcLocalDate(from);
        LocalDate end = UtcDateTime.utcLocalDate(to);
        for (LocalDate day = start; !day.isAfter(end); day = day.plusDays(1)) {
            Instant effectiveAt = UtcDateTime.startOfUtcDay(day);
            for (String currency : currencies) {
                resolveRate(currency, "USD", effectiveAt);
            }
        }
    }

    private BigDecimal resolveRate(String fromCurrency, String toCurrency, Instant at) {
        if (fromCurrency.equalsIgnoreCase(toCurrency)) {
            return BigDecimal.ONE;
        }

        Instant effectiveAt = UtcDateTime.startOfUtcDay(UtcDateTime.utcLocalDate(at));

        return exchangeRateRepository
                .findByFromCurrencyAndToCurrencyAndEffectiveAt(fromCurrency, toCurrency, effectiveAt)
                .map(ExchangeRate::getRate)
                .orElseGet(() -> fetchAndCache(fromCurrency, toCurrency, effectiveAt));
    }

    private BigDecimal fetchAndCache(String fromCurrency, String toCurrency, Instant effectiveAt) {
        BigDecimal rate = exchangeRateProvider.fetchRate(fromCurrency, toCurrency, effectiveAt)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Exchange rate not found for " + fromCurrency + " -> " + toCurrency
                                + " on " + effectiveAt + " UTC (not in cache and provider returned no rate)"));

        exchangeRateRepository.save(new ExchangeRate(fromCurrency, toCurrency, effectiveAt, rate));
        return rate;
    }
}
