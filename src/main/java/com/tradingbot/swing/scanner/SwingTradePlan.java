package com.tradingbot.swing.scanner;

/** Phase 227.3 — actionable entry/stop/target plan for one side. */
public record SwingTradePlan(
        double currentPrice,
        String idealEntryRange,
        String aggressiveEntry,
        String riskStop,
        Double riskStopPrice,
        String profitTarget,
        Double profitTargetPrice,
        String expectedHold,
        String expectedMove,
        String riskReward,
        String pullbackZone,
        String zoneReason,
        String suggestedAction
) {
    public static SwingTradePlan empty() {
        return new SwingTradePlan(
                0, "—", "—", "—", null, "—", null,
                "—", "—", "—", null, null, null
        );
    }
}
