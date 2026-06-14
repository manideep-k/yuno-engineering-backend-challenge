package com.nimbus.reconciliation.controller;

import com.nimbus.reconciliation.domain.enums.CurrencyCode;
import com.nimbus.reconciliation.domain.enums.DiscrepancyType;
import com.nimbus.reconciliation.dto.DtoMapper;
import com.nimbus.reconciliation.dto.response.DiscrepancyResponse;
import com.nimbus.reconciliation.dto.response.ReconciliationRunResponse;
import com.nimbus.reconciliation.dto.response.ReconciliationSummaryResponse;
import com.nimbus.reconciliation.repository.DiscrepancyFilter;
import com.nimbus.reconciliation.repository.DiscrepancyRepository;
import com.nimbus.reconciliation.service.ReconciliationService;
import com.nimbus.reconciliation.service.ReconciliationSummaryService;
import com.nimbus.reconciliation.time.UtcDateTime;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/v1/reconciliation")
public class ReconciliationController {

    private final ReconciliationService reconciliationService;
    private final ReconciliationSummaryService summaryService;
    private final DiscrepancyRepository discrepancyRepository;

    public ReconciliationController(ReconciliationService reconciliationService,
                                    ReconciliationSummaryService summaryService,
                                    DiscrepancyRepository discrepancyRepository) {
        this.reconciliationService = reconciliationService;
        this.summaryService = summaryService;
        this.discrepancyRepository = discrepancyRepository;
    }

    @PostMapping("/run")
    public ReconciliationRunResponse runReconciliation() {
        return ReconciliationRunResponse.from(reconciliationService.runReconciliation());
    }

    @GetMapping("/summary")
    public ReconciliationSummaryResponse getSummary(
            @RequestParam String from,
            @RequestParam String to,
            @RequestParam(required = false) String settlementReportId,
            @RequestParam(required = false) String reconciliationRunId) {
        return summaryService.buildSummary(
                UtcDateTime.parseRangeStart(from),
                UtcDateTime.parseRangeEnd(to),
                settlementReportId,
                reconciliationRunId);
    }

    @GetMapping("/discrepancies")
    public List<DiscrepancyResponse> queryDiscrepancies(
            @RequestParam(required = false) String from,
            @RequestParam(required = false) String to,
            @RequestParam(required = false) String currency,
            @RequestParam(required = false) DiscrepancyType type,
            @RequestParam(required = false) String acquirer,
            @RequestParam(required = false) BigDecimal minAmountUsd,
            @RequestParam(required = false) String settlementReportId,
            @RequestParam(required = false) String reconciliationRunId) {

        DiscrepancyFilter filter = new DiscrepancyFilter();
        if (from != null) {
            filter.setFrom(UtcDateTime.parseRangeStart(from));
        }
        if (to != null) {
            filter.setTo(UtcDateTime.parseRangeEnd(to));
        }
        if (currency != null) {
            filter.setSourceCurrency(CurrencyCode.fromValue(currency));
        }
        filter.setType(type);
        filter.setAcquirer(acquirer);
        filter.setMinAmountUsd(minAmountUsd);
        filter.setSettlementReportId(settlementReportId);
        filter.setReconciliationRunId(reconciliationRunId);

        return discrepancyRepository.findByFilter(filter).stream()
                .map(DtoMapper::toResponse)
                .toList();
    }
}
