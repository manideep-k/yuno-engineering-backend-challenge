package com.nimbus.reconciliation.dto.response;

import com.nimbus.reconciliation.domain.enums.CurrencyCode;

import java.math.BigDecimal;

public record CurrencyBreakdown(
        CurrencyCode sourceCurrency,
        long count,
        BigDecimal totalDifferenceUsd
) {
}
