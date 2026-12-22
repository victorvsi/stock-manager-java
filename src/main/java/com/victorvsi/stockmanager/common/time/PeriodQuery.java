package com.victorvsi.stockmanager.common.time;

import com.victorvsi.stockmanager.common.exception.InvalidParameterException;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;

public record PeriodQuery(
        @Schema(description = "Inclusive start, with offset", example = "2026-12-01T00:00:00-03:00")
        Instant from,

        @Schema(description = "Exclusive end, with offset", example = "2027-01-01T00:00:00-03:00")
        Instant to) {

    // Bounds supported by the PostgreSQL timestamptz type; Instant accepts wider values.
    private static final Instant MIN = Instant.EPOCH;
    private static final Instant MAX = Instant.parse("9999-12-31T00:00:00Z");

    /** A missing bound leaves that side of the period open. */
    public Period toPeriod() {
        if (from != null && to != null && !to.isAfter(from)) {
            throw new InvalidParameterException("to", "must be after 'from'");
        }
        return new Period(clamp(from, MIN), clamp(to, MAX));
    }

    private static Instant clamp(Instant value, Instant fallback) {
        if (value == null) {
            return fallback;
        }
        if (value.isBefore(MIN)) {
            return MIN;
        }
        return value.isAfter(MAX) ? MAX : value;
    }

    public record Period(Instant start, Instant end) {}
}
