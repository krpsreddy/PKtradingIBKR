package com.tradingbot.swing.intelligence;

import com.tradingbot.swing.daily.trend.DailySwingRegime;

/** Phase 226 — all inputs to swing grading. */
public record SwingGradeInputs(
        String symbol,
        DailySwingRegime regime,
        String regimeFamily,
        double historicalWinRate,
        double avgReturnPct,
        double avgHoldDays,
        int rsScore,
        int persistence,
        double ema50SlopePct,
        double ema200SlopePct,
        double volumeExpansion,
        String trendMaturity,
        BearishConflictLevel bearishConflict,
        int trendScore,
        boolean bullishSide
) {
}
