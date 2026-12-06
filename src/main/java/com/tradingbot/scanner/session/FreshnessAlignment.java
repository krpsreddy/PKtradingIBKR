package com.tradingbot.scanner.session;

import com.tradingbot.intelligence.live.PriceFreshness;
import com.tradingbot.intelligence.live.ScanInputHydrator;
import com.tradingbot.services.MarketTime;
import com.tradingbot.symbol.SymbolContext;

import java.time.LocalDateTime;
import java.time.ZonedDateTime;

/**
 * Names the two freshness answers separately.
 * {@code displayFreshness} is the session classification.
 * {@code executionFreshness} is {@link PriceFreshness} and stays the execution-gate input.
 * A closed session displayed as {@code LAST_SESSION_CLOSE} does not change the gate input.
 */
public final class FreshnessAlignment {

    private FreshnessAlignment() {
    }

    public static String executionFreshness(String priceSource, LocalDateTime priceAsOf, LocalDateTime now) {
        return PriceFreshness.from(priceSource, priceAsOf, now);
    }

    public static LocalDateTime parseAsOf(String iso) {
        if (iso == null || iso.isBlank()) {
            return null;
        }
        return ZonedDateTime.parse(iso, MarketTime.ISO).toLocalDateTime();
    }

    /**
     * A quote is supplied only for a hydrator live tick. Candle age never becomes a quote.
     */
    public static QuoteObservation quoteFrom(SymbolContext ctx) {
        if (ctx == null || !ScanInputHydrator.SOURCE_LIVE_TICK.equals(ctx.getPriceSource())) {
            return null;
        }
        if (ctx.getLastPrice() == null || ctx.getLastPrice() <= 0 || ctx.getPriceAsOf() == null) {
            return null;
        }
        return new QuoteObservation(
                ctx.getLastPrice(),
                MarketTime.toInstant(ctx.getPriceAsOf()),
                true,
                false);
    }
}
