package com.nimbus.reconciliation.service;

import com.nimbus.reconciliation.config.ReconciliationSettingsDefaults;
import com.nimbus.reconciliation.domain.ExchangeRate;
import com.nimbus.reconciliation.domain.SettlementEntry;
import com.nimbus.reconciliation.domain.SettlementReport;
import com.nimbus.reconciliation.domain.Transaction;
import com.nimbus.reconciliation.domain.enums.CurrencyCode;
import com.nimbus.reconciliation.domain.enums.TransactionStatus;
import com.nimbus.reconciliation.fx.MockExchangeRateProvider;
import com.nimbus.reconciliation.repository.memory.InMemoryDiscrepancyRepository;
import com.nimbus.reconciliation.repository.memory.InMemoryExchangeRateRepository;
import com.nimbus.reconciliation.repository.memory.InMemoryReconciliationRunRepository;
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

class ReconciliationSummaryServiceTest {

    private ReconciliationService reconciliationService;
    private ReconciliationSummaryService summaryService;
    private String firstReportId;
    private String secondReportId;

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

        summaryService = new ReconciliationSummaryService(
                transactionRepository,
                settlementRepository,
                discrepancyRepository,
                reconciliationRunRepository,
                calculator);

        transactionRepository.save(new Transaction(
                "txn_captured",
                UtcDateTime.startOfUtcDay(LocalDate.of(2024, 1, 10)),
                new BigDecimal("12500"),
                CurrencyCode.THB,
                "ACQUIRER_X",
                TransactionStatus.CAPTURED));

        SettlementEntry entry = new SettlementEntry(
                "txn_captured",
                new BigDecimal("300.00"),
                CurrencyCode.USD,
                UtcDateTime.startOfUtcDay(LocalDate.of(2024, 1, 12)),
                new BigDecimal("15.00"),
                UtcDateTime.startOfUtcDay(LocalDate.of(2024, 1, 10)),
                "ACQUIRER_X");

        Instant rangeStart = UtcDateTime.startOfUtcDay(LocalDate.of(2024, 1, 1));
        Instant rangeEnd = UtcDateTime.endOfUtcDay(LocalDate.of(2024, 1, 31));

        firstReportId = reconciliationService.ingestReport(
                SettlementReport.create("ACQUIRER_X", rangeStart, List.of(entry))).report().getId();

        secondReportId = reconciliationService.ingestReport(
                SettlementReport.create("ACQUIRER_X", rangeStart, List.of(entry))).report().getId();

        assertNotEquals(firstReportId, secondReportId);
    }

    @Test
    void scopesSummaryToSingleSettlementReportUpload() {
        Instant from = UtcDateTime.startOfUtcDay(LocalDate.of(2024, 1, 1));
        Instant to = UtcDateTime.endOfUtcDay(LocalDate.of(2024, 1, 31));

        var firstSummary = summaryService.buildSummary(from, to, firstReportId, null);
        var secondSummary = summaryService.buildSummary(from, to, secondReportId, null);
        var globalSummary = summaryService.buildSummary(from, to, null, null);

        assertEquals(1, firstSummary.totalSettlementsProcessed());
        assertEquals(1, secondSummary.totalSettlementsProcessed());
        assertEquals(2, globalSummary.totalSettlementsProcessed());
        assertEquals(firstReportId, firstSummary.settlementReportId());
        assertEquals(secondReportId, secondSummary.settlementReportId());
        assertEquals(firstSummary.totalActualSettlementUsd(), secondSummary.totalActualSettlementUsd());
    }

    @Test
    void scopesSummaryToReconciliationRunFromUpload() {
        Instant from = UtcDateTime.startOfUtcDay(LocalDate.of(2024, 1, 1));
        Instant to = UtcDateTime.endOfUtcDay(LocalDate.of(2024, 1, 31));

        var ingest = reconciliationService.ingestReport(SettlementReport.create(
                "ACQUIRER_X",
                from,
                List.of(new SettlementEntry(
                        "txn_captured",
                        new BigDecimal("250.00"),
                        CurrencyCode.USD,
                        UtcDateTime.startOfUtcDay(LocalDate.of(2024, 1, 12)),
                        new BigDecimal("10.00"),
                        UtcDateTime.startOfUtcDay(LocalDate.of(2024, 1, 10)),
                        "ACQUIRER_X"))));

        var summary = summaryService.buildSummary(from, to, null, ingest.reconciliationRunId());

        assertEquals(1, summary.totalSettlementsProcessed());
        assertEquals(ingest.reconciliationRunId(), summary.reconciliationRunId());
        assertEquals(new BigDecimal("250.00"), summary.totalActualSettlementUsd());
    }
}
