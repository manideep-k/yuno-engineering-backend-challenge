package com.nimbus.reconciliation.dto.response;

import com.nimbus.reconciliation.service.ReconciliationService;

import java.time.Instant;

public record ReconciliationRunResponse(
        String reconciliationRunId,
        int discrepanciesFound,
        Instant completedAt
) {

    public static ReconciliationRunResponse from(ReconciliationService.ReconciliationRunResult result) {
        return new ReconciliationRunResponse(
                result.reconciliationRunId(),
                result.discrepancies().size(),
                Instant.now());
    }
}
