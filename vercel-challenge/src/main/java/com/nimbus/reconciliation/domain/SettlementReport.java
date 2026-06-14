package com.nimbus.reconciliation.domain;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class SettlementReport {

    private String id;
    private String acquirer;
    private Instant reportDate;
    private List<SettlementEntry> entries = new ArrayList<>();

    public SettlementReport() {
    }

    public SettlementReport(String id, String acquirer, Instant reportDate, List<SettlementEntry> entries) {
        this.id = id;
        this.acquirer = acquirer;
        this.reportDate = reportDate;
        this.entries = entries != null ? new ArrayList<>(entries) : new ArrayList<>();
    }

    public static SettlementReport create(String acquirer, Instant reportDate, List<SettlementEntry> entries) {
        return new SettlementReport(UUID.randomUUID().toString(), acquirer, reportDate, entries);
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getAcquirer() {
        return acquirer;
    }

    public void setAcquirer(String acquirer) {
        this.acquirer = acquirer;
    }

    public Instant getReportDate() {
        return reportDate;
    }

    public void setReportDate(Instant reportDate) {
        this.reportDate = reportDate;
    }

    public List<SettlementEntry> getEntries() {
        return entries;
    }

    public void setEntries(List<SettlementEntry> entries) {
        this.entries = entries;
    }
}
