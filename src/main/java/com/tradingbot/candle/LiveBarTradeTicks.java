package com.tradingbot.candle;

import com.ib.client.TickType;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Decides which IBKR market-data ticks may feed the live 5-minute bar builder.
 *
 * <ul>
 *   <li>Trade prices: LAST (4) and DELAYED_LAST (68) only. BID, ASK, their delayed
 *       forms and MARK_PRICE are quotes and never move OHLC.</li>
 *   <li>Trade volume: the change in IBKR's cumulative day volume, tick VOLUME (8)
 *       or DELAYED_VOLUME (74). The stream is a 250 ms sampled snapshot, so a
 *       sampled LAST_SIZE is only the size of the most recent trade and is not
 *       used for bar volume.</li>
 * </ul>
 */
public final class LiveBarTradeTicks {

    private LiveBarTradeTicks() {
    }

    public static boolean isTradePriceField(int field) {
        return field == TickType.LAST.index()
                || field == TickType.DELAYED_LAST.index();
    }

    public static boolean isCumulativeVolumeField(int field) {
        return field == TickType.VOLUME.index()
                || field == TickType.DELAYED_VOLUME.index();
    }

    /**
     * Per-symbol tracker of IBKR cumulative day volume. Returns only the volume
     * traded since the previous cumulative reading, so nothing is counted twice.
     */
    public static final class CumulativeDayVolume {

        private final Map<String, Long> lastCumulative = new ConcurrentHashMap<>();

        /**
         * @return new traded volume since the last reading for this symbol.
         *         0 for the first reading (baseline only), for an unchanged
         *         reading, and when the counter drops (new trading day reset).
         */
        public long onCumulativeVolume(String symbol, long cumulative) {
            if (symbol == null || cumulative < 0) {
                return 0L;
            }
            String key = symbol.toUpperCase();
            Long previous = lastCumulative.put(key, cumulative);
            if (previous == null || cumulative <= previous) {
                return 0L;
            }
            return cumulative - previous;
        }

        /** Forget the baseline, e.g. when a stream is unsubscribed. */
        public void reset(String symbol) {
            if (symbol != null) {
                lastCumulative.remove(symbol.toUpperCase());
            }
        }
    }
}