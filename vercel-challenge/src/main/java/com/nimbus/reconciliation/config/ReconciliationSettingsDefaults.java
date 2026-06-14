package com.nimbus.reconciliation.config;

import com.nimbus.reconciliation.domain.ReconciliationSettings;

import java.math.BigDecimal;
import java.util.Map;

public final class ReconciliationSettingsDefaults {

    private ReconciliationSettingsDefaults() {
    }

    public static ReconciliationSettings create() {
        ReconciliationSettings settings = new ReconciliationSettings();
        settings.setId(ReconciliationSettings.DEFAULT_ID);
        settings.setDiscrepancyThresholdPercent(new BigDecimal("1.0"));
        settings.setCurrencyDriftThresholdPercent(new BigDecimal("3.0"));
        settings.setFeeMismatchMinDeltaUsd(new BigDecimal("0.50"));
        settings.setFeeMismatchAttributionPercent(new BigDecimal("50.0"));
        settings.setAmountErrorThresholdPercent(new BigDecimal("5.0"));
        settings.setFxRateChangeThresholdPercent(new BigDecimal("1.0"));
        settings.setSettlementCurrency("USD");
        settings.setAcquirerFees(Map.of(
                "ACQUIRER_X", new BigDecimal("2.8"),
                "ACQUIRER_Y", new BigDecimal("2.5"),
                "ACQUIRER_Z", new BigDecimal("3.0"),
                "ACQUIRER_W", new BigDecimal("2.6")
        ));
        return settings;
    }
}
