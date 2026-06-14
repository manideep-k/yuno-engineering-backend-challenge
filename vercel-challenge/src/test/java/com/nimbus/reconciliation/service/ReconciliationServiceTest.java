package com.nimbus.reconciliation.service;

import com.nimbus.reconciliation.config.ReconciliationSettingsDefaults;
import com.nimbus.reconciliation.domain.ExchangeRate;
import com.nimbus.reconciliation.domain.SettlementEntry;
import com.nimbus.reconciliation.domain.SettlementReport;
import com.nimbus.reconciliation.domain.Transaction;
import com.nimbus.reconciliation.domain.enums.DiscrepancyType;
import com.nimbus.reconciliation.domain.ReportingCurrency;
import com.nimbus.reconciliation.domain.enums.CurrencyCode;
import com.nimbus.reconciliation.domain.enums.TransactionStatus;
import com.nimbus.reconciliation.fx.MockExchangeRateProvider;
import com.nimbus.reconciliation.repository.memory.InMemoryDiscrepancyRepository;
import com.nimbus.reconciliation.repository.memory.InMemoryReconciliationRunRepository;
import com.nimbus.reconciliation.repository.memory.InMemoryExchangeRateRepository;
import com.nimbus.reconciliation.repository.memory.InMemoryReconciliationSettingsRepository;
import com.nimbus.reconciliation.repository.memory.InMemorySettlementReportRepository;
import com.nimbus.reconciliation.repository.memory.InMemoryTransactionRepository;
import com.nimbus.reconciliation.time.UtcDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReconciliationServiceTest {

    private ReconciliationService reconciliationService;

    @BeforeEach
    void setUp() {
        InMemoryTransactionRepository transactionRepository = new InMemoryTransactionRepository();
        InMemorySettlementReportRepository settlementRepository = new InMemorySettlementReportRepository();
        InMemoryDiscrepancyRepository discrepancyRepository = new InMemoryDiscrepancyRepository();
        InMemoryReconciliationRunRepository reconciliationRunRepository = new InMemoryReconciliationRunRepository();
        InMemoryExchangeRateRepository rateRepository = new InMemoryExchangeRateRepository();

        rateRepository.save(new ExchangeRate("THB", "USD",
                UtcDateTime.startOfUtcDay(LocalDate.of(2024, 1, 10)), new BigDecimal("0.02850")));
        rateRepository.save(new ExchangeRate("THB", "USD",
                UtcDateTime.startOfUtcDay(LocalDate.of(2024, 1, 12)), new BigDecimal("0.02780")));

        InMemoryReconciliationSettingsRepository settingsRepository = new InMemoryReconciliationSettingsRepository();
        settingsRepository.save(ReconciliationSettingsDefaults.create());
        ReconciliationSettingsService settingsService = new ReconciliationSettingsService(settingsRepository);

        ExchangeRateService fxService = new ExchangeRateService(rateRepository, new MockExchangeRateProvider());
        ExpectedSettlementCalculator calculator = new ExpectedSettlementCalculator(fxService, settingsService);

        reconciliationService = new ReconciliationService(
                transactionRepository,
                settlementRepository,
                discrepancyRepository,
                reconciliationRunRepository,
                calculator,
                settingsService);

        Transaction captured = new Transaction(
                "txn_captured",
                UtcDateTime.startOfUtcDay(LocalDate.of(2024, 1, 10)),
                new BigDecimal("12500"),
                CurrencyCode.THB,
                "ACQUIRER_X",
                TransactionStatus.CAPTURED);
        transactionRepository.save(captured);

        Transaction missing = new Transaction(
                "txn_missing",
                UtcDateTime.startOfUtcDay(LocalDate.of(2024, 1, 11)),
                new BigDecimal("5000"),
                CurrencyCode.THB,
                "ACQUIRER_X",
                TransactionStatus.CAPTURED);
        transactionRepository.save(missing);

        SettlementReport report = SettlementReport.create(
                "ACQUIRER_X",
                UtcDateTime.startOfUtcDay(LocalDate.of(2024, 1, 14)),
                List.of(new SettlementEntry(
                        "txn_captured",
                        new BigDecimal("300.00"),
                        CurrencyCode.USD,
                        UtcDateTime.startOfUtcDay(LocalDate.of(2024, 1, 12)),
                        new BigDecimal("15.00"),
                        UtcDateTime.startOfUtcDay(LocalDate.of(2024, 1, 10)),
                        "ACQUIRER_X")));
        reconciliationService.ingestReport(report);
    }

    @Test
    void detectsMissingTransaction() {
        var result = reconciliationService.runReconciliation();
        assertTrue(result.discrepancies().stream()
                .anyMatch(d -> d.getTransactionId().equals("txn_missing")
                        && d.getType() == DiscrepancyType.MISSING_TRANSACTION));
    }

    @Test
    void flagsSettlementDiscrepancy() {
        var discrepancies = reconciliationService.runReconciliation();
        assertTrue(discrepancies.discrepancies().stream()
                .anyMatch(d -> d.getTransactionId().equals("txn_captured")));
        assertEquals(2, discrepancies.discrepancies().size());
    }

    @Test
    void linksDiscrepanciesToSettlementReport() {
        var result = reconciliationService.runReconciliation();
        assertTrue(result.discrepancies().stream()
                .allMatch(d -> result.reconciliationRunId().equals(d.getReconciliationRunId())));
        assertTrue(result.discrepancies().stream()
                .filter(d -> d.getType() != DiscrepancyType.MISSING_TRANSACTION)
                .allMatch(d -> d.getSettlementReportId() != null));
    }

    @Test
    void preservesHistoricalDiscrepanciesAcrossRuns() {
        var first = reconciliationService.runReconciliation();
        var second = reconciliationService.runReconciliation();
        assertNotEquals(first.reconciliationRunId(), second.reconciliationRunId());
    }

    @Test
    void storesTransactionsInSourceCurrencyAndDiscrepanciesInUsd() {
        var result = reconciliationService.runReconciliation();
        var capturedDiscrepancy = result.discrepancies().stream()
                .filter(d -> d.getTransactionId().equals("txn_captured"))
                .findFirst()
                .orElseThrow();

        assertEquals(CurrencyCode.THB, capturedDiscrepancy.getSourceCurrency());
        assertEquals(ReportingCurrency.CODE, capturedDiscrepancy.getReportingCurrency());
        assertTrue(capturedDiscrepancy.getExpectedAmountUsd().compareTo(new BigDecimal("12500")) < 0);
    }

    @Test
    void missingTransactionUsesCaptureDateForFiltering() {
        var result = reconciliationService.runReconciliation();
        var missing = result.discrepancies().stream()
                .filter(d -> d.getTransactionId().equals("txn_missing"))
                .findFirst()
                .orElseThrow();

        assertEquals(DiscrepancyType.MISSING_TRANSACTION, missing.getType());
        assertEquals(UtcDateTime.startOfUtcDay(LocalDate.of(2024, 1, 11)), missing.getSettlementDate());
    }
}
