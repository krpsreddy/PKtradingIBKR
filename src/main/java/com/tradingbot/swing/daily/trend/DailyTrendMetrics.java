package com.tradingbot.swing.daily.trend;

import java.math.BigDecimal;
import java.time.LocalDate;

/** In-memory snapshot of daily technical metrics for one symbol. */
public record DailyTrendMetrics(
        String symbol,
        LocalDate asOfDate,
        BigDecimal close,
        BigDecimal ema20,
        BigDecimal ema50,
        BigDecimal ema200,
        BigDecimal atr,
        BigDecimal atrPct,
        BigDecimal week52Position,
        BigDecimal return20d,
        BigDecimal spyReturn20d,
        BigDecimal qqqReturn20d,
        BigDecimal rsVsSpy,
        BigDecimal rsVsQqq,
        int emaAlignmentScore,
        int rsScore,
        int atrQualityScore,
        int persistenceScore,
        int trendScore,
        DailySwingRegime regime,
        String regimeSummary,
        boolean valid
) {
    public static DailyTrendMetrics invalid(String symbol) {
        return new DailyTrendMetrics(
                symbol, null, null, null, null, null, null, null, null,
                null, null, null, null, null,
                0, 0, 0, 0, 0, DailySwingRegime.FAILED_TREND, "Insufficient daily history", false
        );
    }
}
