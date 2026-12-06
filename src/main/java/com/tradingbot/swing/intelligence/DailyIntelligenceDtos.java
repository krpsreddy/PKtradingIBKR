package com.tradingbot.swing.intelligence;

import java.util.List;

/** Phase 225 — daily explainability + swing intelligence DTOs. */
public final class DailyIntelligenceDtos {

    private DailyIntelligenceDtos() {
    }

    public record DailyEngineeringGateDto(
            String label,
            String actual,
            String operator,
            String threshold,
            boolean passed,
            String engineeringKey
    ) {
    }

    public record DailyExplainableRegimeCardDto(
            String cluster,
            String regime,
            int sampleCount,
            double winRate,
            double avgHoldDays,
            double avgReturnPct,
            List<DailyEngineeringGateDto> gates,
            String trendMaturity,
            int discoveryConfidence,
            double continuationProbability,
            String structuralSummary,
            List<String> confidenceContributors,
            List<String> failureConditions,
            List<String> lifecyclePath,
            String historicalOutcome,
            String parabolicWarning
    ) {
    }

    public record DailyExplainableReportDto(
            int lookbackDays,
            int sampleCount,
            String direction,
            long generatedAtMs,
            List<DailyExplainableRegimeCardDto> regimes
    ) {
    }

    public record DailyRegimeIntelligenceCardDto(
            String regime,
            String structuralSummary,
            List<DailyEngineeringGateDto> exactTriggers,
            List<String> confidenceContributors,
            List<String> lifecyclePath,
            List<String> failureConditions,
            double continuationProbability,
            double historicalWinRate,
            double avgHoldDays,
            double avgReturnPct,
            int sampleCount
    ) {
    }

    /** Phase 226D — full symbol swing intelligence for mobile scanner. */
    public record DailySymbolIntelligenceDto(
            String symbol,
            String regime,
            String grade,
            String gradeLabel,
            int score,
            double winRate,
            double avgHoldDays,
            double avgReturn,
            int persistence,
            int relativeStrength,
            double ema50Slope,
            double ema200Slope,
            double volumeExpansion,
            String bearishConflict,
            String regimeSummary,
            List<DailyEngineeringGateDto> whyThisGrade,
            List<String> gradeReasons,
            List<String> avoidFlags,
            String parabolicNote
    ) {
        public static DailySymbolIntelligenceDto invalid(String symbol) {
            return invalid(symbol, "Insufficient daily history");
        }

        /** Reason carries INSUFFICIENT_HISTORY / MARKET_DATA_UNAVAILABLE text from DailyTrendMetrics. */
        public static DailySymbolIntelligenceDto invalid(String symbol, String reason) {
            String r = reason == null || reason.isBlank() ? "Insufficient daily history" : reason;
            return new DailySymbolIntelligenceDto(
                    symbol, "—", "AVOID", "AVOID", 0, 0, 0, 0, 0, 0,
                    0, 0, 0, "HIGH", r,
                    List.of(), List.of(r), List.of(), null
            );
        }
    }

    public record DailyIntelligenceReportDto(
            int lookbackDays,
            int sampleCount,
            String direction,
            long generatedAtMs,
            List<DailyRegimeIntelligenceCardDto> regimes
    ) {
    }

    public record SwingGradeDto(
            String symbol,
            String grade,
            int score,
            String regime,
            double winRateProxy,
            List<DailyEngineeringGateDto> gates,
            List<String> reasons
    ) {
    }

    public record SwingSymbolExplainDto(
            String symbol,
            String regime,
            String regimeSummary,
            int trendScore,
            int persistence,
            int rsScore,
            List<DailyEngineeringGateDto> gates,
            String swingGrade,
            int swingScore,
            List<String> avoidFlags
    ) {
    }

    public record SwingTopCandidateDto(
            String symbol,
            String regime,
            String grade,
            String gradeLabel,
            int score,
            double rsVsSpyPct,
            int trendScore,
            double winRate,
            double avgReturn
    ) {
    }

    public record SwingTopListDto(
            String direction,
            int count,
            List<SwingTopCandidateDto> candidates
    ) {
    }
}
