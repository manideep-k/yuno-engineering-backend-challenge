package com.nimbus.reconciliation.repository;

import com.nimbus.reconciliation.domain.Discrepancy;

import java.util.Collection;
import java.util.List;

public interface DiscrepancyRepository {

    void saveAll(Collection<Discrepancy> discrepancies);

    List<Discrepancy> findByFilter(DiscrepancyFilter filter);
}
