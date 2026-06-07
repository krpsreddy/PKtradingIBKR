package com.tradingbot.swing.scanner;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class SwingScannerDtos {

    private SwingScannerDtos() {
    }

    public record SwingOpportunityDto(
            String symbol,
            SwingGrade grade,
            int trendScore,
            String dailyRegime,
            double relativeStrengthPct,
            double discoveryConfidence,
            double sectorStrength,
            int bearishTrendScore,
            String expectedHold,
            String sector,
            LocalDate asOfDate
    ) {
    }

    public record SwingScannerSnapshotDto(
            LocalDateTime refreshedAt,
            boolean scanningEnabled,
            int symbolCount,
            List<SwingOpportunityDto> bullishOpportunities,
            List<SwingOpportunityDto> topBearish,
            List<SwingOpportunityDto> topPutCandidates,
            List<SwingOpportunityDto> failedTrends
    ) {
    }
}
