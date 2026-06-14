package com.nimbus.reconciliation.domain;

import com.nimbus.reconciliation.domain.enums.CurrencyCode;
import com.nimbus.reconciliation.domain.enums.DiscrepancyType;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Discrepancy amounts are always stored in USD ({@link ReportingCurrency#CODE}).
 * {@link #sourceCurrency} records the original transaction currency for context and filtering.
 */
public class Discrepancy {

    private String id;
    private String transactionId;
    private DiscrepancyType type;
    private BigDecimal expectedAmountUsd;
    private BigDecimal actualAmountUsd;
    private BigDecimal differenceUsd;
    private CurrencyCode sourceCurrency;
    private String acquirer;
    private Instant settlementDate;
    private String details;
    /** Settlement report this discrepancy was produced from (null for global missing-txn scans). */
    private String settlementReportId;
    /** Unique ID grouping all discrepancies from one reconciliation execution. */
    private String reconciliationRunId;

    public Discrepancy() {
    }

    public Discrepancy(String id, String transactionId, DiscrepancyType type,
                       BigDecimal expectedAmountUsd, BigDecimal actualAmountUsd,
                       BigDecimal differenceUsd, CurrencyCode sourceCurrency, String acquirer,
                       Instant settlementDate, String details,
                       String settlementReportId, String reconciliationRunId) {
        this.id = id;
        this.transactionId = transactionId;
        this.type = type;
        this.expectedAmountUsd = expectedAmountUsd;
        this.actualAmountUsd = actualAmountUsd;
        this.differenceUsd = differenceUsd;
        this.sourceCurrency = sourceCurrency;
        this.acquirer = acquirer;
        this.settlementDate = settlementDate;
        this.details = details;
        this.settlementReportId = settlementReportId;
        this.reconciliationRunId = reconciliationRunId;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getTransactionId() {
        return transactionId;
    }

    public void setTransactionId(String transactionId) {
        this.transactionId = transactionId;
    }

    public DiscrepancyType getType() {
        return type;
    }

    public void setType(DiscrepancyType type) {
        this.type = type;
    }

    public BigDecimal getExpectedAmountUsd() {
        return expectedAmountUsd;
    }

    public void setExpectedAmountUsd(BigDecimal expectedAmountUsd) {
        this.expectedAmountUsd = expectedAmountUsd;
    }

    public BigDecimal getActualAmountUsd() {
        return actualAmountUsd;
    }

    public void setActualAmountUsd(BigDecimal actualAmountUsd) {
        this.actualAmountUsd = actualAmountUsd;
    }

    public BigDecimal getDifferenceUsd() {
        return differenceUsd;
    }

    public void setDifferenceUsd(BigDecimal differenceUsd) {
        this.differenceUsd = differenceUsd;
    }

    public CurrencyCode getSourceCurrency() {
        return sourceCurrency;
    }

    public void setSourceCurrency(CurrencyCode sourceCurrency) {
        this.sourceCurrency = sourceCurrency;
    }

    public CurrencyCode getReportingCurrency() {
        return ReportingCurrency.CODE;
    }

    public String getAcquirer() {
        return acquirer;
    }

    public void setAcquirer(String acquirer) {
        this.acquirer = acquirer;
    }

    public Instant getSettlementDate() {
        return settlementDate;
    }

    public void setSettlementDate(Instant settlementDate) {
        this.settlementDate = settlementDate;
    }

    public String getDetails() {
        return details;
    }

    public void setDetails(String details) {
        this.details = details;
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
