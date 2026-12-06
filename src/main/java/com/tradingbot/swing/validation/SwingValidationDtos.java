package com.tradingbot.swing.validation;

import java.util.List;

public final class SwingValidationDtos {

    private SwingValidationDtos() {
    }

    public record SwingValidationSummaryDto(
            int lookbackDays,
            double overallWinRate,
            double averageReturn,
            double targetHitRate,
            double stopHitRate,
            long openTrades,
            long completedTrades,
            long signalsEvaluated,
            /** SUCCESS, PARTIAL_SUCCESS, and FAILURE. This is the win-rate denominator. */
            long accuracyDenominator,
            /** OPEN and missing status. Not counted as wins or losses. */
            long unresolvedSignals,
            /** EXPIRED and INVALIDATED. Not counted as wins or losses. */
            long excludedSignals,
            /** False when the denominator is empty. {@code overallWinRate} is then 0 for compatibility. */
            boolean accuracyDefined
    ) {
    }

    public record SwingBucketStatsDto(
            String bucket,
            long predictions,
            long successes,
            double winRate,
            double averageReturn
    ) {
    }

    public record SwingValidationDashboardDto(
            SwingValidationSummaryDto summary30d,
            SwingValidationSummaryDto scannerBanner90d,
            List<SwingBucketStatsDto> byAction,
            List<SwingBucketStatsDto> byEntryGrade,
            List<SwingBucketStatsDto> byRegime,
            SwingBucketStatsDto bestRegime,
            SwingBucketStatsDto worstRegime
    ) {
    }

    public record SwingRegimeFeedbackDto(
            String regime,
            double historicalWinRate,
            double realizedWinRate,
            double confidenceMultiplier
    ) {
    }
}
