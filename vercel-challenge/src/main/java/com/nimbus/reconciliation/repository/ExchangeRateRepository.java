package com.nimbus.reconciliation.repository;

import com.nimbus.reconciliation.domain.ExchangeRate;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ExchangeRateRepository {

    Optional<ExchangeRate> findByFromCurrencyAndToCurrencyAndEffectiveAt(String from, String to, Instant effectiveAt);

    List<ExchangeRate> findAll();

    void save(ExchangeRate rate);

    void saveAll(Collection<ExchangeRate> rates);
}
