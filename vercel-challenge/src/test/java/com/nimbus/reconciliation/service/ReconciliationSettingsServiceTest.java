package com.nimbus.reconciliation.service;

import com.nimbus.reconciliation.config.ReconciliationSettingsDefaults;
import com.nimbus.reconciliation.domain.ReconciliationSettings;
import com.nimbus.reconciliation.repository.memory.InMemoryReconciliationSettingsRepository;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ReconciliationSettingsServiceTest {

    @Test
    void returnsDefaultsWhenRepositoryIsEmpty() {
        ReconciliationSettingsService service = new ReconciliationSettingsService(
                new InMemoryReconciliationSettingsRepository());

        ReconciliationSettings settings = service.get();
        assertEquals(new BigDecimal("1.0"), settings.getDiscrepancyThresholdPercent());
        assertEquals(new BigDecimal("0.50"), settings.getFeeMismatchMinDeltaUsd());
        assertEquals(new BigDecimal("50.0"), settings.getFeeMismatchAttributionPercent());
        assertEquals(new BigDecimal("2.8"), settings.feePercentFor("ACQUIRER_X"));
    }

    @Test
    void returnsPersistedSettingsWhenPresent() {
        InMemoryReconciliationSettingsRepository repository = new InMemoryReconciliationSettingsRepository();
        ReconciliationSettings custom = ReconciliationSettingsDefaults.create();
        custom.setDiscrepancyThresholdPercent(new BigDecimal("2.5"));
        repository.save(custom);

        ReconciliationSettingsService service = new ReconciliationSettingsService(repository);
        assertEquals(new BigDecimal("2.5"), service.get().getDiscrepancyThresholdPercent());
    }
}
