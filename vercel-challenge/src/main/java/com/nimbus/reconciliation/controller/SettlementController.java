package com.nimbus.reconciliation.controller;

import com.nimbus.reconciliation.domain.SettlementReport;
import com.nimbus.reconciliation.dto.DtoMapper;
import com.nimbus.reconciliation.dto.request.SettlementReportUploadRequest;
import com.nimbus.reconciliation.dto.response.SettlementReportResponse;
import com.nimbus.reconciliation.exception.InvalidCsvException;
import com.nimbus.reconciliation.service.ReconciliationService;
import com.nimbus.reconciliation.service.SettlementReportCsvParser;
import com.nimbus.reconciliation.time.UtcDateTime;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@RestController
@RequestMapping("/api/v1/settlements")
public class SettlementController {

    private final ReconciliationService reconciliationService;
    private final SettlementReportCsvParser csvParser;

    public SettlementController(ReconciliationService reconciliationService,
                                SettlementReportCsvParser csvParser) {
        this.reconciliationService = reconciliationService;
        this.csvParser = csvParser;
    }

    @PostMapping("/reports")
    @ResponseStatus(HttpStatus.CREATED)
    public SettlementReportResponse uploadReport(@Valid @RequestBody SettlementReportUploadRequest request) {
        return ingest(DtoMapper.toDomain(request));
    }

    @PostMapping(value = "/reports/csv", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public SettlementReportResponse uploadCsvReport(
            @RequestParam String acquirer,
            @RequestParam String reportDate,
            @RequestPart("file") MultipartFile file) throws IOException {

        if (file.isEmpty()) {
            throw new InvalidCsvException("CSV file is empty");
        }

        SettlementReportUploadRequest request = csvParser.parse(
                acquirer,
                UtcDateTime.parse(reportDate),
                file.getInputStream());
        return ingest(DtoMapper.toDomain(request));
    }

    private SettlementReportResponse ingest(SettlementReport report) {
        ReconciliationService.IngestResult result = reconciliationService.ingestReport(report);
        SettlementReport saved = result.report();
        return new SettlementReportResponse(
                saved.getId(),
                saved.getAcquirer(),
                saved.getReportDate(),
                saved.getEntries().size(),
                result.discrepanciesFound(),
                result.reconciliationRunId()
        );
    }
}
