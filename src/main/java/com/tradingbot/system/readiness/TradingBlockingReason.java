package com.tradingbot.system.readiness;

/** Phase 241 — explicit reasons autonomous trading cannot proceed. */
public enum TradingBlockingReason {
    IBKR_DISCONNECTED,
    IBKR_NOT_READY,
    NO_VERIFIED_STREAMS,
    SCANNER_OFF,
    INTEGRITY_DEGRADED,
    INTEGRITY_STALE,
    RVOL_DATA_FAILURE,
    AUTO_EXECUTION_DISABLED,
    PAPER_EXECUTION_DISABLED,
    NO_QUALIFIED_OPPORTUNITIES,
    POSITION_LIMIT_REACHED,
    MARKET_CLOSED
}
