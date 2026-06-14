package com.nimbus.reconciliation.service;

import com.nimbus.reconciliation.domain.enums.CurrencyCode;
import com.nimbus.reconciliation.dto.request.SettlementEntryRequest;
import com.nimbus.reconciliation.dto.request.SettlementReportUploadRequest;
import com.nimbus.reconciliation.exception.InvalidCsvException;
import com.nimbus.reconciliation.time.UtcDateTime;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Component
public class SettlementReportCsvParser {

    private static final Set<String> TRANSACTION_ID_HEADERS = Set.of("transaction_id", "transactionid");
    private static final Set<String> SETTLED_AMOUNT_HEADERS = Set.of("settled_amount", "settlement_amount", "settledamount");
    private static final Set<String> SETTLEMENT_CURRENCY_HEADERS = Set.of("settlement_currency", "currency", "settlementcurrency");
    private static final Set<String> SETTLEMENT_DATE_HEADERS = Set.of("settlement_date", "settlementdate");
    private static final Set<String> FEES_HEADERS = Set.of("fees_deducted", "fees", "feesdeducted");
    private static final Set<String> ORIGINAL_DATE_HEADERS = Set.of(
            "original_transaction_date", "transaction_date", "originaltransactiondate");

    public SettlementReportUploadRequest parse(String acquirer, Instant reportDate, InputStream inputStream) {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
            String headerLine = reader.readLine();
            if (headerLine == null || headerLine.isBlank()) {
                throw new InvalidCsvException("CSV file is empty or missing a header row");
            }

            Map<String, Integer> columns = mapColumns(parseRow(headerLine));
            validateRequiredColumns(columns);

            List<SettlementEntryRequest> entries = new ArrayList<>();
            String line;
            int lineNumber = 1;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (line.isBlank()) {
                    continue;
                }
                entries.add(parseEntry(parseRow(line), columns, lineNumber));
            }

            if (entries.isEmpty()) {
                throw new InvalidCsvException("CSV file contains no settlement entries");
            }

            return new SettlementReportUploadRequest(acquirer, reportDate, entries);
        } catch (IOException ex) {
            throw new InvalidCsvException("Failed to read CSV file: " + ex.getMessage());
        }
    }

    private Map<String, Integer> mapColumns(String[] headers) {
        Map<String, Integer> columns = new HashMap<>();
        for (int i = 0; i < headers.length; i++) {
            columns.put(normalize(headers[i]), i);
        }
        return columns;
    }

    private void validateRequiredColumns(Map<String, Integer> columns) {
        if (!hasColumn(columns, TRANSACTION_ID_HEADERS)
                || !hasColumn(columns, SETTLED_AMOUNT_HEADERS)
                || !hasColumn(columns, SETTLEMENT_CURRENCY_HEADERS)
                || !hasColumn(columns, SETTLEMENT_DATE_HEADERS)
                || !hasColumn(columns, ORIGINAL_DATE_HEADERS)) {
            throw new InvalidCsvException(
                    "CSV header must include: transaction_id, settled_amount, settlement_currency, "
                            + "settlement_date, original_transaction_date (fees_deducted is optional)");
        }
    }

    private SettlementEntryRequest parseEntry(String[] values, Map<String, Integer> columns, int lineNumber) {
        try {
            String feesRaw = optionalValue(values, columns, FEES_HEADERS);
            BigDecimal fees = (feesRaw == null || feesRaw.isBlank()) ? BigDecimal.ZERO : new BigDecimal(feesRaw.trim());

            return new SettlementEntryRequest(
                    requiredValue(values, columns, TRANSACTION_ID_HEADERS, lineNumber, "transaction_id"),
                    new BigDecimal(requiredValue(values, columns, SETTLED_AMOUNT_HEADERS, lineNumber, "settled_amount").trim()),
                    CurrencyCode.fromValue(requiredValue(values, columns, SETTLEMENT_CURRENCY_HEADERS, lineNumber, "settlement_currency")),
                    parseUtcDate(requiredValue(values, columns, SETTLEMENT_DATE_HEADERS, lineNumber, "settlement_date"), lineNumber),
                    fees,
                    parseUtcDate(requiredValue(values, columns, ORIGINAL_DATE_HEADERS, lineNumber, "original_transaction_date"), lineNumber)
            );
        } catch (NumberFormatException | DateTimeParseException ex) {
            throw new InvalidCsvException("Invalid value on CSV line " + lineNumber + ": " + ex.getMessage());
        }
    }

    private Instant parseUtcDate(String raw, int lineNumber) {
        try {
            return UtcDateTime.parse(raw.trim());
        } catch (DateTimeParseException ex) {
            throw new InvalidCsvException("Invalid date on CSV line " + lineNumber + ": " + ex.getMessage());
        }
    }

    private String requiredValue(String[] values, Map<String, Integer> columns, Set<String> aliases,
                                 int lineNumber, String label) {
        String value = optionalValue(values, columns, aliases);
        if (value == null || value.isBlank()) {
            throw new InvalidCsvException("Missing " + label + " on CSV line " + lineNumber);
        }
        return value.trim();
    }

    private String optionalValue(String[] values, Map<String, Integer> columns, Set<String> aliases) {
        Integer index = findColumn(columns, aliases);
        if (index == null || index >= values.length) {
            return null;
        }
        return values[index].trim();
    }

    private boolean hasColumn(Map<String, Integer> columns, Set<String> aliases) {
        return findColumn(columns, aliases) != null;
    }

    private Integer findColumn(Map<String, Integer> columns, Set<String> aliases) {
        for (String alias : aliases) {
            if (columns.containsKey(alias)) {
                return columns.get(alias);
            }
        }
        return null;
    }

    private String normalize(String header) {
        return header.trim().toLowerCase().replace(" ", "_");
    }

    private String[] parseRow(String line) {
        return line.split(",", -1);
    }
}
