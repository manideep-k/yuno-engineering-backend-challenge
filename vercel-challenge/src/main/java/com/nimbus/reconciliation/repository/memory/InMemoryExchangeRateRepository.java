package com.nimbus.reconciliation.repository.memory;

import com.nimbus.reconciliation.domain.ExchangeRate;
import com.nimbus.reconciliation.repository.ExchangeRateRepository;
import com.nimbus.reconciliation.time.UtcDateTime;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Repository
public class InMemoryExchangeRateRepository implements ExchangeRateRepository {

    private final Map<String, ExchangeRate> store = new ConcurrentHashMap<>();

    private static String key(String from, String to, Instant effectiveAt) {
        return from + "|" + to + "|" + UtcDateTime.utcLocalDate(effectiveAt);
    }

    @Override
    public Optional<ExchangeRate> findByFromCurrencyAndToCurrencyAndEffectiveAt(String from, String to, Instant effectiveAt) {
        return Optional.ofNullable(store.get(key(from, to, effectiveAt)));
    }

    @Override
    public List<ExchangeRate> findAll() {
        return new ArrayList<>(store.values());
    }

    @Override
    public void save(ExchangeRate rate) {
        store.put(key(rate.getFromCurrency(), rate.getToCurrency(), rate.getEffectiveAt()), rate);
    }

    @Override
    public void saveAll(Collection<ExchangeRate> rates) {
        rates.forEach(this::save);
    }
}
