package com.tradingbot.swing.portfolio;

/** One recommended portfolio line (Phase 229 — paper/auto execution source). */
public record SwingPortfolioPosition(
        String symbol,
        String side,
        String sector,
        String trendGrade,
        String entryGrade,
        String operationalAction,
        int positionScore,
        int trendQuality,
        int entryQuality,
        int validationConfidence,
        int expectedMoveScore,
        int riskQuality,
        double allocationPct,
        double allocationCapital,
        String expectedMove,
        String expectedHold,
        double distanceEma20Pct,
        boolean watchlistOnly
) {
}
