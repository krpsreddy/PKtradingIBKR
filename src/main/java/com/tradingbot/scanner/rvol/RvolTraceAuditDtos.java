package com.tradingbot.scanner.rvol;

import java.util.List;

/** Phase 237.4 — RVOL source trace API payloads. */
public final class RvolTraceAuditDtos {

    private RvolTraceAuditDtos() {
    }

    public record DailyCandleRow(
            String date,
            double open,
            double high,
            double low,
            double close,
            Long volume,
            String source
    ) {
    }

    public record VolumeBaselineTrace(
            String sourceName,
            String repositoryTable,
            long rowCount,
            long avgVolume20d,
            long avgVolume50d,
            String calculationNote
    ) {
    }

    public record ScannerContextTrace(
            Long tradingSymbolAvgDailyVolume,
            Long symbolContextAvgDailyVolume,
            Double liveEstimatedRvol,
            Double contextRelativeVolume,
            Long indicatorAvgVolume,
            Double indicatorRelativeVolume,
            boolean latestIndicatorsPresent,
            long intradayCandleCount,
            long intradayAvgBarVolume,
            String intradayTimeframe
    ) {
    }

    public record RvolEngineTrace(
            long todayVolume,
            String todayVolumeSource,
            long averageVolume20dUsed,
            long averageVolume50dUsed,
            long baselineVolumeUsed,
            String sourceUsed,
            double computedRvol,
            String rvolSource,
            List<String> resolutionSteps
    ) {
    }

    public record RvolSymbolTraceResponse(
            String symbol,
            boolean dailyCandlesFound,
            int dailyCandleCount,
            int candlesWithVolume,
            int candlesWithoutVolume,
            long avgVolume20d,
            long avgVolume50d,
            long avgVolume20dFromDaily,
            long avgVolume50dFromDaily,
            long averageVolume20dUsed,
            long averageVolume50dUsed,
            String sourceUsed,
            long todayVolume,
            double computedRvol,
            String rvolSource,
            String failureReason,
            String scannerFailureReason,
            VolumeBaselineTrace dailyCandleBaseline,
            VolumeBaselineTrace intradayBaseline,
            VolumeBaselineTrace tradingSymbolBaseline,
            ScannerContextTrace scannerContext,
            RvolEngineTrace rvolEngine,
            List<DailyCandleRow> last30DailyCandles,
            List<String> recommendedFixes,
            long generatedAtMs
    ) {
    }

    public record RvolSourceAuditResponse(
            int universeSize,
            int symbolsWithDailyHistory,
            int symbolsWithoutDailyHistory,
            int symbolsWithVolumeHistory,
            int symbolsWithoutVolumeHistory,
            int symbolsWithWorkingRvol,
            int symbolsWithoutWorkingRvol,
            List<String> symbolsWithoutDailyHistorySample,
            List<String> symbolsWithoutVolumeHistorySample,
            List<String> symbolsWithoutWorkingRvolSample,
            String primaryRootCause,
            List<String> recommendedFixes,
            long generatedAtMs
    ) {
    }
}
