package com.tradingbot.intelligence.live;

import com.tradingbot.intelligence.snapshot.dto.IntelligenceSnapshotDtos.ScannerOpportunityDto;

import java.util.Comparator;
import java.util.function.ToIntFunction;

/**
 * Scanner order: higher dominance, then higher conviction, then symbol A to Z.
 * The symbol comparison is only a tie-break. It is not the rank.
 */
public final class ScannerRankOrder {

    private ScannerRankOrder() {
    }

    public static Comparator<ScannerOpportunityDto> byDominance(ToIntFunction<ScannerOpportunityDto> dominance) {
        return Comparator.comparingInt(dominance).reversed()
                .thenComparing(Comparator.comparingInt(ScannerOpportunityDto::convictionScore).reversed())
                .thenComparing(ScannerRankOrder::symbolKey);
    }

    private static String symbolKey(ScannerOpportunityDto opportunity) {
        return opportunity.symbol() == null ? "" : opportunity.symbol();
    }
}
