package com.tradingbot.scanner.regime;

import com.tradingbot.sessionintelligence.premarket.PremarketTrendState;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Phase 237.2 — thresholds and pattern keys for penalty legitimacy audit. */
public final class PenaltyLegitimacyRules {

    public static final double RVOL_THRESHOLD = 1.5;
    public static final int RVOL_PENALTY = 15;
    public static final int SUPPORT_PENALTY = 10;
    public static final String SUPPORT_TRIGGER = "WARNING";
    public static final double UNIVERSE_SUPPRESSION_THRESHOLD = 0.50;

    private PenaltyLegitimacyRules() {
    }

    public static int pmPenalty(PremarketTrendState state) {
        if (state == null) {
            return 0;
        }
        return switch (state) {
            case WEAK_DRIFT -> 20;
            case FAILED_GAP, RECLAIM_FAILURE, PM_BREAKDOWN, DISTRIBUTION -> 25;
            case PARABOLIC_EXTENSION -> 15;
            default -> 0;
        };
    }

    public static String pmThresholdDescription() {
        return "WEAK_DRIFT=-20, FAILED_GAP/RECLAIM_FAILURE/PM_BREAKDOWN/DISTRIBUTION=-25, PARABOLIC_EXTENSION=-15";
    }

    /** Display pattern e.g. PM20+RVOL15+SUP10 or PM20 only */
    public static String patternKey(int pm, int rvol, int support, int integrity, int other) {
        List<String> parts = new ArrayList<>();
        if (pm > 0) {
            parts.add("PM" + pm);
        }
        if (rvol > 0) {
            parts.add("RVOL" + rvol);
        }
        if (support > 0) {
            parts.add("SUP" + support);
        }
        if (integrity > 0) {
            parts.add("INT" + integrity);
        }
        if (other > 0) {
            parts.add("OTH" + other);
        }
        if (parts.isEmpty()) {
            return "NONE";
        }
        if (parts.size() == 1) {
            return parts.get(0) + " only";
        }
        return String.join("+", parts);
    }

    public static String formatPmReason(
            String pmState,
            int pmScore,
            double gapPct,
            int pmPenalty
    ) {
        if (pmPenalty <= 0) {
            return String.format(Locale.US,
                    "No PM penalty (state=%s, score=%d, gap=%.2f%%)",
                    pmState, pmScore, gapPct);
        }
        return String.format(Locale.US,
                "Premarket State=%s, Score=%d, Gap=%.2f%%, Penalty=-%d, Valid=true",
                pmState, pmScore, gapPct, pmPenalty);
    }

    public static String formatRvolReason(double observed, int penalty) {
        if (penalty <= 0) {
            return String.format(Locale.US,
                    "No RVOL penalty (observed=%.2f >= threshold %.1f)",
                    observed, RVOL_THRESHOLD);
        }
        return String.format(Locale.US,
                "Observed RVOL=%.2f, Threshold=%.1f, Penalty=-%d, Valid=true",
                observed, RVOL_THRESHOLD, penalty);
    }

    public static String formatRvolBypassReason(double observed) {
        return String.format(Locale.US,
                "Observed RVOL=%.2f — RVOL penalty bypassed due to market-wide RVOL data failure",
                observed);
    }

    public static String formatSupportReason(String suppressionLevel, int penalty) {
        if (penalty <= 0) {
            return String.format(Locale.US,
                    "No support penalty (suppression=%s, requires %s)",
                    suppressionLevel, SUPPORT_TRIGGER);
        }
        return String.format(Locale.US,
                "Long suppression=%s, Threshold=%s, Penalty=-%d, Valid=true",
                suppressionLevel, SUPPORT_TRIGGER, penalty);
    }
}
