package com.nimbus.reconciliation.time;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeParseException;

/**
 * All date/time values in this application are stored and processed in UTC.
 */
public final class UtcDateTime {

    private UtcDateTime() {
    }

    public static Instant parse(String value) {
        if (value == null || value.isBlank()) {
            throw new DateTimeParseException("Date/time value is blank", value, 0);
        }
        String trimmed = value.trim();

        try {
            return Instant.parse(trimmed);
        } catch (DateTimeParseException ignored) {
            // continue
        }

        try {
            return OffsetDateTime.parse(trimmed).toInstant();
        } catch (DateTimeParseException ignored) {
            // continue
        }

        try {
            return ZonedDateTime.parse(trimmed).toInstant();
        } catch (DateTimeParseException ignored) {
            // continue
        }

        try {
            return LocalDateTime.parse(trimmed).toInstant(ZoneOffset.UTC);
        } catch (DateTimeParseException ignored) {
            // continue
        }

        try {
            return startOfUtcDay(LocalDate.parse(trimmed));
        } catch (DateTimeParseException ex) {
            throw new DateTimeParseException("Unrecognized date/time format (expected UTC ISO-8601): " + trimmed, trimmed, 0);
        }
    }

    /** Start of the UTC calendar day for range filters (inclusive). */
    public static Instant parseRangeStart(String value) {
        return parse(value);
    }

    /**
     * End of the UTC calendar day when a date-only value is supplied; otherwise the exact instant.
     */
    public static Instant parseRangeEnd(String value) {
        String trimmed = value.trim();
        if (trimmed.length() == 10) {
            return endOfUtcDay(LocalDate.parse(trimmed));
        }
        return parse(trimmed);
    }

    public static Instant startOfUtcDay(LocalDate date) {
        return date.atStartOfDay(ZoneOffset.UTC).toInstant();
    }

    public static Instant endOfUtcDay(LocalDate date) {
        return date.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant().minusNanos(1);
    }

    public static LocalDate utcLocalDate(Instant instant) {
        return instant.atZone(ZoneOffset.UTC).toLocalDate();
    }

    public static boolean isWithinInclusive(Instant value, Instant from, Instant to) {
        if (value == null) {
            return false;
        }
        boolean afterFrom = from == null || !value.isBefore(from);
        boolean beforeTo = to == null || !value.isAfter(to);
        return afterFrom && beforeTo;
    }
}
