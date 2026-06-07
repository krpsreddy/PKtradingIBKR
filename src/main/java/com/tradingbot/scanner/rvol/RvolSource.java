package com.tradingbot.scanner.rvol;

/** Phase 237.5 — RVOL resolution source (priority order). */
public enum RvolSource {
    DAILY_CANDLE_20D,
    DAILY_CANDLE_50D,
    TRADING_SYMBOL_AVG,
    LIVE_ESTIMATED,
    CONTEXT_RELATIVE,
    COMPUTED_SESSION,
    NONE;

    public String label() {
        return name();
    }
}
