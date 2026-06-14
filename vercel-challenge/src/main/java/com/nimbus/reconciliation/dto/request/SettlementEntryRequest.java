package com.nimbus.reconciliation.dto.request;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.nimbus.reconciliation.domain.enums.CurrencyCode;
import com.nimbus.reconciliation.time.UtcInstantDeserializer;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;
import java.time.Instant;

public record SettlementEntryRequest(
        @NotBlank String transactionId,
        @NotNull @PositiveOrZero BigDecimal settledAmount,
        @NotNull CurrencyCode settlementCurrency,
        @NotNull @JsonDeserialize(using = UtcInstantDeserializer.class) Instant settlementDate,
        @PositiveOrZero BigDecimal feesDeducted,
        @NotNull @JsonDeserialize(using = UtcInstantDeserializer.class) Instant originalTransactionDate
) {
}
