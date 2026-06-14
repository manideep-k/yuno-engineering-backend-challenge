package com.nimbus.reconciliation.repository;

import com.nimbus.reconciliation.domain.enums.CurrencyCode;
import com.nimbus.reconciliation.domain.enums.DiscrepancyType;

import java.math.BigDecimal;
import java.time.Instant;

public class DiscrepancyFilter {

    private Instant from;
    private Instant to;
    private CurrencyCode sourceCurrency;
    private DiscrepancyType type;
    private String acquirer;
    private BigDecimal minAmountUsd;
    private String settlementReportId;
    private String reconciliationRunId;

    public Instant getFrom() {
        return from;
    }

    public void setFrom(Instant from) {
        this.from = from;
    }

    public Instant getTo() {
        return to;
    }

    public void setTo(Instant to) {
        this.to = to;
    }

    public CurrencyCode getSourceCurrency() {
        return sourceCurrency;
    }

    public void setSourceCurrency(CurrencyCode sourceCurrency) {
        this.sourceCurrency = sourceCurrency;
    }

    public DiscrepancyType getType() {
        return type;
    }

    public void setType(DiscrepancyType type) {
        this.type = type;
    }

    public String getAcquirer() {
        return acquirer;
    }

    public void setAcquirer(String acquirer) {
        this.acquirer = acquirer;
    }

    public BigDecimal getMinAmountUsd() {
        return minAmountUsd;
    }

    public void setMinAmountUsd(BigDecimal minAmountUsd) {
        this.minAmountUsd = minAmountUsd;
    }

    public String getSettlementReportId() {
        return settlementReportId;
    }

    public void setSettlementReportId(String settlementReportId) {
        this.settlementReportId = settlementReportId;
    }

    public String getReconciliationRunId() {
        return reconciliationRunId;
    }

    public void setReconciliationRunId(String reconciliationRunId) {
        this.reconciliationRunId = reconciliationRunId;
    }
}
