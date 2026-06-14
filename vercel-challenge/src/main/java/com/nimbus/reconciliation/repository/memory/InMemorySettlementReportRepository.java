package com.nimbus.reconciliation.repository.memory;

import com.nimbus.reconciliation.domain.SettlementEntry;
import com.nimbus.reconciliation.domain.SettlementReport;
import com.nimbus.reconciliation.repository.SettlementReportRepository;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Repository
public class InMemorySettlementReportRepository implements SettlementReportRepository {

    private final Map<String, SettlementReport> reports = new ConcurrentHashMap<>();

    @Override
    public SettlementReport save(SettlementReport report) {
        reports.put(report.getId(), report);
        return report;
    }

    @Override
    public List<SettlementReport> findAll() {
        return new ArrayList<>(reports.values());
    }

    @Override
    public Optional<SettlementReport> findById(String id) {
        return Optional.ofNullable(reports.get(id));
    }

    @Override
    public List<SettlementEntry> findAllEntries() {
        return reports.values().stream()
                .flatMap(r -> r.getEntries().stream())
                .toList();
    }

    @Override
    public Optional<SettlementEntry> findEntryByTransactionId(String transactionId) {
        return findAllEntries().stream()
                .filter(e -> e.getTransactionId().equals(transactionId))
                .findFirst();
    }
}
