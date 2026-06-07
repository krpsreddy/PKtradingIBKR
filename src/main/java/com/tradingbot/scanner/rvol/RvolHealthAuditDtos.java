package com.tradingbot.scanner.rvol;

import java.util.List;

/** Phase 237.3 — RVOL health audit API payloads. */
public final class RvolHealthAuditDtos {

    private RvolHealthAuditDtos() {
    }

    public record RvolSymbolHealthRow(
            String symbol,
            long todayVolume,
            long averageVolume20d,
            long averageVolume50d,
            double computedRvol,
            String rvolSource,
            Long lastVolumeTimestamp,
            boolean hasLiveVolume,
            boolean hasHistoricalVolume,
            long volumeDataAgeSeconds,
            boolean rvolPenaltyApplied,
            RvolHealthState symbolHealthState
    ) {
    }

    public record RvolUniverseSummary(
            int universeSize,
            int rvolZeroCount,
            int rvolBelowThresholdCount,
            int rvolHealthyCount,
            double zeroRvolPercent,
            double healthyRvolPercent,
            double belowThresholdPercent
    ) {
    }

    public record ScannerHealthFlag(
            String flag,
            boolean active,
            String message
    ) {
    }

    /** Phase 237.5 — universe RVOL source distribution. */
    public record RvolSourceMixEntry(
            String source,
            int count
    ) {
    }

    public record RvolHealthReport(
            RvolUniverseSummary summary,
            List<RvolSymbolHealthRow> symbols,
            RvolHealthState universeRvolHealthState,
            boolean rvolDataFailure,
            boolean rvolPenaltySuppressed,
            List<ScannerHealthFlag> flags,
            List<RvolSourceMixEntry> rvolSourceMix,
            long generatedAtMs
    ) {
    }
}
