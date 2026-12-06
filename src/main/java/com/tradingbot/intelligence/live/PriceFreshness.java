package com.tradingbot.intelligence.live;

import java.time.Duration;
import java.time.LocalDateTime;

/** Freshness from the price source. Evaluation age alone is never LIVE. */
public final class PriceFreshness {

    public static final long FRESH_MINUTES = 10;

    private PriceFreshness() {
    }

    public static String from(String source, LocalDateTime asOf, LocalDateTime now) {
        if (source == null || source.isBlank() || ScanInputHydrator.SOURCE_NONE.equals(source)) {
            return "NONE";
        }
        if (asOf == null || now == null) {
            return "TIME_MISSING";
        }
        if (Duration.between(asOf, now).toMinutes() > FRESH_MINUTES) {
            return "STALE";
        }
        if (ScanInputHydrator.SOURCE_LIVE_TICK.equals(source)) {
            return "LIVE";
        }
        if (ScanInputHydrator.SOURCE_LAST_COMPLETED_BAR.equals(source)) {
            return "LAST_COMPLETED_BAR";
        }
        if ("HISTORICAL".equals(source)) {
            return "HISTORICAL";
        }
        return source;
    }
}
