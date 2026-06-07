package com.tradingbot.swing.scanner;

import com.tradingbot.swing.daily.trend.DailySwingRegime;
import com.tradingbot.swing.intelligence.BearishConflictLevel;

/** Live metrics fed into entry intelligence (Phase 227). */
public record EntryAnalysisInput(
        DailySwingRegime regime,
        int trendScore,
        int persistence,
        int rsScore,
        String maturity,
        double continuationProbability,
        double distanceFromEma20Pct,
        double distanceFromEma50Pct,
        double volumeExpansion,
        int persistenceDecay,
        int distributionScore,
        int breakdownStrength,
        int reclaimFailure,
        BearishConflictLevel bearishConflict,
        boolean belowEma50,
        double historicalWinRate,
        double historicalAvgReturn
) {
}
