package com.nimbus.reconciliation.service;

import com.nimbus.reconciliation.config.ReconciliationSettingsDefaults;
import com.nimbus.reconciliation.domain.ReconciliationSettings;
import com.nimbus.reconciliation.repository.ReconciliationSettingsRepository;
import org.springframework.stereotype.Service;

@Service
public class ReconciliationSettingsService {

    private final ReconciliationSettingsRepository settingsRepository;

    public ReconciliationSettingsService(ReconciliationSettingsRepository settingsRepository) {
        this.settingsRepository = settingsRepository;
    }

    /**
     * Returns persisted settings, or built-in defaults when none have been stored yet.
     */
    public ReconciliationSettings get() {
        return settingsRepository.find().orElseGet(ReconciliationSettingsDefaults::create);
    }

    public ReconciliationSettings save(ReconciliationSettings settings) {
        return settingsRepository.save(settings);
    }
}
