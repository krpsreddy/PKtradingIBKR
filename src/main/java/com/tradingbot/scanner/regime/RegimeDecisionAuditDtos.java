package com.tradingbot.scanner.regime;

import java.util.List;

/** Phase 237 — regime conflict forensics API payloads. */
public final class RegimeDecisionAuditDtos {

    private RegimeDecisionAuditDtos() {
    }

    public record BullishCandidates(
            int compressionBreakoutScore,
            int earlyExpansionScore,
            int continuationScore,
            int secondLegScore
    ) {
    }

    public record BearishCandidates(
            int earlyWeaknessScore,
            int failedTrendScore,
            int distributionScore,
            int rolloverScore
    ) {
    }

    public record PremarketInfluence(
            String pmState,
            int pmScore,
            int pmPenalty,
            double gapPct
    ) {
    }

    public record RankingInputs(
            int conviction,
            int dominance,
            int persistence,
            Double rvol,
            int integrity
    ) {
    }

    public record RejectedRegime(
            String regime,
            String engine,
            int score,
            String reason
    ) {
    }

    public record DecisionTrace(
            String selectedRegime,
            List<RejectedRegime> rejectedRegimes,
            List<String> penaltyReasons,
            String summaryReason
    ) {
    }

    public record RegimeDecisionDetail(
            long timestampMs,
            int scanGeneration,
            int scannerRank,
            String finalRegime,
            String bullishDisplayRegime,
            String bearishLifecycle,
            String winningEngine,
            int winningScore,
            BullishCandidates bullish,
            BearishCandidates bearish,
            PremarketInfluence premarket,
            RankingInputs ranking,
            DecisionTrace trace
    ) {
    }

    public record RegimeTimelineEntry(
            long timestampMs,
            String timeLabel,
            String finalRegime,
            String winningEngine,
            int winningScore,
            int topBullishScore,
            int topBearishScore,
            String bullishLeader,
            String bearishLeader
    ) {
    }

    public record DecisionAuditResponse(
            String symbol,
            RegimeDecisionDetail latest,
            List<RegimeTimelineEntry> timeline
    ) {
    }

    public record RegimeConflictRow(
            String symbol,
            long timestampMs,
            String finalRegime,
            String bullishLeader,
            int topBullishScore,
            String bearishLeader,
            int topBearishScore,
            int margin,
            String summaryReason
    ) {
    }

    /** Phase 237.1 — per-symbol penalty breakdown (latest scan). */
    public record PenaltyBreakdown(
            int pmPenalty,
            int rvolPenalty,
            int supportPenalty,
            int integrityPenalty,
            int otherPenalty
    ) {
    }

    public record PenaltyImpactRow(
            String symbol,
            int rawBullish,
            int effectiveBullish,
            int bearish,
            int totalPenalty,
            PenaltyBreakdown penaltyBreakdown,
            String bullishLeader,
            String winner,
            long timestampMs
    ) {
    }

    public record PenaltyStat(
            String penaltyName,
            String label,
            int count,
            double avgDeduction
    ) {
    }

    public record PenaltyImpactReport(
            List<PenaltyImpactRow> symbols,
            List<PenaltyStat> topPenaltiesToday,
            int falseNegativeCount
    ) {
    }

    public record FalseNegativeRow(
            String symbol,
            int rawBullish,
            int effectiveBullish,
            int bearish,
            int totalPenalty,
            PenaltyBreakdown penaltyBreakdown,
            String winner,
            String bullishLeader,
            long timestampMs
    ) {
    }

    /** Phase 237.2 — one applied penalty with observed vs threshold. */
    public record PenaltyLegitimacyDetail(
            String penaltyName,
            int penaltyValue,
            String triggerCondition,
            String observedValue,
            String threshold,
            boolean valid
    ) {
    }

    public record PenaltyLegitimacyRow(
            String symbol,
            int pmPenalty,
            String pmReason,
            int rvolPenalty,
            Double actualRvol,
            double requiredRvol,
            int supportPenalty,
            String supportReason,
            int integrityPenalty,
            String integrityReason,
            int otherPenalty,
            String otherReason,
            int totalPenalty,
            String penaltyPattern,
            List<PenaltyLegitimacyDetail> penalties,
            String rvolHealthState,
            boolean rvolPenaltySuppressed,
            long timestampMs
    ) {
    }

    public record PenaltyPatternFrequency(
            String pattern,
            int count,
            double percent
    ) {
    }

    public record RegimeWideSuppressionFlag(
            String pattern,
            int count,
            double percent,
            String message
    ) {
    }

    public record PenaltyLegitimacyReport(
            int universeSize,
            List<PenaltyLegitimacyRow> symbols,
            List<PenaltyPatternFrequency> penaltyPatternFrequency,
            List<RegimeWideSuppressionFlag> suspiciousFlags
    ) {
    }
}
