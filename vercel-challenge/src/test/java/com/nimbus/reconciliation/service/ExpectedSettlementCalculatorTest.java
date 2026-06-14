package com.nimbus.reconciliation.service;

import com.nimbus.reconciliation.config.ReconciliationSettingsDefaults;
import com.nimbus.reconciliation.domain.ExchangeRate;
import com.nimbus.reconciliation.domain.SettlementEntry;
import com.nimbus.reconciliation.domain.Transaction;
import com.nimbus.reconciliation.domain.enums.CurrencyCode;
import com.nimbus.reconciliation.domain.enums.TransactionStatus;
import com.nimbus.reconciliation.fx.MockExchangeRateProvider;
import com.nimbus.reconciliation.repository.memory.InMemoryExchangeRateRepository;
import com.nimbus.reconciliation.repository.memory.InMemoryReconciliationSettingsRepository;
import com.nimbus.reconciliation.time.UtcDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExpectedSettlementCalculatorTest {

    private ExpectedSettlementCalculator calculator;

    @BeforeEach
    void setUp() {
        InMemoryExchangeRateRepository rateRepository = new InMemoryExchangeRateRepository();
        rateRepository.save(new ExchangeRate("THB", "USD",
                UtcDateTime.startOfUtcDay(LocalDate.of(2024, 1, 10)), new BigDecimal("0.028")));
        rateRepository.save(new ExchangeRate("THB", "USD",
                UtcDateTime.startOfUtcDay(LocalDate.of(2024, 1, 12)), new BigDecimal("0.027")));

        InMemoryReconciliationSettingsRepository settingsRepository = new InMemoryReconciliationSettingsRepository();
        settingsRepository.save(ReconciliationSettingsDefaults.create());

        ExchangeRateService fxService = new ExchangeRateService(rateRepository, new MockExchangeRateProvider());
        ReconciliationSettingsService settingsService = new ReconciliationSettingsService(settingsRepository);
        calculator = new ExpectedSettlementCalculator(fxService, settingsService);
    }

    @Test
    void calculatesExpectedSettlementAfterFee() {
        Transaction txn = new Transaction(
                "txn_0001",
                UtcDateTime.startOfUtcDay(LocalDate.of(2024, 1, 10)),
                new BigDecimal("12500"),
                CurrencyCode.THB,
                "ACQUIRER_X",
                TransactionStatus.CAPTURED);

        SettlementEntry entry = new SettlementEntry(
                "txn_0001",
                BigDecimal.ZERO,
                CurrencyCode.USD,
                UtcDateTime.startOfUtcDay(LocalDate.of(2024, 1, 12)),
                BigDecimal.ZERO,
                UtcDateTime.startOfUtcDay(LocalDate.of(2024, 1, 10)),
                "ACQUIRER_X");

        BigDecimal expected = calculator.expectedSettlementUsd(txn, entry);
        assertEquals(new BigDecimal("340.20"), expected);
    }

    @Test
    void actualSettlementUsdForUsdAmount() {
        SettlementEntry entry = new SettlementEntry(
                "txn_0001",
                new BigDecimal("348.22"),
                CurrencyCode.USD,
                UtcDateTime.startOfUtcDay(LocalDate.of(2024, 1, 12)),
                new BigDecimal("9.80"),
                UtcDateTime.startOfUtcDay(LocalDate.of(2024, 1, 10)),
                "ACQUIRER_X");

        assertEquals(new BigDecimal("348.22"), calculator.actualSettlementUsd(entry));
    }

    @Test
    void transactionDateExpectedDiffersFromSettlementDate() {
        Transaction txn = new Transaction(
                "txn_0001",
                UtcDateTime.startOfUtcDay(LocalDate.of(2024, 1, 10)),
                new BigDecimal("12500"),
                CurrencyCode.THB,
                "ACQUIRER_X",
                TransactionStatus.CAPTURED);

        SettlementEntry entry = new SettlementEntry(
                "txn_0001",
                BigDecimal.ZERO,
                CurrencyCode.USD,
                UtcDateTime.startOfUtcDay(LocalDate.of(2024, 1, 12)),
                BigDecimal.ZERO,
                UtcDateTime.startOfUtcDay(LocalDate.of(2024, 1, 10)),
                "ACQUIRER_X");

        BigDecimal txnDate = calculator.transactionDateExpectedUsd(txn);
        BigDecimal settlementDate = calculator.expectedSettlementUsd(txn, entry);
        assertTrue(txnDate.compareTo(settlementDate) != 0);
    }
}
