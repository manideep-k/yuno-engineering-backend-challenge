package com.nimbus.reconciliation.service;

import com.nimbus.reconciliation.domain.enums.CurrencyCode;
import com.nimbus.reconciliation.exception.InvalidCsvException;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SettlementReportCsvParserTest {

    private final SettlementReportCsvParser parser = new SettlementReportCsvParser();

    @Test
    void parsesValidCsv() {
        String csv = """
                transaction_id,settled_amount,settlement_currency,settlement_date,fees_deducted,original_transaction_date
                txn_0001,340.20,USD,2024-01-12,9.80,2024-01-10
                txn_0002,150.00,USD,2024-01-13T00:00:00Z,4.20,2024-01-11
                """;

        var report = parser.parse("ACQUIRER_X", Instant.parse("2024-01-14T00:00:00Z"),
                new ByteArrayInputStream(csv.getBytes(StandardCharsets.UTF_8)));

        assertEquals("ACQUIRER_X", report.acquirer());
        assertEquals(2, report.entries().size());
        assertEquals("txn_0001", report.entries().get(0).transactionId());
        assertEquals(CurrencyCode.USD, report.entries().get(0).settlementCurrency());
    }

    @Test
    void rejectsMissingHeaderColumns() {
        String csv = "transaction_id,settled_amount\ntxn_0001,10.00\n";
        assertThrows(InvalidCsvException.class, () -> parser.parse(
                "ACQUIRER_X",
                Instant.parse("2024-01-14T00:00:00Z"),
                new ByteArrayInputStream(csv.getBytes(StandardCharsets.UTF_8))));
    }
}
