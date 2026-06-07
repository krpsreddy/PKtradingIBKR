package com.tradingbot.swing.portfolio;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public final class SwingPortfolioDtos {

    private SwingPortfolioDtos() {
    }

    public record SwingPortfolioResponseDto(
            LocalDateTime generatedAt,
            double capital,
            double cashPct,
            double investedPct,
            int portfolioConfidence,
            int riskScore,
            String riskLevel,
            List<SwingPortfolioPosition> positions,
            List<SwingPortfolioPosition> watchlist,
            Map<String, Double> sectorExposurePct,
            PortfolioValidationInsightsDto validation,
            Map<String, Double> riskContributors
    ) {
    }

    public record PortfolioRiskDto(
            int riskScore,
            String riskLevel,
            Map<String, Double> contributors,
            double cashPct,
            int positionCount
    ) {
    }

    public record SectorExposureDto(
            Map<String, Double> exposurePct,
            Map<String, Integer> positionCountBySector,
            int maxPerSector
    ) {
    }

    public record PortfolioValidationInsightsDto(
            int universeSize,
            int selectedSize,
            double avgUniverseScore,
            double avgPortfolioScore,
            double scoreLift,
            String note
    ) {
    }
}
