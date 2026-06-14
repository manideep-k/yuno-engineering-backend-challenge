package com.nimbus.reconciliation.domain;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

public class ReconciliationSettings {

    public static final String DEFAULT_ID = "default";

    private String id = DEFAULT_ID;
    private BigDecimal discrepancyThresholdPercent;
    private BigDecimal currencyDriftThresholdPercent;
    private BigDecimal feeMismatchMinDeltaUsd;
    private BigDecimal feeMismatchAttributionPercent;
    private BigDecimal amountErrorThresholdPercent;
    private BigDecimal fxRateChangeThresholdPercent;
    private String settlementCurrency;
    private Map<String, BigDecimal> acquirerFees = new HashMap<>();

    public ReconciliationSettings() {
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public BigDecimal getDiscrepancyThresholdPercent() {
        return discrepancyThresholdPercent;
    }

    public void setDiscrepancyThresholdPercent(BigDecimal discrepancyThresholdPercent) {
        this.discrepancyThresholdPercent = discrepancyThresholdPercent;
    }

    public BigDecimal getCurrencyDriftThresholdPercent() {
        return currencyDriftThresholdPercent;
    }

    public void setCurrencyDriftThresholdPercent(BigDecimal currencyDriftThresholdPercent) {
        this.currencyDriftThresholdPercent = currencyDriftThresholdPercent;
    }

    public BigDecimal getFeeMismatchMinDeltaUsd() {
        return feeMismatchMinDeltaUsd;
    }

    public void setFeeMismatchMinDeltaUsd(BigDecimal feeMismatchMinDeltaUsd) {
        this.feeMismatchMinDeltaUsd = feeMismatchMinDeltaUsd;
    }

    public BigDecimal getFeeMismatchAttributionPercent() {
        return feeMismatchAttributionPercent;
    }

    public void setFeeMismatchAttributionPercent(BigDecimal feeMismatchAttributionPercent) {
        this.feeMismatchAttributionPercent = feeMismatchAttributionPercent;
    }

    public BigDecimal getAmountErrorThresholdPercent() {
        return amountErrorThresholdPercent;
    }

    public void setAmountErrorThresholdPercent(BigDecimal amountErrorThresholdPercent) {
        this.amountErrorThresholdPercent = amountErrorThresholdPercent;
    }

    public BigDecimal getFxRateChangeThresholdPercent() {
        return fxRateChangeThresholdPercent;
    }

    public void setFxRateChangeThresholdPercent(BigDecimal fxRateChangeThresholdPercent) {
        this.fxRateChangeThresholdPercent = fxRateChangeThresholdPercent;
    }

    public String getSettlementCurrency() {
        return settlementCurrency;
    }

    public void setSettlementCurrency(String settlementCurrency) {
        this.settlementCurrency = settlementCurrency;
    }

    public Map<String, BigDecimal> getAcquirerFees() {
        return acquirerFees;
    }

    public void setAcquirerFees(Map<String, BigDecimal> acquirerFees) {
        this.acquirerFees = acquirerFees != null ? new HashMap<>(acquirerFees) : new HashMap<>();
    }

    public BigDecimal feePercentFor(String acquirer) {
        return acquirerFees.getOrDefault(acquirer, BigDecimal.ZERO);
    }
}
