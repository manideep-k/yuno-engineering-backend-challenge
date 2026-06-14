package com.nimbus.reconciliation.repository.memory;

import com.nimbus.reconciliation.domain.ReconciliationRun;
import com.nimbus.reconciliation.repository.ReconciliationRunRepository;
import org.springframework.stereotype.Repository;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Repository
public class InMemoryReconciliationRunRepository implements ReconciliationRunRepository {

    private final Map<String, ReconciliationRun> runs = new ConcurrentHashMap<>();

    @Override
    public ReconciliationRun save(ReconciliationRun run) {
        runs.put(run.getId(), run);
        return run;
    }

    @Override
    public Optional<ReconciliationRun> findById(String id) {
        return Optional.ofNullable(runs.get(id));
    }
}
