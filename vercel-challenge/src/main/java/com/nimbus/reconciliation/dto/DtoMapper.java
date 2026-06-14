package com.nimbus.reconciliation.dto;

import com.nimbus.reconciliation.domain.Discrepancy;
import com.nimbus.reconciliation.domain.ReportingCurrency;
import com.nimbus.reconciliation.domain.SettlementEntry;
import com.nimbus.reconciliation.domain.SettlementReport;
import com.nimbus.reconciliation.domain.Transaction;
import com.nimbus.reconciliation.dto.request.SettlementEntryRequest;
import com.nimbus.reconciliation.dto.request.SettlementReportUploadRequest;
import com.nimbus.reconciliation.dto.response.DiscrepancyResponse;
import com.nimbus.reconciliation.dto.response.TransactionResponse;

import java.util.List;

public final class DtoMapper {

    private DtoMapper() {
    }

    public static SettlementReport toDomain(SettlementReportUploadRequest request) {
        List<SettlementEntry> entries = request.entries().stream()
                .map(DtoMapper::toEntry)
                .toList();
        return SettlementReport.create(request.acquirer(), request.reportDate(), entries);
    }

    public static SettlementEntry toEntry(SettlementEntryRequest request) {
        return new SettlementEntry(
                request.transactionId(),
                request.settledAmount(),
                request.settlementCurrency(),
                request.settlementDate(),
                request.feesDeducted(),
                request.originalTransactionDate(),
                null
        );
    }

    public static DiscrepancyResponse toResponse(Discrepancy discrepancy) {
        return new DiscrepancyResponse(
                discrepancy.getId(),
                discrepancy.getTransactionId(),
                discrepancy.getType(),
                discrepancy.getExpectedAmountUsd(),
                discrepancy.getActualAmountUsd(),
                discrepancy.getDifferenceUsd(),
                ReportingCurrency.CODE,
                discrepancy.getSourceCurrency(),
                discrepancy.getAcquirer(),
                discrepancy.getSettlementDate(),
                discrepancy.getDetails(),
                discrepancy.getSettlementReportId(),
                discrepancy.getReconciliationRunId()
        );
    }

    public static TransactionResponse toResponse(Transaction transaction) {
        return new TransactionResponse(
                transaction.getId(),
                transaction.getCapturedAt(),
                transaction.getAmount(),
                transaction.getSourceCurrency(),
                transaction.getAcquirer(),
                transaction.getStatus()
        );
    }
}
