package com.tradingbot.swing.scanner;

/** Phase 227D — entry quality decomposition. */
public record EntryQualityResult(
        EntryState longEntryState,
        PutEntryState putEntryState,
        int trendQualityScore,
        int entryQualityScore,
        int riskQualityScore,
        int finalRankScore
) {
}
