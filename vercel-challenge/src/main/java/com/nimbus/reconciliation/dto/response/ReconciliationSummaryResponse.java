package com.nimbus.reconciliation.dto.response;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record ReconciliationSummaryResponse(
        Instant from,
        Instant to,
        String settlementReportId,
        String reconciliationRunId,
        long totalTransactionsCaptured,
        long totalSettlementsProcessed,
        BigDecimal totalExpectedSettlementUsd,
        BigDecimal totalActualSettlementUsd,
        BigDecimal netDifferenceUsd,
        BigDecimal netCurrencyDriftLossUsd,
        long totalDiscrepancies,
        List<DiscrepancyTypeBreakdown> discrepanciesByType,
        List<CurrencyBreakdown> discrepanciesByCurrency
) {
}
