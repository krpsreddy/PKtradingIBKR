package com.tradingbot.scanner.session;

import java.time.Duration;
import java.time.Instant;
import java.time.ZonedDateTime;

/** Quote freshness. Candle age is not an input. */
public final class QuoteFreshnessClassifier {

    public static final Duration LIVE_MAX_AGE = Duration.ofSeconds(8);
    public static final String LIVE = "LIVE";
    public static final String DELAYED = "DELAYED";
    public static final String MISSING = "MISSING";

    private QuoteFreshnessClassifier() {
    }

    public static String classify(QuoteObservation quote, ZonedDateTime now) {
        if (quote == null || quote.price() == null || quote.price() <= 0 || quote.timestamp() == null) {
            return MISSING;
        }
        if (quote.delayed() || !quote.liveProvenance() || !UsEquityCalendar.isSessionOpen(now)) {
            return DELAYED;
        }
        Instant nowInstant = now.toInstant();
        Duration age = Duration.between(quote.timestamp(), nowInstant);
        if (age.isNegative() || age.compareTo(LIVE_MAX_AGE) > 0) {
            return DELAYED;
        }
        return LIVE;
    }
}
