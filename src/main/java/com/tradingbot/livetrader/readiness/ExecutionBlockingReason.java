package com.tradingbot.livetrader.readiness;

/** Phase 232 — why auto paper execution cannot proceed. */
public enum ExecutionBlockingReason {
    DATA_INTEGRITY_DEGRADED,
    SCANNER_OFF,
    NO_QUALIFIED_OPPORTUNITY,
    POSITION_LIMIT_REACHED,
    RISK_LIMIT_REACHED,
    AUTO_EXECUTION_DISABLED,
    IBKR_DISCONNECTED,
    MARKET_CLOSED,
    PAPER_MODE_DISABLED,
    EXECUTION_GUARD_BLOCKED
}
