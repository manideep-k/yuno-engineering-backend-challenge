package com.nimbus.reconciliation.time;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;

class UtcDateTimeTest {

    @Test
    void parsesDateOnlyAsStartOfUtcDay() {
        Instant instant = UtcDateTime.parse("2024-01-10");
        assertEquals(Instant.parse("2024-01-10T00:00:00Z"), instant);
    }

    @Test
    void parsesInstantString() {
        Instant instant = UtcDateTime.parse("2024-01-10T15:30:00Z");
        assertEquals(Instant.parse("2024-01-10T15:30:00Z"), instant);
    }

    @Test
    void parseRangeEndUsesEndOfUtcDayForDateOnly() {
        Instant end = UtcDateTime.parseRangeEnd("2024-01-14");
        assertEquals(UtcDateTime.endOfUtcDay(LocalDate.of(2024, 1, 14)), end);
    }
}
