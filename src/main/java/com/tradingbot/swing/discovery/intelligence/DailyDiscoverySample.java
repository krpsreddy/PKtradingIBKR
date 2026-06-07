package com.tradingbot.swing.discovery.intelligence;

import java.math.BigDecimal;
import java.time.LocalDate;

/** One regime-day observation mined from daily candles (Phase 225). */
public record DailyDiscoverySample(
        String symbol,
        LocalDate date,
        String regime,
        String clusterKey,
        String sector,
        String maturity,
        int trendScore,
        int persistence,
        int rsScore,
        int emaAlignment,
        BigDecimal atrPct,
        BigDecimal rsVsSpy,
        BigDecimal rsVsQqq,
        BigDecimal week52Position,
        BigDecimal pullbackDepthPct,
        BigDecimal ema50SlopePct,
        BigDecimal ema200SlopePct,
        BigDecimal volumeExpansion,
        int distributionScore,
        int reclaimFailureScore,
        int breakdownPersistence,
        double forwardReturnPct,
        int holdDays,
        boolean win
) {
}
