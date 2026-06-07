package com.tradingbot.swing.daily.trend;

import com.tradingbot.swing.discovery.DailyDiscoveryDirection;
import org.springframework.stereotype.Component;
import org.ta4j.core.BarSeries;

import java.math.BigDecimal;

@Component
public class DailyRegimeClassifier {

    private static final int PERSISTENCE_LOOKBACK = 20;

    public DailySwingRegime classify(
            BigDecimal close,
            BigDecimal ema20,
            BigDecimal ema50,
            BigDecimal ema200,
            BigDecimal week52Position,
            BigDecimal atrPct,
            BigDecimal rsVsSpy,
            BigDecimal rsVsQqq,
            BarSeries series
    ) {
        if (close == null || ema20 == null || ema50 == null) {
            return DailySwingRegime.FAILED_TREND;
        }

        boolean below50 = close.compareTo(ema50) < 0;
        boolean bearStack = ema20.compareTo(ema50) < 0;
        double w52 = week52Position != null ? week52Position.doubleValue() : 50;
        double atr = atrPct != null ? atrPct.doubleValue() : 2.0;
        BigDecimal avgRs = rsVsSpy != null && rsVsQqq != null
                ? rsVsSpy.add(rsVsQqq).divide(BigDecimal.valueOf(2), 6, java.math.RoundingMode.HALF_UP)
                : (rsVsSpy != null ? rsVsSpy : rsVsQqq);
        double rs = avgRs != null ? avgRs.doubleValue() : 0;
        BigDecimal ema50Slope = DailyBarMath.emaSlopePct(series, 50, 10);
        BigDecimal volExp = DailyBarMath.volumeExpansionRatio(series);
        int persist = DailyBarMath.countClosesAboveEma20(series, PERSISTENCE_LOOKBACK);

        if (below50 && bearStack) {
            if (w52 >= 92 && atr > 5 && rs < -0.02) {
                return DailySwingRegime.CLIMAX_TOP;
            }
            if (w52 >= 75 && rs < -0.03 && ema50Slope.doubleValue() < -1) {
                return DailySwingRegime.ROLL_OVER;
            }
            if (w52 >= 55 && w52 < 85 && volExp.doubleValue() >= 1.3) {
                return DailySwingRegime.LATE_STAGE_FAILURE;
            }
            return DailySwingRegime.FAILED_TREND;
        }

        if (w52 >= 88 && bearStack && avgRs != null && rs < 0) {
            return DailySwingRegime.DISTRIBUTION;
        }

        if (w52 >= 85 && close.compareTo(ema20) > 0 && atr > 4.5 && persist < 12) {
            return DailySwingRegime.EXHAUSTION;
        }

        if (w52 >= 90 && atr > 5.5 && volExp.doubleValue() >= 1.8 && close.compareTo(ema20) >= 0) {
            return DailySwingRegime.PARABOLIC;
        }

        if (w52 >= 80 && DailyBarMath.pullbackToEma20Pct(close, ema20).doubleValue() > 0.06) {
            return DailySwingRegime.EXTENDED;
        }

        BigDecimal distHigh = DailyBarMath.distanceFromHighPct(series, 50);
        if (distHigh.doubleValue() <= 0.02 && close.compareTo(ema50) > 0 && rs > 0.01) {
            return DailySwingRegime.SWING_BREAKOUT;
        }

        if (DailyBarMath.ema20CrossedAbove50Recently(series, 15) && w52 < 75) {
            return DailySwingRegime.EARLY_TREND;
        }

        if (w52 >= 70 && w52 < 88
                && DailyBarMath.pullbackToEma20Pct(close, ema20).doubleValue() <= 0.04
                && close.compareTo(ema50) >= 0
                && rs > 0.02
                && DailyBarMath.ema20CrossedAbove50Recently(series, 40)) {
            return DailySwingRegime.SECOND_LEG;
        }

        if (close.compareTo(ema50) >= 0
                && DailyBarMath.pullbackToEma20Pct(close, ema20).doubleValue() <= 0.025
                && close.compareTo(ema20) >= 0) {
            return DailySwingRegime.PULLBACK_CONTINUATION;
        }

        if (ema20.compareTo(ema50) >= 0
                && ema50.compareTo(ema200 != null ? ema200 : ema50) >= 0
                && close.compareTo(ema20) >= 0) {
            return DailySwingRegime.HEALTHY_CONTINUATION;
        }

        return DailySwingRegime.PULLBACK_CONTINUATION;
    }

    /**
     * Phase 227.1C — extension overrides before entry intelligence uses regime.
     * Fixes mislabels (e.g. EARLY_TREND with price 20%+ above EMA20).
     */
    public DailySwingRegime applyExtensionOverrides(
            DailySwingRegime classified,
            double distanceFromEma20Pct,
            int persistence,
            int rsScore
    ) {
        if (classified == null) {
            return DailySwingRegime.FAILED_TREND;
        }
        if (DailyDiscoveryDirection.isBearishRegime(classified.name())) {
            return classified;
        }
        if (distanceFromEma20Pct > 25 && persistence > 70 && rsScore > 80) {
            return DailySwingRegime.PARABOLIC;
        }
        if (distanceFromEma20Pct > 12) {
            return DailySwingRegime.EXTENDED;
        }
        return classified;
    }

    public String summarize(DailySwingRegime regime, DailyTrendMetrics m) {
        return switch (regime) {
            case EARLY_TREND -> "EMA20 reclaimed EMA50 — early swing trend";
            case HEALTHY_CONTINUATION -> "Bullish EMA stack with price holding above EMA20";
            case PULLBACK_CONTINUATION -> "Uptrend intact — constructive pullback to EMA20";
            case SECOND_LEG -> "Second leg after base — RS and structure re-accelerating";
            case SWING_BREAKOUT -> "Breakout near 50-day highs with positive RS";
            case PARABOLIC -> "Parabolic extension — elevated ATR and volume expansion";
            case EXTENDED -> "Extended vs EMA20 — elevated 52-week position";
            case EXHAUSTION -> "Late-stage extension — fading persistence";
            case FAILED_TREND -> "Bearish alignment — below EMA50";
            case ROLL_OVER -> "Roll-over — bear stack with weakening RS and negative EMA50 slope";
            case DISTRIBUTION -> "High 52w range with weakening RS/EMA";
            case CLIMAX_TOP -> "Climax top — extreme 52w + volatility + RS failure";
            case LATE_STAGE_FAILURE -> "Late-cycle failure — high 52w with breakdown volume";
        };
    }
}
