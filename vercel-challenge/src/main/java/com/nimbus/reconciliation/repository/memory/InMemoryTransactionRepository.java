package com.nimbus.reconciliation.repository.memory;

import com.nimbus.reconciliation.domain.Transaction;
import com.nimbus.reconciliation.domain.enums.TransactionStatus;
import com.nimbus.reconciliation.repository.TransactionRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Repository
public class InMemoryTransactionRepository implements TransactionRepository {

    private final Map<String, Transaction> store = new ConcurrentHashMap<>();

    @Override
    public Optional<Transaction> findById(String id) {
        return Optional.ofNullable(store.get(id));
    }

    @Override
    public List<Transaction> findAll() {
        return new ArrayList<>(store.values());
    }

    @Override
    public List<Transaction> findByStatusAndCapturedAtBetween(TransactionStatus status, Instant from, Instant to) {
        return store.values().stream()
                .filter(t -> t.getStatus() == status)
                .filter(t -> !t.getCapturedAt().isBefore(from) && !t.getCapturedAt().isAfter(to))
                .toList();
    }

    @Override
    public void save(Transaction transaction) {
        store.put(transaction.getId(), transaction);
    }

    @Override
    public void saveAll(Collection<Transaction> transactions) {
        transactions.forEach(this::save);
    }
}
