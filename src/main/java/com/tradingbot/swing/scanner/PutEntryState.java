package com.tradingbot.swing.scanner;

/** Phase 227 — bearish / PUT entry timing. */
public enum PutEntryState {
    PUT_NOW,
    WAIT_FOR_BOUNCE,
    LATE_SHORT,
    AVOID,
    NONE;

    public String displayLabel() {
        return switch (this) {
            case PUT_NOW -> "PUT NOW";
            case WAIT_FOR_BOUNCE -> "WAIT FOR BOUNCE";
            case LATE_SHORT -> "LATE SHORT";
            case AVOID -> "AVOID";
            case NONE -> "—";
        };
    }

    public boolean actionable() {
        return this == PUT_NOW || this == WAIT_FOR_BOUNCE;
    }
}
