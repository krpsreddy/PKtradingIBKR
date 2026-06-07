package com.tradingbot.swing.scanner;

/** Phase 226 — operational daily short / PUT grade. */
public enum DailyShortGrade {
    PUT_A_PLUS("PUT A+"),
    PUT_A("PUT A"),
    PUT_B("PUT B"),
    WATCH("WATCH"),
    NONE("NONE");

    private final String label;

    DailyShortGrade(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public int rank() {
        return switch (this) {
            case PUT_A_PLUS -> 0;
            case PUT_A -> 1;
            case PUT_B -> 2;
            case WATCH -> 3;
            case NONE -> 4;
        };
    }

    public boolean actionable() {
        return this != NONE && this != WATCH;
    }
}
