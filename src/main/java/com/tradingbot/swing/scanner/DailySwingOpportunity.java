package com.tradingbot.swing.scanner;

import java.time.LocalDate;

/** Phase 226/227 — actionable daily swing row with entry intelligence. */
public record DailySwingOpportunity(
        String symbol,
        String dailyRegime,
        String dailyLifecycle,
        DailyLongGrade dailyLongGrade,
        DailyShortGrade dailyShortGrade,
        int rsScore,
        int persistence,
        String maturity,
        double historicalWinRate,
        double historicalAvgReturn,
        double historicalHoldDays,
        double continuationProbability,
        int confidence,
        int longRankScore,
        int shortRankScore,
        int breakdownStrength,
        int reclaimFailure,
        int distributionScore,
        int persistenceDecay,
        String summary,
        String sector,
        LocalDate asOfDate,
        EntryState longEntryState,
        EntryGrade longEntryGrade,
        PutEntryState putEntryState,
        EntryGrade putEntryGrade,
        int trendQualityScore,
        int entryQualityScore,
        int riskQualityScore,
        int finalRankScore,
        double distanceFromEma20Pct,
        double distanceFromEma50Pct,
        String riskLevel,
        double expectedReturnPct,
        SwingTradePlan longTradePlan,
        SwingTradePlan putTradePlan
) {
    /** Collapsed-card headline move (long side). */
    public String longExpectedMove() {
        return longTradePlan != null ? longTradePlan.expectedMove() : "—";
    }

    public String shortExpectedMove() {
        return putTradePlan != null ? putTradePlan.expectedMove() : "—";
    }
    public String longEntryLabel() {
        return longEntryState != null ? longEntryState.displayLabel() : "—";
    }

    public String putEntryLabel() {
        return putEntryState != null ? putEntryState.displayLabel() : "—";
    }
}
