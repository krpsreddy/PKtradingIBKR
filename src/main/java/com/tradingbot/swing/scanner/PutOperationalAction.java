package com.tradingbot.swing.scanner;

/** Phase 227.1 — operational short / PUT entry bucket. */
public enum PutOperationalAction {
    PUT_NOW,
    WAIT_FOR_BOUNCE,
    LATE_SHORT,
    AVOID;

    public int sortPriority() {
        return ordinal();
    }

    public String displayLabel() {
        return switch (this) {
            case PUT_NOW -> "PUT NOW";
            case WAIT_FOR_BOUNCE -> "WAIT FOR BOUNCE";
            case LATE_SHORT -> "LATE SHORT";
            case AVOID -> "AVOID";
        };
    }

    public static PutOperationalAction from(PutEntryState state) {
        if (state == null || state == PutEntryState.NONE) {
            return AVOID;
        }
        return switch (state) {
            case PUT_NOW -> PUT_NOW;
            case WAIT_FOR_BOUNCE -> WAIT_FOR_BOUNCE;
            case LATE_SHORT -> LATE_SHORT;
            case AVOID -> AVOID;
            case NONE -> AVOID;
        };
    }
}
