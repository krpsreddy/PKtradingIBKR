package com.tradingbot.swing.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record DailyTrendRowDto(
        String symbol,
        LocalDate asOfDate,
        int trendScore,
        int emaAlignmentScore,
        int rsScore,
        int atrQualityScore,
        int persistenceScore,
        BigDecimal ema20,
        BigDecimal ema50,
        BigDecimal ema200,
        BigDecimal atr,
        BigDecimal atrPct,
        BigDecimal week52Position,
        BigDecimal closePrice,
        BigDecimal rsVsSpy,
        BigDecimal rsVsQqq,
        String regime,
        String regimeSummary,
        LocalDateTime computedAt
) {
}
