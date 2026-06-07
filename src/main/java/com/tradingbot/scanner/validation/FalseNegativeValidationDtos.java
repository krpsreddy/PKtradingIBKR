package com.tradingbot.scanner.validation;

import com.tradingbot.scanner.regime.RegimeDecisionAuditDtos;

import java.util.List;

/** Phase 238 — false negative outcome API payloads. */
public final class FalseNegativeValidationDtos {

    private FalseNegativeValidationDtos() {
    }

    public record PenaltySnapshot(
            int totalPenalty,
            int pmPenalty,
            int rvolPenalty,
            int supportPenalty,
            int integrityPenalty,
            int otherPenalty,
            String penaltyPattern
    ) {
    }

    public record ForwardMetrics(
            Double forwardReturn30m,
            Double forwardReturn60m,
            Double forwardReturn120m,
            Double highWaterMark,
            Double maxMovePct
    ) {
    }

    public record FalseNegativeOutcomeRow(
            String id,
            String symbol,
            long timestampMs,
            String timeLabel,
            String bullishLeader,
            int bullishScore,
            int effectiveBullish,
            String selectedRegime,
            int selectedScore,
            PenaltySnapshot penalties,
            Double capturePrice,
            ForwardMetrics forward,
            String classification,
            boolean finalized
    ) {
    }

    public record FalseNegativeOutcomesReport(
            int totalCaptures,
            int pendingCount,
            int correctRejectionCount,
            int falseNegativeCount,
            int severeFalseNegativeCount,
            List<FalseNegativeOutcomeRow> outcomes,
            List<PenaltyCostStat> topPenaltyPatterns
    ) {
    }

    public record PenaltyCostStat(
            String penaltyPattern,
            int falseNegativeCount,
            double avgMaxMovePct
    ) {
    }
}
