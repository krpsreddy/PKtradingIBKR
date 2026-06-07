package com.tradingbot.swing.scanner;

import org.springframework.stereotype.Component;

@Component
public class EntryGradeEngine {

    public EntryGrade gradeLong(
            EntryState state,
            int entryQuality,
            double distanceFromEma20Pct,
            String riskLevel
    ) {
        if (entryQuality >= 90
                && state == EntryState.BUY_NOW
                && distanceFromEma20Pct <= 4.0
                && isLowOrMediumRisk(riskLevel)) {
            return EntryGrade.ENTRY_A_PLUS;
        }
        if (entryQuality >= 80
                && (state == EntryState.BUY_NOW || state == EntryState.BUY_PULLBACK)) {
            return EntryGrade.ENTRY_A;
        }
        if (entryQuality >= 70) {
            return EntryGrade.ENTRY_B;
        }
        if (entryQuality >= 55) {
            return EntryGrade.ENTRY_C;
        }
        return EntryGrade.ENTRY_D;
    }

    public EntryGrade gradePut(PutEntryState state, int entryQuality) {
        if (entryQuality >= 90 && state == PutEntryState.PUT_NOW) {
            return EntryGrade.ENTRY_A_PLUS;
        }
        if (entryQuality >= 80
                && (state == PutEntryState.PUT_NOW || state == PutEntryState.WAIT_FOR_BOUNCE)) {
            return EntryGrade.ENTRY_A;
        }
        if (entryQuality >= 70) {
            return EntryGrade.ENTRY_B;
        }
        if (entryQuality >= 55) {
            return EntryGrade.ENTRY_C;
        }
        return EntryGrade.ENTRY_D;
    }

    private static boolean isLowOrMediumRisk(String riskLevel) {
        return "LOW".equals(riskLevel) || "MEDIUM".equals(riskLevel);
    }
}
