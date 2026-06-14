package com.nimbus.reconciliation.dto.response;

import com.nimbus.reconciliation.domain.enums.CurrencyCode;
import com.nimbus.reconciliation.domain.enums.TransactionStatus;

import java.math.BigDecimal;
import java.time.Instant;

public record TransactionResponse(
        String id,
        Instant capturedAt,
        BigDecimal amount,
        CurrencyCode sourceCurrency,
        String acquirer,
        TransactionStatus status
) {
}
