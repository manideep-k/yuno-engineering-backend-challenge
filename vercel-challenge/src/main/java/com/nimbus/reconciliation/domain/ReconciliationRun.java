package com.nimbus.reconciliation.domain;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Metadata for one reconciliation execution. Each settlement report upload
 * produces its own run tied to a unique report id, even when content is duplicated.
 */
public class ReconciliationRun {

    private String id;
    private List<String> settlementReportIds = new ArrayList<>();
    private Instant completedAt;

    public ReconciliationRun() {
    }

    public ReconciliationRun(String id, List<String> settlementReportIds, Instant completedAt) {
        this.id = id;
        this.settlementReportIds = settlementReportIds != null
                ? new ArrayList<>(settlementReportIds) : new ArrayList<>();
        this.completedAt = completedAt;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public List<String> getSettlementReportIds() {
        return settlementReportIds;
    }

    public void setSettlementReportIds(List<String> settlementReportIds) {
        this.settlementReportIds = settlementReportIds;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }

    public void setCompletedAt(Instant completedAt) {
        this.completedAt = completedAt;
    }
}
