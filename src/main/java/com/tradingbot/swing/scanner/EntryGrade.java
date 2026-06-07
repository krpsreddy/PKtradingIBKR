package com.tradingbot.swing.scanner;

/** Phase 227.2 — today's setup quality (separate from historical trend grade). */
public enum EntryGrade {
    ENTRY_A_PLUS("A+"),
    ENTRY_A("A"),
    ENTRY_B("B"),
    ENTRY_C("C"),
    ENTRY_D("D");

    private final String label;

    EntryGrade(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    /** Lower = better for sorting within an action bucket. */
    public int sortRank() {
        return ordinal();
    }
}
