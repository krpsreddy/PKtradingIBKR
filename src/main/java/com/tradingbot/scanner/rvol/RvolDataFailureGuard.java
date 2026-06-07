package com.tradingbot.scanner.rvol;

import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicReference;

/**
 * Phase 237.3 — market-wide RVOL data failure failsafe.
 * When active, regime audit must not apply RVOL penalties.
 */
@Component
public class RvolDataFailureGuard {

    public static final String FLAG_RVOL_DATA_FAILURE = "RVOL_DATA_FAILURE";
    /** Percent scale (0–100). */
    public static final double ZERO_RVOL_FAILURE_THRESHOLD_PCT = 70.0;
    public static final double HEALTHY_RVOL_MIN_PERCENT = 10.0;

    private final AtomicReference<RvolHealthAuditDtos.RvolUniverseSummary> lastSummary =
            new AtomicReference<>();
    private volatile boolean failsafeActive;
    private volatile RvolHealthState universeState = RvolHealthState.HEALTHY;
    private volatile String failsafeMessage = "";

    public void update(RvolHealthAuditDtos.RvolUniverseSummary summary) {
        lastSummary.set(summary);
        if (summary == null || summary.universeSize() == 0) {
            failsafeActive = false;
            universeState = RvolHealthState.HEALTHY;
            failsafeMessage = "";
            return;
        }
        boolean failure = summary.zeroRvolPercent() >= ZERO_RVOL_FAILURE_THRESHOLD_PCT
                || summary.healthyRvolPercent() <= HEALTHY_RVOL_MIN_PERCENT;
        failsafeActive = failure;
        universeState = classifyUniverse(summary);
        if (failure) {
            failsafeMessage = String.format(
                    "RVOL penalty bypassed: %.0f%% zero RVOL, %.0f%% healthy (thresholds %.0f%% / %.0f%%)",
                    summary.zeroRvolPercent(),
                    summary.healthyRvolPercent(),
                    ZERO_RVOL_FAILURE_THRESHOLD_PCT,
                    HEALTHY_RVOL_MIN_PERCENT);
        } else {
            failsafeMessage = "";
        }
    }

    public boolean isFailsafeActive() {
        return failsafeActive;
    }

    public RvolHealthState getUniverseState() {
        return universeState;
    }

    public String getFailsafeMessage() {
        return failsafeMessage;
    }

    public RvolHealthAuditDtos.RvolUniverseSummary getLastSummary() {
        return lastSummary.get();
    }

    private static RvolHealthState classifyUniverse(RvolHealthAuditDtos.RvolUniverseSummary s) {
        if (s.zeroRvolPercent() >= ZERO_RVOL_FAILURE_THRESHOLD_PCT) {
            return RvolHealthState.FAILED;
        }
        if (s.healthyRvolPercent() <= HEALTHY_RVOL_MIN_PERCENT) {
            return RvolHealthState.FAILED;
        }
        if (s.zeroRvolPercent() >= 40 || s.belowThresholdPercent() >= 80) {
            return RvolHealthState.DEGRADED;
        }
        return RvolHealthState.HEALTHY;
    }
}
