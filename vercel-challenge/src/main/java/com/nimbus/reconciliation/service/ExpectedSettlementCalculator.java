package com.nimbus.reconciliation.service;

import com.nimbus.reconciliation.domain.SettlementEntry;
import com.nimbus.reconciliation.domain.Transaction;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Component
public class ExpectedSettlementCalculator {

    private static final int SCALE = 2;

    private final ExchangeRateService exchangeRateService;
    private final ReconciliationSettingsService settingsService;

    public ExpectedSettlementCalculator(ExchangeRateService exchangeRateService,
                                        ReconciliationSettingsService settingsService) {
        this.exchangeRateService = exchangeRateService;
        this.settingsService = settingsService;
    }

    public BigDecimal expectedSettlementUsd(Transaction transaction, SettlementEntry entry) {
        BigDecimal grossUsd = exchangeRateService.convertToUsd(
                transaction.getAmount(),
                transaction.getSourceCurrency(),
                entry.getSettlementDate());

        BigDecimal feePercent = settingsService.get().feePercentFor(transaction.getAcquirer());
        BigDecimal feeAmount = grossUsd.multiply(feePercent)
                .divide(BigDecimal.valueOf(100), SCALE, RoundingMode.HALF_UP);

        return grossUsd.subtract(feeAmount).setScale(SCALE, RoundingMode.HALF_UP);
    }

    public BigDecimal expectedFeeUsd(Transaction transaction, SettlementEntry entry) {
        BigDecimal grossUsd = exchangeRateService.convertToUsd(
                transaction.getAmount(),
                transaction.getSourceCurrency(),
                entry.getSettlementDate());

        BigDecimal feePercent = settingsService.get().feePercentFor(transaction.getAcquirer());
        return grossUsd.multiply(feePercent)
                .divide(BigDecimal.valueOf(100), SCALE, RoundingMode.HALF_UP);
    }

    public BigDecimal actualSettlementUsd(SettlementEntry entry) {
        return exchangeRateService.convertToUsd(
                entry.getSettledAmount(),
                entry.getSettlementCurrency(),
                entry.getSettlementDate()
        );
    }

    public BigDecimal transactionDateExpectedUsd(Transaction transaction) {
        BigDecimal grossUsd = exchangeRateService.convertToUsd(
                transaction.getAmount(),
                transaction.getSourceCurrency(),
                transaction.getCapturedAt());

        BigDecimal feePercent = settingsService.get().feePercentFor(transaction.getAcquirer());
        BigDecimal feeAmount = grossUsd.multiply(feePercent)
                .divide(BigDecimal.valueOf(100), SCALE, RoundingMode.HALF_UP);

        return grossUsd.subtract(feeAmount).setScale(SCALE, RoundingMode.HALF_UP);
    }
}
