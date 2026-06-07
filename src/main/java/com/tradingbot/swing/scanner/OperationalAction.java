package com.tradingbot.swing.scanner;

/** Phase 227.1 — operational long entry bucket (rank order = sort priority). */
public enum OperationalAction {
    BUY_NOW,
    BUY_PULLBACK,
    WAIT,
    TAKE_PROFITS,
    AVOID;

    /** Lower = higher priority in scanner lists. */
    public int sortPriority() {
        return ordinal();
    }

    public String displayLabel() {
        return switch (this) {
            case BUY_NOW -> "BUY NOW";
            case BUY_PULLBACK -> "BUY PULLBACK";
            case WAIT -> "WAIT";
            case TAKE_PROFITS -> "TAKE PROFITS";
            case AVOID -> "AVOID";
        };
    }

    public static OperationalAction from(EntryState state) {
        if (state == null) {
            return AVOID;
        }
        return switch (state) {
            case BUY_NOW -> BUY_NOW;
            case BUY_PULLBACK -> BUY_PULLBACK;
            case WAIT -> WAIT;
            case TAKE_PROFITS -> TAKE_PROFITS;
            case AVOID -> AVOID;
        };
    }
}
