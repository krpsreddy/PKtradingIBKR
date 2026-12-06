package com.tradingbot.scanner.session;

import java.time.Instant;

/**
 * Quote facts supplied by the caller. This type does not read candle age.
 * {@code liveProvenance} is true only for a genuine live tick, not a cached print.
 */
public record QuoteObservation(
        Double price,
        Instant timestamp,
        boolean liveProvenance,
        boolean delayed
) {
}
