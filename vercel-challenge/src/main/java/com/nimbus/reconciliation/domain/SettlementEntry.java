package com.nimbus.reconciliation.domain;

import com.nimbus.reconciliation.domain.enums.CurrencyCode;

import java.math.BigDecimal;
import java.time.Instant;

public class SettlementEntry {

    private String transactionId;
    private BigDecimal settledAmount;
    private CurrencyCode settlementCurrency;
    private Instant settlementDate;
    private BigDecimal feesDeducted;
    private Instant originalTransactionDate;
    private String acquirer;

    public SettlementEntry() {
    }

    public SettlementEntry(String transactionId, BigDecimal settledAmount, CurrencyCode settlementCurrency,
                           Instant settlementDate, BigDecimal feesDeducted,
                           Instant originalTransactionDate, String acquirer) {
        this.transactionId = transactionId;
        this.settledAmount = settledAmount;
        this.settlementCurrency = settlementCurrency;
        this.settlementDate = settlementDate;
        this.feesDeducted = feesDeducted;
        this.originalTransactionDate = originalTransactionDate;
        this.acquirer = acquirer;
    }

    public String getTransactionId() {
        return transactionId;
    }

    public void setTransactionId(String transactionId) {
        this.transactionId = transactionId;
    }

    public BigDecimal getSettledAmount() {
        return settledAmount;
    }

    public void setSettledAmount(BigDecimal settledAmount) {
        this.settledAmount = settledAmount;
    }

    public CurrencyCode getSettlementCurrency() {
        return settlementCurrency;
    }

    public void setSettlementCurrency(CurrencyCode settlementCurrency) {
        this.settlementCurrency = settlementCurrency;
    }

    public Instant getSettlementDate() {
        return settlementDate;
    }

    public void setSettlementDate(Instant settlementDate) {
        this.settlementDate = settlementDate;
    }

    public BigDecimal getFeesDeducted() {
        return feesDeducted;
    }

    public void setFeesDeducted(BigDecimal feesDeducted) {
        this.feesDeducted = feesDeducted;
    }

    public Instant getOriginalTransactionDate() {
        return originalTransactionDate;
    }

    public void setOriginalTransactionDate(Instant originalTransactionDate) {
        this.originalTransactionDate = originalTransactionDate;
    }

    public String getAcquirer() {
        return acquirer;
    }

    public void setAcquirer(String acquirer) {
        this.acquirer = acquirer;
    }
}
