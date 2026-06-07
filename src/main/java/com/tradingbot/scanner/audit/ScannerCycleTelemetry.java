package com.tradingbot.scanner.audit;

import java.util.List;

/** Phase 235 — one scanner cycle summary. */
public record ScannerCycleTelemetry(
        long cycleAtMs,
        int generation,
        List<String> top20Selected,
        List<String> top20Rejected,
        List<RankChange> rankChanges
) {
    public record RankChange(
            String symbol,
            int previousRank,
            int currentRank,
            String promotionReason,
            String demotionReason
    ) {}
}
