package com.nimbus.reconciliation.config;

import com.nimbus.reconciliation.domain.Transaction;
import com.nimbus.reconciliation.domain.enums.CurrencyCode;
import com.nimbus.reconciliation.domain.enums.TransactionStatus;
import com.nimbus.reconciliation.repository.TransactionRepository;
import com.nimbus.reconciliation.service.ExchangeRateService;
import com.nimbus.reconciliation.time.UtcDateTime;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

@Component
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private static final CurrencyCode[] CURRENCIES = {
            CurrencyCode.THB, CurrencyCode.BRL, CurrencyCode.CLP,
            CurrencyCode.PHP, CurrencyCode.MXN, CurrencyCode.VND
    };
    private static final String[] ACQUIRERS = {"ACQUIRER_X", "ACQUIRER_Y", "ACQUIRER_Z", "ACQUIRER_W"};
    private static final Map<CurrencyCode, BigDecimal> BASE_RATES_TO_USD = Map.of(
            CurrencyCode.THB, new BigDecimal("0.02850"),
            CurrencyCode.BRL, new BigDecimal("0.20500"),
            CurrencyCode.CLP, new BigDecimal("0.00112"),
            CurrencyCode.PHP, new BigDecimal("0.01800"),
            CurrencyCode.MXN, new BigDecimal("0.05850"),
            CurrencyCode.VND, new BigDecimal("0.000041")
    );

    private final TransactionRepository transactionRepository;
    private final ExchangeRateService exchangeRateService;

    public DataSeeder(TransactionRepository transactionRepository,
                      ExchangeRateService exchangeRateService) {
        this.transactionRepository = transactionRepository;
        this.exchangeRateService = exchangeRateService;
    }

    @Override
    public void run(String... args) {
        if (!transactionRepository.findAll().isEmpty()) {
            return;
        }
        warmExchangeRateCache();
        seedTransactions();
        log.info("Seeded {} transactions; FX rates loaded via mock provider into UTC cache",
                transactionRepository.findAll().size());
        log.info("Upload settlement reports from src/main/resources/data/settlement-reports/");
    }

    private void warmExchangeRateCache() {
        exchangeRateService.warmCache(
                UtcDateTime.startOfUtcDay(LocalDate.of(2024, 1, 1)),
                UtcDateTime.endOfUtcDay(LocalDate.of(2024, 1, 20)),
                java.util.Arrays.stream(CURRENCIES).map(CurrencyCode::name).toArray(String[]::new));
    }

    private void seedTransactions() {
        LocalDate start = LocalDate.of(2024, 1, 1);
        Random random = new Random(42);
        List<Transaction> transactions = new ArrayList<>();

        for (int i = 1; i <= 320; i++) {
            String id = String.format("txn_%04d", i);
            LocalDate capturedDay = start.plusDays(random.nextInt(14));
            Instant capturedAt = UtcDateTime.startOfUtcDay(capturedDay);
            CurrencyCode sourceCurrency = CURRENCIES[i % CURRENCIES.length];
            String acquirer = ACQUIRERS[i % ACQUIRERS.length];

            BigDecimal usdEquivalent = BigDecimal.valueOf(10 + random.nextInt(1990));
            BigDecimal localAmount = usdEquivalent.divide(
                    BASE_RATES_TO_USD.get(sourceCurrency), 2, RoundingMode.HALF_UP);

            TransactionStatus status = (i % 47 == 0) ? TransactionStatus.REFUNDED : TransactionStatus.CAPTURED;
            transactions.add(new Transaction(id, capturedAt, localAmount, sourceCurrency, acquirer, status));
        }
        transactionRepository.saveAll(transactions);
    }

    public static Instant settlementDateFor(Transaction txn) {
        return txn.getCapturedAt().plusSeconds(2L * 24 * 60 * 60);
    }
}
