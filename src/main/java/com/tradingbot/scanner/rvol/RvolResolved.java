package com.tradingbot.scanner.rvol;

/** Phase 237.5 — resolved RVOL for a symbol at a point in time. */
public record RvolResolved(
        double computedRvol,
        RvolSource source,
        long averageVolume20dUsed,
        long averageVolume50dUsed,
        long baselineVolumeUsed,
        long todayVolume
) {
    public static RvolResolved none() {
        return new RvolResolved(0, RvolSource.NONE, 0, 0, 0, 0);
    }

    public String sourceLabel() {
        return source != null ? source.label() : RvolSource.NONE.label();
    }
}
