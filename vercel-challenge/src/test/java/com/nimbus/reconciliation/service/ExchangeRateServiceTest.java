package com.nimbus.reconciliation.service;

import com.nimbus.reconciliation.fx.MockExchangeRateProvider;
import com.nimbus.reconciliation.repository.memory.InMemoryExchangeRateRepository;
import com.nimbus.reconciliation.time.UtcDateTime;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class ExchangeRateServiceTest {

    @Test
    void fetchesFromProviderAndCachesWhenNotInRepository() {
        InMemoryExchangeRateRepository repository = new InMemoryExchangeRateRepository();
        ExchangeRateService service = new ExchangeRateService(repository, new MockExchangeRateProvider());

        BigDecimal rate = service.getRate("THB", "USD", UtcDateTime.startOfUtcDay(LocalDate.of(2024, 1, 10)));
        assertNotNull(rate);

        assertEquals(1, repository.findAll().size());
        assertEquals(rate, repository.findByFromCurrencyAndToCurrencyAndEffectiveAt(
                "THB", "USD", UtcDateTime.startOfUtcDay(LocalDate.of(2024, 1, 10)))
                .orElseThrow()
                .getRate());
    }
}
