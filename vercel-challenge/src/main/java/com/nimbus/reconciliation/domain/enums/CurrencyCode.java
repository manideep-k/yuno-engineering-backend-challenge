package com.nimbus.reconciliation.domain.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

/**
 * ISO 4217 codes for currencies NimbusTravel operates in.
 * Transaction amounts are always stored in {@linkplain #name() source currency};
 * reconciliation discrepancies are normalized to {@link #USD}.
 */
public enum CurrencyCode {
    THB,
    BRL,
    CLP,
    PHP,
    MXN,
    VND,
    USD;

    @JsonCreator
    public static CurrencyCode fromValue(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Currency code is required");
        }
        return valueOf(value.trim().toUpperCase());
    }

    @JsonValue
    public String toJson() {
        return name();
    }
}
