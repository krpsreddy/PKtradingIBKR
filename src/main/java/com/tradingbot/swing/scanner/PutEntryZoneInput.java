package com.tradingbot.swing.scanner;

import com.tradingbot.swing.daily.trend.DailySwingRegime;

import java.math.BigDecimal;

public record PutEntryZoneInput(
        BigDecimal currentPrice,
        BigDecimal ema20,
        BigDecimal ema50,
        BigDecimal atr,
        double atrPct,
        DailySwingRegime regime,
        PutEntryState entryState,
        int breakdownStrength,
        double distanceFromEma20Pct,
        double historicalAvgReturnPct,
        double historicalHoldDays,
        double historicalWinRate
) {
}
