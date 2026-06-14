package com.nimbus.reconciliation.dto.response;

import java.time.Instant;

public record SettlementReportResponse(
        String id,
        String acquirer,
        Instant reportDate,
        int entryCount,
        int discrepanciesFound,
        String reconciliationRunId
) {
}
