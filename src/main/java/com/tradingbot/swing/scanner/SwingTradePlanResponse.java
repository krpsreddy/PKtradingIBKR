package com.tradingbot.swing.scanner;

/** Phase 227.3J — trade plan API payload. */
public record SwingTradePlanResponse(
        String symbol,
        String side,
        String dailyRegime,
        String trendGrade,
        String entryGrade,
        String operationalAction,
        SwingTradePlan plan,
        DailySwingOpportunity opportunity
) {
    public static SwingTradePlanResponse from(DailySwingOpportunity o, boolean longSide) {
        if (longSide) {
            return new SwingTradePlanResponse(
                    o.symbol(),
                    "LONG",
                    o.dailyRegime(),
                    o.dailyLongGrade().label(),
                    o.longEntryGrade() != null ? o.longEntryGrade().label() : "—",
                    o.longEntryLabel(),
                    o.longTradePlan(),
                    o
            );
        }
        return new SwingTradePlanResponse(
                o.symbol(),
                "SHORT",
                o.dailyRegime(),
                o.dailyShortGrade().label(),
                o.putEntryGrade() != null ? o.putEntryGrade().label() : "—",
                o.putEntryLabel(),
                o.putTradePlan(),
                o
        );
    }
}
