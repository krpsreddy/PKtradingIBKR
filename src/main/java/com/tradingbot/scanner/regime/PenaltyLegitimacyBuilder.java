package com.tradingbot.scanner.regime;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Phase 237.2 — builds per-tick penalty legitimacy records. */
public final class PenaltyLegitimacyBuilder {

    private PenaltyLegitimacyBuilder() {
    }

    public static void applyToSnapshot(
            RegimeDecisionSnapshot row,
            String pmState,
            int pmScore,
            double gapPct,
            int pmPenalty,
            Double rvol,
            int rvolPenalty,
            boolean rvolPenaltySuppressed,
            String suppressionLevel,
            int supportPenalty,
            int integrity,
            int integrityPenalty,
            boolean degrading,
            int otherPenalty
    ) {
        String pmReason = PenaltyLegitimacyRules.formatPmReason(pmState, pmScore, gapPct, pmPenalty);
        String rvolReason = rvol == null
                ? "RVOL unavailable; numeric penalty not applied"
                : rvolPenaltySuppressed
                ? PenaltyLegitimacyRules.formatRvolBypassReason(rvol)
                : PenaltyLegitimacyRules.formatRvolReason(rvol, rvolPenalty);
        String supportReason = PenaltyLegitimacyRules.formatSupportReason(suppressionLevel, supportPenalty);
        String integrityReason = formatIntegrityReason(integrity, integrityPenalty);
        String otherReason = formatOtherReason(degrading, otherPenalty);

        row.setPmReason(pmReason);
        row.setSupportReason(supportReason);
        row.setSuppressionLevel(suppressionLevel);
        row.setIntegrityReason(integrityReason);
        row.setOtherReason(otherReason);
        row.setPenaltyPattern(PenaltyLegitimacyRules.patternKey(
                pmPenalty, rvolPenalty, supportPenalty, integrityPenalty, otherPenalty));
        row.setPenaltyLegitimacy(buildDetails(
                pmState, pmScore, gapPct, pmPenalty,
                rvol, rvolPenalty, rvolPenaltySuppressed, suppressionLevel, supportPenalty,
                integrity, integrityPenalty, degrading, otherPenalty));
    }

    private static List<RegimeDecisionAuditDtos.PenaltyLegitimacyDetail> buildDetails(
            String pmState,
            int pmScore,
            double gapPct,
            int pmPenalty,
            Double rvol,
            int rvolPenalty,
            boolean rvolPenaltySuppressed,
            String suppressionLevel,
            int supportPenalty,
            int integrity,
            int integrityPenalty,
            boolean degrading,
            int otherPenalty
    ) {
        List<RegimeDecisionAuditDtos.PenaltyLegitimacyDetail> out = new ArrayList<>();
        if (pmPenalty > 0) {
            out.add(new RegimeDecisionAuditDtos.PenaltyLegitimacyDetail(
                    "PM",
                    pmPenalty,
                    "Premarket trend state triggers PM penalty table",
                    String.format(Locale.US, "state=%s score=%d gap=%.2f%%", pmState, pmScore, gapPct),
                    PenaltyLegitimacyRules.pmThresholdDescription(),
                    true
            ));
        }
        if (rvolPenalty > 0) {
            out.add(new RegimeDecisionAuditDtos.PenaltyLegitimacyDetail(
                    "RVOL",
                    rvolPenalty,
                    "Relative volume below minimum threshold",
                    rvol == null ? "unavailable" : String.format(Locale.US, "%.2f", rvol),
                    String.format(Locale.US, ">= %.1f required", PenaltyLegitimacyRules.RVOL_THRESHOLD),
                    true
            ));
        } else if (rvolPenaltySuppressed) {
            out.add(new RegimeDecisionAuditDtos.PenaltyLegitimacyDetail(
                    "RVOL",
                    0,
                    "RVOL_DATA_FAILURE failsafe active",
                    rvol == null ? "unavailable" : String.format(Locale.US, "%.2f", rvol),
                    "penalty suppressed",
                    false
            ));
        }
        if (supportPenalty > 0) {
            out.add(new RegimeDecisionAuditDtos.PenaltyLegitimacyDetail(
                    "SUPPORT",
                    supportPenalty,
                    "Long-side suppression warning active",
                    suppressionLevel,
                    PenaltyLegitimacyRules.SUPPORT_TRIGGER,
                    true
            ));
        }
        if (integrityPenalty > 0) {
            out.add(new RegimeDecisionAuditDtos.PenaltyLegitimacyDetail(
                    "INTEGRITY",
                    integrityPenalty,
                    "Trigger integrity below threshold",
                    String.valueOf(integrity),
                    integrity < 50 ? "< 50" : "< 60",
                    true
            ));
        }
        if (otherPenalty > 0) {
            out.add(new RegimeDecisionAuditDtos.PenaltyLegitimacyDetail(
                    "OTHER",
                    otherPenalty,
                    "Bullish deterioration active",
                    degrading ? "DEGRADING" : "HEALTHY",
                    "deterioration != HEALTHY",
                    true
            ));
        }
        return out;
    }

    private static String formatIntegrityReason(int integrity, int penalty) {
        if (penalty <= 0) {
            return String.format(Locale.US, "No integrity penalty (integrity=%d)", integrity);
        }
        return String.format(Locale.US,
                "Integrity=%d, Penalty=-%d, Valid=true", integrity, penalty);
    }

    private static String formatOtherReason(boolean degrading, int penalty) {
        if (penalty <= 0) {
            return "No deterioration penalty (HEALTHY)";
        }
        return String.format(Locale.US,
                "Deterioration active=%s, Penalty=-%d, Valid=true", degrading, penalty);
    }
}
