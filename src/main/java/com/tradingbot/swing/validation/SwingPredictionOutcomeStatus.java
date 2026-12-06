package com.tradingbot.swing.validation;

/** Phase 228 — closed-loop outcome classification. */
public enum SwingPredictionOutcomeStatus {
    OPEN,
    SUCCESS,
    PARTIAL_SUCCESS,
    FAILURE,
    /** Closed without a scored result. Excluded from the accuracy denominator. */
    EXPIRED,
    /** Record cannot be scored. Excluded from the accuracy denominator. */
    INVALIDATED
}
