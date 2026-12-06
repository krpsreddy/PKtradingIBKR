package com.tradingbot.quotes;

/**
 * Chooses a display price without labeling a stored candle as a live IBKR mark.
 * A missing tick does not receive the current clock as its timestamp.
 */
public final class QuotePriceSelection {

    public static final String IBKR_LAST = "IBKR_LAST";
    public static final String CANDLE_CLOSE = "CANDLE_CLOSE";
    static final long STALE_MS = 8_000L;

    private QuotePriceSelection() {
    }

    public record Selection(
            double price,
            String priceSource,
            Long tickEpochMs,
            boolean stale
    ) {
    }

    public static Selection select(
            Double ibkrLast,
            Long tickEpochMs,
            Double candleClose,
            boolean streaming,
            long nowMs
    ) {
        if (ibkrLast != null && ibkrLast > 0) {
            boolean stale = !streaming
                    || tickEpochMs == null
                    || tickEpochMs <= 0
                    || (nowMs - tickEpochMs) > STALE_MS;
            return new Selection(ibkrLast, IBKR_LAST, tickEpochMs, stale);
        }
        if (candleClose != null && candleClose > 0) {
            return new Selection(candleClose, CANDLE_CLOSE, null, true);
        }
        return null;
    }
}
