package com.nimbus.reconciliation.service;

import com.nimbus.reconciliation.domain.Discrepancy;
import com.nimbus.reconciliation.domain.ReconciliationRun;
import com.nimbus.reconciliation.domain.SettlementEntry;
import com.nimbus.reconciliation.domain.SettlementReport;
import com.nimbus.reconciliation.domain.Transaction;
import com.nimbus.reconciliation.domain.enums.DiscrepancyType;
import com.nimbus.reconciliation.domain.enums.TransactionStatus;
import com.nimbus.reconciliation.repository.DiscrepancyRepository;
import com.nimbus.reconciliation.repository.ReconciliationRunRepository;
import com.nimbus.reconciliation.repository.SettlementReportRepository;
import com.nimbus.reconciliation.repository.TransactionRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class ReconciliationService {

    private static final int SCALE = 2;

    private final TransactionRepository transactionRepository;
    private final SettlementReportRepository settlementReportRepository;
    private final DiscrepancyRepository discrepancyRepository;
    private final ReconciliationRunRepository reconciliationRunRepository;
    private final ExpectedSettlementCalculator calculator;
    private final ReconciliationSettingsService settingsService;

    public ReconciliationService(TransactionRepository transactionRepository,
                                 SettlementReportRepository settlementReportRepository,
                                 DiscrepancyRepository discrepancyRepository,
                                 ReconciliationRunRepository reconciliationRunRepository,
                                 ExpectedSettlementCalculator calculator,
                                 ReconciliationSettingsService settingsService) {
        this.transactionRepository = transactionRepository;
        this.settlementReportRepository = settlementReportRepository;
        this.discrepancyRepository = discrepancyRepository;
        this.reconciliationRunRepository = reconciliationRunRepository;
        this.calculator = calculator;
        this.settingsService = settingsService;
    }

    public IngestResult ingestReport(SettlementReport report) {
        for (SettlementEntry entry : report.getEntries()) {
            if (entry.getAcquirer() == null) {
                entry.setAcquirer(report.getAcquirer());
            }
        }
        SettlementReport saved = settlementReportRepository.save(report);
        ReconciliationRunResult runResult = reconcileForReport(saved);
        return new IngestResult(saved, runResult.discrepancies().size(), runResult.reconciliationRunId());
    }

    public record IngestResult(SettlementReport report, int discrepanciesFound, String reconciliationRunId) {
    }

    public record ReconciliationRunResult(List<Discrepancy> discrepancies, String reconciliationRunId) {
    }

    /**
     * Reconciles a single uploaded settlement report and appends discrepancies to history.
     */
    public ReconciliationRunResult reconcileForReport(SettlementReport report) {
        String reconciliationRunId = UUID.randomUUID().toString();
        List<Discrepancy> discrepancies = new ArrayList<>();

        for (SettlementEntry entry : report.getEntries()) {
            discrepancies.addAll(analyzeEntry(entry, report.getId(), reconciliationRunId));
        }

        Set<String> allSettledIds = collectAllSettledTransactionIds();
        discrepancies.addAll(findMissingTransactions(
                allSettledIds, report.getId(), reconciliationRunId));

        discrepancyRepository.saveAll(discrepancies);
        recordRun(reconciliationRunId, List.of(report.getId()));
        return new ReconciliationRunResult(discrepancies, reconciliationRunId);
    }

    /**
     * Full reconciliation across all ingested reports; appends a new historical snapshot.
     */
    public ReconciliationRunResult runReconciliation() {
        String reconciliationRunId = UUID.randomUUID().toString();
        List<Discrepancy> discrepancies = new ArrayList<>();
        Set<String> settledTransactionIds = new HashSet<>();
        List<String> reportIds = new ArrayList<>();

        for (SettlementReport report : settlementReportRepository.findAll()) {
            reportIds.add(report.getId());
            for (SettlementEntry entry : report.getEntries()) {
                settledTransactionIds.add(entry.getTransactionId());
                discrepancies.addAll(analyzeEntry(entry, report.getId(), reconciliationRunId));
            }
        }

        discrepancies.addAll(findMissingTransactions(
                settledTransactionIds, null, reconciliationRunId));

        discrepancyRepository.saveAll(discrepancies);
        recordRun(reconciliationRunId, reportIds);
        return new ReconciliationRunResult(discrepancies, reconciliationRunId);
    }

    private void recordRun(String reconciliationRunId, List<String> settlementReportIds) {
        reconciliationRunRepository.save(
                new ReconciliationRun(reconciliationRunId, settlementReportIds, Instant.now()));
    }

    private List<Discrepancy> analyzeEntry(SettlementEntry entry, String settlementReportId,
                                         String reconciliationRunId) {
        Transaction transaction = transactionRepository.findById(entry.getTransactionId()).orElse(null);
        if (transaction == null) {
            return List.of(buildOrphanDiscrepancy(entry, settlementReportId, reconciliationRunId));
        }
        return analyzeSettlement(transaction, entry, settlementReportId, reconciliationRunId);
    }

    private Set<String> collectAllSettledTransactionIds() {
        Set<String> ids = new HashSet<>();
        for (SettlementEntry entry : settlementReportRepository.findAllEntries()) {
            ids.add(entry.getTransactionId());
        }
        return ids;
    }

    private List<Discrepancy> findMissingTransactions(Set<String> settledTransactionIds,
                                                      String settlementReportId,
                                                      String reconciliationRunId) {
        List<Discrepancy> missing = new ArrayList<>();
        for (Transaction transaction : transactionRepository.findAll()) {
            if (transaction.getStatus() == TransactionStatus.CAPTURED
                    && !settledTransactionIds.contains(transaction.getId())) {
                missing.add(buildMissingTransactionDiscrepancy(
                        transaction, settlementReportId, reconciliationRunId));
            }
        }
        return missing;
    }

    private List<Discrepancy> analyzeSettlement(Transaction transaction, SettlementEntry entry,
                                                String settlementReportId, String reconciliationRunId) {
        List<Discrepancy> results = new ArrayList<>();

        BigDecimal expectedUsd = calculator.expectedSettlementUsd(transaction, entry);
        BigDecimal actualUsd = calculator.actualSettlementUsd(entry);
        BigDecimal difference = actualUsd.subtract(expectedUsd).setScale(SCALE, RoundingMode.HALF_UP);

        if (!exceedsThreshold(expectedUsd, difference)) {
            return results;
        }

        DiscrepancyType type = categorize(transaction, entry, expectedUsd, actualUsd, difference);
        results.add(new Discrepancy(
                UUID.randomUUID().toString(),
                transaction.getId(),
                type,
                expectedUsd,
                actualUsd,
                difference,
                transaction.getSourceCurrency(),
                transaction.getAcquirer(),
                entry.getSettlementDate(),
                buildDetails(type, transaction, entry, expectedUsd, actualUsd, difference),
                settlementReportId,
                reconciliationRunId
        ));

        return results;
    }

    private DiscrepancyType categorize(Transaction transaction, SettlementEntry entry,
                                       BigDecimal expectedUsd, BigDecimal actualUsd,
                                       BigDecimal difference) {
        var settings = settingsService.get();
        BigDecimal expectedFeeUsd = calculator.expectedFeeUsd(transaction, entry);
        BigDecimal reportedFeeUsd = entry.getFeesDeducted() != null
                ? calculator.actualSettlementUsd(copyWithAmount(entry, entry.getFeesDeducted()))
                : BigDecimal.ZERO;

        BigDecimal feeDelta = reportedFeeUsd.subtract(expectedFeeUsd).abs();
        BigDecimal amountDelta = difference.abs();

        if (feeDelta.compareTo(settings.getFeeMismatchMinDeltaUsd()) > 0) {
            if (amountDelta.compareTo(BigDecimal.ZERO) > 0) {
                BigDecimal feeShareOfGap = feeDelta.multiply(BigDecimal.valueOf(100))
                        .divide(amountDelta, SCALE, RoundingMode.HALF_UP);
                if (feeShareOfGap.compareTo(settings.getFeeMismatchAttributionPercent()) >= 0) {
                    return DiscrepancyType.FEE_MISMATCH;
                }
            }
            if (expectedFeeUsd.compareTo(BigDecimal.ZERO) > 0) {
                BigDecimal feeOverchargeRatio = reportedFeeUsd.subtract(expectedFeeUsd)
                        .divide(expectedFeeUsd, SCALE, RoundingMode.HALF_UP);
                if (feeOverchargeRatio.compareTo(new BigDecimal("0.20")) > 0) {
                    return DiscrepancyType.FEE_MISMATCH;
                }
            }
        }

        BigDecimal txnDateExpected = calculator.transactionDateExpectedUsd(transaction);
        BigDecimal driftPercent = percentOf(txnDateExpected, actualUsd.subtract(txnDateExpected).abs());
        BigDecimal gapPercentOfExpected = percentOf(expectedUsd, amountDelta);

        if (feeDelta.compareTo(amountDelta.multiply(new BigDecimal("0.35"))) < 0
                && gapPercentOfExpected.compareTo(settings.getCurrencyDriftThresholdPercent()) >= 0
                && gapPercentOfExpected.compareTo(new BigDecimal("15")) <= 0) {
            return DiscrepancyType.CURRENCY_DRIFT;
        }

        if (feeDelta.compareTo(amountDelta.multiply(new BigDecimal("0.35"))) < 0
                && driftPercent.compareTo(settings.getCurrencyDriftThresholdPercent()) >= 0
                && gapPercentOfExpected.compareTo(new BigDecimal("15")) <= 0) {
            return DiscrepancyType.CURRENCY_DRIFT;
        }

        BigDecimal amountErrorThreshold = expectedUsd
                .multiply(settings.getAmountErrorThresholdPercent())
                .divide(BigDecimal.valueOf(100), SCALE, RoundingMode.HALF_UP);
        if (amountDelta.compareTo(amountErrorThreshold) > 0) {
            return DiscrepancyType.AMOUNT_ERROR;
        }

        if (driftPercent.compareTo(settings.getDiscrepancyThresholdPercent()) >= 0) {
            return DiscrepancyType.CURRENCY_DRIFT;
        }

        return DiscrepancyType.AMOUNT_ERROR;
    }

    private Discrepancy buildMissingTransactionDiscrepancy(Transaction transaction,
                                                           String settlementReportId,
                                                           String reconciliationRunId) {
        BigDecimal expectedUsd = calculator.transactionDateExpectedUsd(transaction);
        return new Discrepancy(
                UUID.randomUUID().toString(),
                transaction.getId(),
                DiscrepancyType.MISSING_TRANSACTION,
                expectedUsd,
                BigDecimal.ZERO,
                expectedUsd.negate(),
                transaction.getSourceCurrency(),
                transaction.getAcquirer(),
                transaction.getCapturedAt(),
                "Captured transaction has no matching settlement entry",
                settlementReportId,
                reconciliationRunId
        );
    }

    private Discrepancy buildOrphanDiscrepancy(SettlementEntry entry, String settlementReportId,
                                               String reconciliationRunId) {
        BigDecimal actualUsd = calculator.actualSettlementUsd(entry);
        return new Discrepancy(
                UUID.randomUUID().toString(),
                entry.getTransactionId(),
                DiscrepancyType.AMOUNT_ERROR,
                BigDecimal.ZERO,
                actualUsd,
                actualUsd,
                entry.getSettlementCurrency(),
                entry.getAcquirer(),
                entry.getSettlementDate(),
                "Settlement entry references unknown transaction ID",
                settlementReportId,
                reconciliationRunId
        );
    }

    private boolean exceedsThreshold(BigDecimal expected, BigDecimal difference) {
        if (expected.compareTo(BigDecimal.ZERO) == 0) {
            return difference.abs().compareTo(BigDecimal.ZERO) > 0;
        }
        BigDecimal percent = percentOf(expected, difference.abs());
        return percent.compareTo(settingsService.get().getDiscrepancyThresholdPercent()) > 0;
    }

    private BigDecimal percentOf(BigDecimal base, BigDecimal value) {
        if (base.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO;
        }
        return value.multiply(BigDecimal.valueOf(100))
                .divide(base, SCALE, RoundingMode.HALF_UP)
                .abs();
    }

    private String buildDetails(DiscrepancyType type, Transaction transaction, SettlementEntry entry,
                                BigDecimal expectedUsd, BigDecimal actualUsd, BigDecimal difference) {
        return switch (type) {
            case CURRENCY_DRIFT -> String.format(
                    "FX drift between capture (%s) and settlement (%s): expected $%s, actual $%s, diff $%s",
                    transaction.getCapturedAt(), entry.getSettlementDate(),
                    expectedUsd, actualUsd, difference);
            case FEE_MISMATCH -> String.format(
                    "Unexpected fee deduction: reported fee %s %s, expected ~%s%% of gross",
                    entry.getFeesDeducted(), entry.getSettlementCurrency(),
                    settingsService.get().feePercentFor(transaction.getAcquirer()));
            case AMOUNT_ERROR -> String.format(
                    "Settled amount does not match captured amount after FX and fees: diff $%s",
                    difference);
            case MISSING_TRANSACTION -> "Captured transaction has no matching settlement entry";
        };
    }

    private SettlementEntry copyWithAmount(SettlementEntry entry, BigDecimal amount) {
        SettlementEntry copy = new SettlementEntry();
        copy.setSettledAmount(amount);
        copy.setSettlementCurrency(entry.getSettlementCurrency());
        copy.setSettlementDate(entry.getSettlementDate());
        return copy;
    }
}
