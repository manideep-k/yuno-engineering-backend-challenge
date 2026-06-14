package com.nimbus.reconciliation.repository;

import com.nimbus.reconciliation.domain.ReconciliationRun;

import java.util.Optional;

public interface ReconciliationRunRepository {

    ReconciliationRun save(ReconciliationRun run);

    Optional<ReconciliationRun> findById(String id);
}
