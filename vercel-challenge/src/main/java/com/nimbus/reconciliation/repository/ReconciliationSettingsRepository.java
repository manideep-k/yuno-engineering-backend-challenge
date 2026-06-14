package com.nimbus.reconciliation.repository;

import com.nimbus.reconciliation.domain.ReconciliationSettings;

import java.util.Optional;

public interface ReconciliationSettingsRepository {

    Optional<ReconciliationSettings> find();

    ReconciliationSettings save(ReconciliationSettings settings);
}
