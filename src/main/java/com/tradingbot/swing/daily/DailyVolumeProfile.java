package com.tradingbot.swing.daily;

/** Phase 237.5 — canonical daily volume baseline from swing hydration. */
public record DailyVolumeProfile(
        String symbol,
        long avgVolume20d,
        long avgVolume50d,
        int dailyCandleCount,
        int candlesWithVolume,
        boolean hasDailyHistory
) {
    public static DailyVolumeProfile empty(String symbol) {
        return new DailyVolumeProfile(symbol, 0, 0, 0, 0, false);
    }
}
