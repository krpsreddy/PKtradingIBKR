package com.tradingbot.scanner.rvol;

/** Phase 237.5 — resolved RVOL for a symbol at a point in time. */
public record RvolResolved(
        Double computedRvol,
        RvolSource source,
        long averageVolume20dUsed,
        long averageVolume50dUsed,
        long baselineVolumeUsed,
        long todayVolume,
        String sufficiency
) {
    /** No calculated ratio. {@code computedRvol} stays null so a real zero remains distinct. */
    public static RvolResolved none() {
        return new RvolResolved(null, RvolSource.NONE, 0, 0, 0, 0, SameTimeRvol.INSUFFICIENT_HISTORY);
    }

    public String sourceLabel() {
        return source != null ? source.label() : RvolSource.NONE.label();
    }
}
