package com.tradingbot.paper;

/** Phase 234 — user-facing order lifecycle (distinct from internal {@link PaperExecutionStatus}). */
public enum OrderLifecycleStatus {
    NEW,
    SUBMITTED,
    PENDING,
    PARTIAL_FILL,
    FILLED,
    CANCELLED,
    REJECTED
}
