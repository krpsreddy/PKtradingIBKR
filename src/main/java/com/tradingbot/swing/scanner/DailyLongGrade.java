package com.tradingbot.swing.scanner;

/** Phase 226 — operational daily long swing grade. */
public enum DailyLongGrade {
    A_PLUS("A+"),
    A("A"),
    B("B"),
    C("C"),
    AVOID("AVOID");

    private final String label;

    DailyLongGrade(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public int rank() {
        return switch (this) {
            case A_PLUS -> 0;
            case A -> 1;
            case B -> 2;
            case C -> 3;
            case AVOID -> 4;
        };
    }
}
