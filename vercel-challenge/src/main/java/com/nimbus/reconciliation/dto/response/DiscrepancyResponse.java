package com.nimbus.reconciliation.dto.response;

import com.nimbus.reconciliation.domain.enums.CurrencyCode;
import com.nimbus.reconciliation.domain.enums.DiscrepancyType;

import java.math.BigDecimal;
import java.time.Instant;

public record DiscrepancyResponse(
        String id,
        String transactionId,
        DiscrepancyType type,
        BigDecimal expectedAmountUsd,
        BigDecimal actualAmountUsd,
        BigDecimal differenceUsd,
        CurrencyCode reportingCurrency,
        CurrencyCode sourceCurrency,
        String acquirer,
        Instant settlementDate,
        String details,
        String settlementReportId,
        String reconciliationRunId
) {
}
