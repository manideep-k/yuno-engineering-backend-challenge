package com.nimbus.reconciliation.repository.memory;

import com.nimbus.reconciliation.domain.ReconciliationSettings;
import com.nimbus.reconciliation.repository.ReconciliationSettingsRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

@Repository
public class InMemoryReconciliationSettingsRepository implements ReconciliationSettingsRepository {

    private final AtomicReference<ReconciliationSettings> store = new AtomicReference<>();

    @Override
    public Optional<ReconciliationSettings> find() {
        return Optional.ofNullable(store.get());
    }

    @Override
    public ReconciliationSettings save(ReconciliationSettings settings) {
        store.set(settings);
        return settings;
    }
}
