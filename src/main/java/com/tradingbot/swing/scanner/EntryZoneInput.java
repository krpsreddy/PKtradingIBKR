package com.tradingbot.swing.scanner;

import com.tradingbot.swing.daily.trend.DailySwingRegime;

import java.math.BigDecimal;

/** Inputs for long entry zone planning. */
public record EntryZoneInput(
        BigDecimal currentPrice,
        BigDecimal ema20,
        BigDecimal ema50,
        BigDecimal atr,
        double atrPct,
        DailySwingRegime regime,
        EntryState entryState,
        int persistence,
        int rsScore,
        int trendQuality,
        int entryQuality,
        double distanceFromEma20Pct,
        double historicalAvgReturnPct,
        double historicalHoldDays,
        double historicalWinRate
) {
}
