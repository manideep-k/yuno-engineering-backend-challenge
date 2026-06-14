package com.nimbus.reconciliation.repository;

import com.nimbus.reconciliation.domain.SettlementEntry;
import com.nimbus.reconciliation.domain.SettlementReport;

import java.util.List;
import java.util.Optional;

public interface SettlementReportRepository {

    SettlementReport save(SettlementReport report);

    List<SettlementReport> findAll();

    Optional<SettlementReport> findById(String id);

    List<SettlementEntry> findAllEntries();

    Optional<SettlementEntry> findEntryByTransactionId(String transactionId);
}
