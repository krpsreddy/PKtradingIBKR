package com.tradingbot.swing.portfolio;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
public class PortfolioRiskEngine {

    public PortfolioRiskResult assess(List<SwingPortfolioPosition> positions, double cashPct) {
        if (positions.isEmpty()) {
            return new PortfolioRiskResult(15, "LOW", Map.of("cash", cashPct));
        }

        double maxSector = positions.stream()
                .mapToDouble(SwingPortfolioPosition::allocationPct)
                .max()
                .orElse(0);
        double sectorConc = positions.stream()
                .collect(java.util.stream.Collectors.groupingBy(
                        SwingPortfolioPosition::sector,
                        java.util.stream.Collectors.summingDouble(SwingPortfolioPosition::allocationPct)))
                .values().stream()
                .mapToDouble(Double::doubleValue)
                .max()
                .orElse(0);

        double avgRiskQ = positions.stream()
                .mapToInt(SwingPortfolioPosition::riskQuality)
                .average()
                .orElse(50);
        double avgEma20 = positions.stream()
                .mapToDouble(SwingPortfolioPosition::distanceEma20Pct)
                .average()
                .orElse(0);

        int countFactor = Math.min(30, positions.size() * 4);
        int sectorFactor = (int) Math.min(35, sectorConc * 2.5);
        int volFactor = (int) Math.min(25, avgEma20 * 1.2);
        int riskQFactor = (int) Math.min(25, (100 - avgRiskQ) * 0.35);
        int cashFactor = cashPct < 25 ? 8 : 0;

        int score = Math.min(100, sectorFactor + volFactor + riskQFactor + countFactor + cashFactor);
        String level = levelFor(score);

        return new PortfolioRiskResult(
                score,
                level,
                Map.of(
                        "sectorConcentration", round1(sectorConc),
                        "positionCount", (double) positions.size(),
                        "avgRiskQuality", round1(avgRiskQ),
                        "avgDistanceEma20", round1(avgEma20),
                        "maxSingleAllocation", round1(maxSector)
                )
        );
    }

    static String levelFor(int score) {
        if (score <= 30) {
            return "LOW";
        }
        if (score <= 60) {
            return "MEDIUM";
        }
        if (score <= 80) {
            return "HIGH";
        }
        return "EXTREME";
    }

    private static double round1(double v) {
        return Math.round(v * 10.0) / 10.0;
    }

    public record PortfolioRiskResult(int riskScore, String riskLevel, Map<String, Double> contributors) {
    }
}
