package com.tradingbot.swing.daily.trend;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Component
public class DailyTrendScoreEngine {

    public int emaAlignmentScore(BigDecimal close, BigDecimal ema20, BigDecimal ema50, BigDecimal ema200) {
        if (close == null || ema20 == null || ema50 == null || ema200 == null) {
            return 0;
        }
        int score = 0;
        if (close.compareTo(ema20) >= 0) score += 25;
        if (ema20.compareTo(ema50) >= 0) score += 25;
        if (ema50.compareTo(ema200) >= 0) score += 25;
        if (close.compareTo(ema200) >= 0) score += 25;
        return score;
    }

    public int rsScore(BigDecimal rsVsSpy, BigDecimal rsVsQqq) {
        if (rsVsSpy == null && rsVsQqq == null) {
            return 50;
        }
        BigDecimal avg = average(rsVsSpy, rsVsQqq);
        double rs = avg.doubleValue();
        if (rs >= 0.08) return 95;
        if (rs >= 0.05) return 85;
        if (rs >= 0.02) return 72;
        if (rs >= 0) return 58;
        if (rs >= -0.02) return 42;
        if (rs >= -0.05) return 28;
        return 12;
    }

    public int atrQualityScore(BigDecimal atrPct) {
        if (atrPct == null) {
            return 50;
        }
        double pct = atrPct.doubleValue();
        if (pct >= 1.2 && pct <= 3.5) return 90;
        if (pct >= 0.8 && pct <= 5.0) return 75;
        if (pct >= 0.5 && pct <= 7.0) return 55;
        if (pct > 7.0) return 30;
        return 35;
    }

    public int persistenceScore(int closesAboveEma20, int lookback) {
        if (lookback <= 0) {
            return 0;
        }
        return (int) Math.round(100.0 * closesAboveEma20 / lookback);
    }

    public int compositeTrendScore(int emaAlignment, int rs, int atrQuality, int persistence) {
        int raw = (int) Math.round(
                emaAlignment * 0.35
                        + rs * 0.30
                        + atrQuality * 0.15
                        + persistence * 0.20
        );
        return clamp(raw);
    }

    public BigDecimal atrPercent(BigDecimal atr, BigDecimal close) {
        if (atr == null || close == null || close.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }
        return atr.divide(close, 6, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100))
                .setScale(4, RoundingMode.HALF_UP);
    }

    private static BigDecimal average(BigDecimal a, BigDecimal b) {
        if (a == null) return b != null ? b : BigDecimal.ZERO;
        if (b == null) return a;
        return a.add(b).divide(BigDecimal.valueOf(2), 6, RoundingMode.HALF_UP);
    }

    private static int clamp(int v) {
        return Math.max(0, Math.min(100, v));
    }
}
