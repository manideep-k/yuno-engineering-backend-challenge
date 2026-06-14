package com.nimbus.reconciliation.service;

import com.nimbus.reconciliation.domain.Discrepancy;
import com.nimbus.reconciliation.domain.ReconciliationRun;
import com.nimbus.reconciliation.domain.SettlementEntry;
import com.nimbus.reconciliation.domain.SettlementReport;
import com.nimbus.reconciliation.domain.Transaction;
import com.nimbus.reconciliation.domain.enums.CurrencyCode;
import com.nimbus.reconciliation.domain.enums.DiscrepancyType;
import com.nimbus.reconciliation.domain.enums.TransactionStatus;
import com.nimbus.reconciliation.dto.response.CurrencyBreakdown;
import com.nimbus.reconciliation.dto.response.DiscrepancyTypeBreakdown;
import com.nimbus.reconciliation.dto.response.ReconciliationSummaryResponse;
import com.nimbus.reconciliation.exception.ResourceNotFoundException;
import com.nimbus.reconciliation.repository.DiscrepancyFilter;
import com.nimbus.reconciliation.repository.DiscrepancyRepository;
import com.nimbus.reconciliation.repository.ReconciliationRunRepository;
import com.nimbus.reconciliation.repository.SettlementReportRepository;
import com.nimbus.reconciliation.repository.TransactionRepository;
import com.nimbus.reconciliation.time.UtcDateTime;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

@Service
public class ReconciliationSummaryService {

    private final TransactionRepository transactionRepository;
    private final SettlementReportRepository settlementReportRepository;
    private final DiscrepancyRepository discrepancyRepository;
    private final ReconciliationRunRepository reconciliationRunRepository;
    private final ExpectedSettlementCalculator calculator;

    public ReconciliationSummaryService(TransactionRepository transactionRepository,
                                          SettlementReportRepository settlementReportRepository,
                                          DiscrepancyRepository discrepancyRepository,
                                          ReconciliationRunRepository reconciliationRunRepository,
                                          ExpectedSettlementCalculator calculator) {
        this.transactionRepository = transactionRepository;
        this.settlementReportRepository = settlementReportRepository;
        this.discrepancyRepository = discrepancyRepository;
        this.reconciliationRunRepository = reconciliationRunRepository;
        this.calculator = calculator;
    }

    public ReconciliationSummaryResponse buildSummary(Instant from, Instant to,
                                                      String settlementReportId,
                                                      String reconciliationRunId) {
        boolean scoped = settlementReportId != null || reconciliationRunId != null;
        List<SettlementReport> reports = resolveReports(settlementReportId, reconciliationRunId);

        List<SettlementEntry> settlements = reports.stream()
                .flatMap(report -> report.getEntries().stream())
                .filter(entry -> UtcDateTime.isWithinInclusive(entry.getSettlementDate(), from, to))
                .toList();

        BigDecimal totalExpectedUsd = BigDecimal.ZERO;
        BigDecimal totalActualUsd = BigDecimal.ZERO;

        for (SettlementEntry entry : settlements) {
            Transaction txn = transactionRepository.findById(entry.getTransactionId()).orElse(null);
            if (txn != null) {
                totalExpectedUsd = totalExpectedUsd.add(calculator.expectedSettlementUsd(txn, entry));
            }
            totalActualUsd = totalActualUsd.add(calculator.actualSettlementUsd(entry));
        }

        DiscrepancyFilter filter = new DiscrepancyFilter();
        if (!scoped) {
            filter.setFrom(from);
            filter.setTo(to);
        }
        filter.setSettlementReportId(settlementReportId);
        filter.setReconciliationRunId(reconciliationRunId);
        List<Discrepancy> discrepancies = discrepancyRepository.findByFilter(filter);

        long capturedCount = scoped
                ? countCapturedTransactionsInSettlements(settlements)
                : transactionRepository
                        .findByStatusAndCapturedAtBetween(TransactionStatus.CAPTURED, from, to)
                        .size();

        Map<DiscrepancyType, Long> byType = new EnumMap<>(DiscrepancyType.class);
        for (DiscrepancyType type : DiscrepancyType.values()) {
            byType.put(type, 0L);
        }
        Map<CurrencyCode, CurrencyBreakdown> byCurrency = new HashMap<>();
        BigDecimal netDriftLoss = BigDecimal.ZERO;

        for (Discrepancy d : discrepancies) {
            byType.merge(d.getType(), 1L, Long::sum);
            if (d.getType() == DiscrepancyType.CURRENCY_DRIFT) {
                netDriftLoss = netDriftLoss.add(d.getDifferenceUsd());
            }
            byCurrency.compute(d.getSourceCurrency(), (k, v) -> {
                if (v == null) {
                    return new CurrencyBreakdown(k, 1L, d.getDifferenceUsd().abs());
                }
                return new CurrencyBreakdown(k, v.count() + 1, v.totalDifferenceUsd().add(d.getDifferenceUsd().abs()));
            });
        }

        List<DiscrepancyTypeBreakdown> typeBreakdowns = byType.entrySet().stream()
                .map(e -> new DiscrepancyTypeBreakdown(e.getKey(), e.getValue()))
                .toList();

        return new ReconciliationSummaryResponse(
                from,
                to,
                settlementReportId,
                reconciliationRunId,
                capturedCount,
                settlements.size(),
                totalExpectedUsd.setScale(2, RoundingMode.HALF_UP),
                totalActualUsd.setScale(2, RoundingMode.HALF_UP),
                totalActualUsd.subtract(totalExpectedUsd).setScale(2, RoundingMode.HALF_UP),
                netDriftLoss.setScale(2, RoundingMode.HALF_UP),
                discrepancies.size(),
                typeBreakdowns,
                byCurrency.values().stream().toList()
        );
    }

    private List<SettlementReport> resolveReports(String settlementReportId, String reconciliationRunId) {
        if (settlementReportId != null) {
            return List.of(settlementReportRepository.findById(settlementReportId)
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Settlement report not found: " + settlementReportId)));
        }
        if (reconciliationRunId != null) {
            ReconciliationRun run = reconciliationRunRepository.findById(reconciliationRunId)
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Reconciliation run not found: " + reconciliationRunId));
            List<SettlementReport> reports = new ArrayList<>();
            for (String reportId : run.getSettlementReportIds()) {
                reports.add(settlementReportRepository.findById(reportId)
                        .orElseThrow(() -> new ResourceNotFoundException(
                                "Settlement report not found: " + reportId)));
            }
            return reports;
        }
        return settlementReportRepository.findAll();
    }

    private long countCapturedTransactionsInSettlements(List<SettlementEntry> settlements) {
        Set<String> transactionIds = new HashSet<>();
        for (SettlementEntry entry : settlements) {
            transactionIds.add(entry.getTransactionId());
        }
        return transactionIds.stream()
                .map(transactionRepository::findById)
                .filter(Optional::isPresent)
                .map(Optional::get)
                .filter(txn -> txn.getStatus() == TransactionStatus.CAPTURED)
                .count();
    }
}
