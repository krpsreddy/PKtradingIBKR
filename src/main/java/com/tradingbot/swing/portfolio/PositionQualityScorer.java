package com.tradingbot.swing.portfolio;

import com.tradingbot.swing.scanner.DailySwingOpportunity;
import com.tradingbot.swing.scanner.EntryGrade;
import com.tradingbot.swing.scanner.SwingTradePlan;
import com.tradingbot.swing.validation.SwingValidationDtos;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class PositionQualityScorer {

    public int score(
            DailySwingOpportunity opp,
            boolean longSide,
            Map<String, Double> entryGradeWinRates
    ) {
        int trend = opp.trendQualityScore();
        int entry = opp.entryQualityScore();
        int risk = opp.riskQualityScore();
        int validation = validationConfidence(opp, longSide, entryGradeWinRates);
        int expectedMove = expectedMoveScore(opp, longSide);
        return clamp((int) Math.round(
                trend * 0.25
                        + entry * 0.25
                        + validation * 0.20
                        + expectedMove * 0.15
                        + risk * 0.15
        ));
    }

    public PositionScoreBreakdown breakdown(
            DailySwingOpportunity opp,
            boolean longSide,
            Map<String, Double> entryGradeWinRates
    ) {
        return new PositionScoreBreakdown(
                opp.trendQualityScore(),
                opp.entryQualityScore(),
                validationConfidence(opp, longSide, entryGradeWinRates),
                expectedMoveScore(opp, longSide),
                opp.riskQualityScore(),
                score(opp, longSide, entryGradeWinRates)
        );
    }

    static int validationConfidence(
            DailySwingOpportunity opp,
            boolean longSide,
            Map<String, Double> entryGradeWinRates
    ) {
        EntryGrade grade = longSide ? opp.longEntryGrade() : opp.putEntryGrade();
        int base = switch (grade != null ? grade : EntryGrade.ENTRY_D) {
            case ENTRY_A_PLUS -> 88;
            case ENTRY_A -> 78;
            case ENTRY_B -> 65;
            case ENTRY_C -> 50;
            case ENTRY_D -> 35;
        };
        if (entryGradeWinRates != null && grade != null) {
            Double wr = entryGradeWinRates.get(grade.label());
            if (wr != null && wr > 0) {
                base = clamp((int) Math.round(base * 0.5 + wr * 0.5));
            }
        }
        double histWr = opp.historicalWinRate();
        if (histWr > 0) {
            base = clamp((int) Math.round(base * 0.7 + histWr * 0.3));
        }
        return clamp(base);
    }

    static int expectedMoveScore(DailySwingOpportunity opp, boolean longSide) {
        SwingTradePlan plan = longSide ? opp.longTradePlan() : opp.putTradePlan();
        if (plan != null && plan.expectedMove() != null && !plan.expectedMove().equals("—")) {
            double high = parseMoveHigh(plan.expectedMove());
            if (high > 0) {
                return clamp((int) Math.min(100, high * 10));
            }
        }
        double ret = Math.abs(opp.expectedReturnPct() > 0 ? opp.expectedReturnPct() : opp.historicalAvgReturn());
        return clamp((int) Math.min(100, ret * 8));
    }

    private static double parseMoveHigh(String move) {
        String[] parts = move.replace("%", "").replace("+", "").split("to");
        if (parts.length < 2) {
            return 0;
        }
        try {
            return Double.parseDouble(parts[1].trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    static Map<String, Double> winRatesByEntryGrade(List<SwingValidationDtos.SwingBucketStatsDto> grades) {
        if (grades == null) {
            return Map.of();
        }
        return grades.stream()
                .collect(Collectors.toMap(SwingValidationDtos.SwingBucketStatsDto::bucket,
                        SwingValidationDtos.SwingBucketStatsDto::winRate, (a, b) -> a));
    }

    private static int clamp(int v) {
        return Math.max(0, Math.min(100, v));
    }

    public record PositionScoreBreakdown(
            int trendQuality,
            int entryQuality,
            int validationConfidence,
            int expectedMoveScore,
            int riskQuality,
            int positionScore
    ) {
    }
}
