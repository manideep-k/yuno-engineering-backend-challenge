package com.nimbus.reconciliation.dto.response;

import com.nimbus.reconciliation.domain.enums.DiscrepancyType;

public record DiscrepancyTypeBreakdown(
        DiscrepancyType type,
        long count
) {
}
