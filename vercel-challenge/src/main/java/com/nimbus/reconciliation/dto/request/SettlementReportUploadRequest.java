package com.nimbus.reconciliation.dto.request;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.nimbus.reconciliation.time.UtcInstantDeserializer;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.List;

public record SettlementReportUploadRequest(
        @NotBlank String acquirer,
        @NotNull @JsonDeserialize(using = UtcInstantDeserializer.class) Instant reportDate,
        @NotEmpty @Valid List<SettlementEntryRequest> entries
) {
}
