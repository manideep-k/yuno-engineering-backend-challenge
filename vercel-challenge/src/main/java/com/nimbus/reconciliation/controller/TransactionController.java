package com.nimbus.reconciliation.controller;

import com.nimbus.reconciliation.domain.Transaction;
import com.nimbus.reconciliation.dto.DtoMapper;
import com.nimbus.reconciliation.dto.response.TransactionResponse;
import com.nimbus.reconciliation.repository.TransactionRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/transactions")
public class TransactionController {

    private final TransactionRepository transactionRepository;

    public TransactionController(TransactionRepository transactionRepository) {
        this.transactionRepository = transactionRepository;
    }

    @GetMapping
    public List<TransactionResponse> listTransactions() {
        return transactionRepository.findAll().stream()
                .map(DtoMapper::toResponse)
                .toList();
    }
}
