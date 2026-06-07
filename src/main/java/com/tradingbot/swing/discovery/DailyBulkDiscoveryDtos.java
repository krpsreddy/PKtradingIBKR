package com.tradingbot.swing.discovery;

import java.util.List;

/** Phase 224 — daily autonomous discovery report DTOs. */
public final class DailyBulkDiscoveryDtos {

    private DailyBulkDiscoveryDtos() {
    }

    public record DailyMetaDto(
            int lookbackDays,
            int sampleCount,
            long generatedAtMs,
            String disclaimer,
            String direction,
            String focusLabel
    ) {
    }

    public record DailyExplainableRegimeDto(
            String regime,
            String direction,
            List<String> conditions,
            double winRate,
            double avgHoldDays,
            int sampleCount,
            int discoveryConfidence,
            double avgTrendScore,
            double avgRsVsSpy,
            double continuationProbability,
            String expectancyLabel
    ) {
    }

    public record DailyRegimeFamilyDto(
            String family,
            int sampleCount,
            double winRate,
            double continuationPct,
            double avgHoldDays
    ) {
    }

    public record DailyFailureClusterDto(
            String clusterKey,
            int frequency,
            double failureRate,
            String dominantRegime
    ) {
    }

    public record DailyRsLeaderDto(
            String symbol,
            double rsVsSpy,
            double rsVsQqq,
            int trendScore,
            String regime
    ) {
    }

    public record DailySectorDnaDto(
            String sector,
            int sampleCount,
            double avgTrendScore,
            double avgWinRate,
            String dominantRegime
    ) {
    }

    public record DailyTrendMaturityDto(
            String maturity,
            int sampleCount,
            double winRate,
            String note
    ) {
    }

    public record DailyBulkDiscoveryReportDto(
            DailyMetaDto meta,
            List<String> insights,
            List<DailyExplainableRegimeDto> explainableRegimes,
            List<DailyRegimeFamilyDto> regimeFamilies,
            List<DailyFailureClusterDto> failureClusters,
            List<DailyRsLeaderDto> rsLeaders,
            List<DailySectorDnaDto> sectorDna,
            List<DailyTrendMaturityDto> trendMaturity,
            List<DailyExplainableRegimeDto> topDiscoveries
    ) {
    }
}
