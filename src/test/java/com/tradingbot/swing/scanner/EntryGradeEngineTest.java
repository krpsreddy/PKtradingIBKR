package com.tradingbot.swing.scanner;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class EntryGradeEngineTest {

    private final EntryGradeEngine engine = new EntryGradeEngine();

    @Test
    void nvdaStyleBuyNowHighQualityNearEma() {
        assertEquals(
                EntryGrade.ENTRY_A_PLUS,
                engine.gradeLong(EntryState.BUY_NOW, 100, 1.4, "LOW"));
    }

    @Test
    void pullbackHighQualityIsEntryA() {
        assertEquals(
                EntryGrade.ENTRY_A,
                engine.gradeLong(EntryState.BUY_PULLBACK, 82, 8.0, "MEDIUM"));
    }

    @Test
    void moderateQualityIsEntryB() {
        assertEquals(EntryGrade.ENTRY_B, engine.gradeLong(EntryState.WAIT, 72, 15, "HIGH"));
    }

    @Test
    void lowQualityIsEntryD() {
        assertEquals(EntryGrade.ENTRY_D, engine.gradeLong(EntryState.TAKE_PROFITS, 40, 25, "HIGH"));
    }
}
