package com.nimbus.reconciliation.repository.memory;

import com.nimbus.reconciliation.domain.Discrepancy;
import com.nimbus.reconciliation.repository.DiscrepancyFilter;
import com.nimbus.reconciliation.repository.DiscrepancyRepository;
import com.nimbus.reconciliation.time.UtcDateTime;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Repository
public class InMemoryDiscrepancyRepository implements DiscrepancyRepository {

    private final Map<String, Discrepancy> store = new ConcurrentHashMap<>();

    @Override
    public void saveAll(Collection<Discrepancy> discrepancies) {
        discrepancies.forEach(d -> store.put(d.getId(), d));
    }

    @Override
    public List<Discrepancy> findByFilter(DiscrepancyFilter filter) {
        return store.values().stream()
                .filter(d -> UtcDateTime.isWithinInclusive(d.getSettlementDate(), filter.getFrom(), filter.getTo()))
                .filter(d -> filter.getSourceCurrency() == null
                        || filter.getSourceCurrency() == d.getSourceCurrency())
                .filter(d -> filter.getType() == null || filter.getType() == d.getType())
                .filter(d -> filter.getAcquirer() == null || filter.getAcquirer().equalsIgnoreCase(d.getAcquirer()))
                .filter(d -> filter.getMinAmountUsd() == null
                        || d.getDifferenceUsd().abs().compareTo(filter.getMinAmountUsd()) >= 0)
                .filter(d -> filter.getSettlementReportId() == null
                        || filter.getSettlementReportId().equals(d.getSettlementReportId()))
                .filter(d -> filter.getReconciliationRunId() == null
                        || filter.getReconciliationRunId().equals(d.getReconciliationRunId()))
                .sorted((a, b) -> b.getDifferenceUsd().abs().compareTo(a.getDifferenceUsd().abs()))
                .toList();
    }
}
