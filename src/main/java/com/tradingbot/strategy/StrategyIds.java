package com.tradingbot.strategy;

/** Stable ids for the algorithms the strategy selector knows about. */
public final class StrategyIds {
    /** The existing intraday signal engine and live-trader auto-paper hook (behaviour unchanged). */
    public static final String INTRADAY = "INTRADAY_SIGNAL_ENGINE";
    /** Daily RSI(2) mean reversion in an uptrend with the SPY SMA50-rising bear filter. */
    public static final String PKJ_025 = "PKJ-025";

    private StrategyIds() {
    }
}