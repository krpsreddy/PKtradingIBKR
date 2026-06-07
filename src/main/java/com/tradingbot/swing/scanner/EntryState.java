package com.tradingbot.swing.scanner;

/** Phase 227 — long swing entry timing. */
public enum EntryState {
    BUY_NOW,
    BUY_PULLBACK,
    WAIT,
    TAKE_PROFITS,
    AVOID;

    public String displayLabel() {
        return switch (this) {
            case BUY_NOW -> "BUY NOW";
            case BUY_PULLBACK -> "WAIT PULLBACK";
            case WAIT -> "WAIT";
            case TAKE_PROFITS -> "TAKE PROFITS";
            case AVOID -> "AVOID";
        };
    }
}
