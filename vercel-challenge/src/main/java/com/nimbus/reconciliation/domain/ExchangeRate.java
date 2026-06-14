package com.nimbus.reconciliation.domain;

import java.math.BigDecimal;
import java.time.Instant;

public class ExchangeRate {

    private String fromCurrency;
    private String toCurrency;
    /** Start of the UTC calendar day this rate applies to. */
    private Instant effectiveAt;
    private BigDecimal rate;

    public ExchangeRate() {
    }

    public ExchangeRate(String fromCurrency, String toCurrency, Instant effectiveAt, BigDecimal rate) {
        this.fromCurrency = fromCurrency;
        this.toCurrency = toCurrency;
        this.effectiveAt = effectiveAt;
        this.rate = rate;
    }

    public String getFromCurrency() {
        return fromCurrency;
    }

    public void setFromCurrency(String fromCurrency) {
        this.fromCurrency = fromCurrency;
    }

    public String getToCurrency() {
        return toCurrency;
    }

    public void setToCurrency(String toCurrency) {
        this.toCurrency = toCurrency;
    }

    public Instant getEffectiveAt() {
        return effectiveAt;
    }

    public void setEffectiveAt(Instant effectiveAt) {
        this.effectiveAt = effectiveAt;
    }

    public BigDecimal getRate() {
        return rate;
    }

    public void setRate(BigDecimal rate) {
        this.rate = rate;
    }
}
