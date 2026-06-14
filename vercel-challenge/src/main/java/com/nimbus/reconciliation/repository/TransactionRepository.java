package com.nimbus.reconciliation.repository;

import com.nimbus.reconciliation.domain.Transaction;
import com.nimbus.reconciliation.domain.enums.TransactionStatus;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface TransactionRepository {

    Optional<Transaction> findById(String id);

    List<Transaction> findAll();

    List<Transaction> findByStatusAndCapturedAtBetween(TransactionStatus status, Instant from, Instant to);

    void save(Transaction transaction);

    void saveAll(Collection<Transaction> transactions);
}
