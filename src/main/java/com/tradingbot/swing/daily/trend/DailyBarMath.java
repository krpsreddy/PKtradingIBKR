package com.tradingbot.swing.daily.trend;

import com.tradingbot.swing.daily.DailyCandle;
import org.ta4j.core.BarSeries;
import org.ta4j.core.BaseBarSeriesBuilder;
import org.ta4j.core.indicators.ATRIndicator;
import org.ta4j.core.indicators.EMAIndicator;
import org.ta4j.core.indicators.helpers.ClosePriceIndicator;
import org.ta4j.core.indicators.helpers.HighPriceIndicator;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Comparator;
import java.util.List;

/** ta4j daily bar series helpers for swing intelligence. */
public final class DailyBarMath {

    private static final ZoneId US_EAST = ZoneId.of("America/New_York");
    private static final int ATR_PERIOD = 14;
    /** EMA200 needs 200 bars plus a 10-bar warm-up. Below this a symbol is INSUFFICIENT_HISTORY. */
    public static final int MIN_BARS = 210;
    /** Minimum for stock-level metrics without EMA200 (EMA50 + ATR14 + 20d return); same as the swing scanner's MIN_CANDLES. */
    public static final int MIN_STOCK_BARS = 60;

    private DailyBarMath() {
    }

    public static BarSeries toSeries(List<DailyCandle> candles) {
        List<DailyCandle> sorted = candles.stream()
                .sorted(Comparator.comparing(DailyCandle::getDate))
                .toList();
        BarSeries series = new BaseBarSeriesBuilder()
                .withName(sorted.isEmpty() ? "?" : sorted.get(0).getSymbol())
                .build();
        for (DailyCandle c : sorted) {
            ZonedDateTime end = c.getDate().atTime(16, 0).atZone(US_EAST);
            series.addBar(
                    Duration.ofDays(1),
                    end,
                    c.getOpen().doubleValue(),
                    c.getHigh().doubleValue(),
                    c.getLow().doubleValue(),
                    c.getClose().doubleValue(),
                    c.getVolume() != null ? c.getVolume().doubleValue() : 0.0
            );
        }
        return series;
    }

    public static boolean hasMinBars(List<DailyCandle> candles) {
        return candles != null && candles.size() >= MIN_BARS;
    }

    public static BigDecimal ema(BarSeries series, int period) {
        int idx = series.getEndIndex();
        ClosePriceIndicator close = new ClosePriceIndicator(series);
        EMAIndicator ema = new EMAIndicator(close, period);
        return toBd(ema.getValue(idx));
    }

    public static BigDecimal atr(BarSeries series) {
        int idx = series.getEndIndex();
        ATRIndicator atr = new ATRIndicator(series, ATR_PERIOD);
        return toBd(atr.getValue(idx));
    }

    public static BigDecimal week52Position(List<DailyCandle> candles) {
        int lookback = Math.min(252, candles.size());
        List<DailyCandle> window = candles.stream()
                .sorted(Comparator.comparing(DailyCandle::getDate))
                .skip(Math.max(0, candles.size() - lookback))
                .toList();
        if (window.isEmpty()) {
            return BigDecimal.ZERO;
        }
        BigDecimal high = window.stream().map(DailyCandle::getHigh).max(BigDecimal::compareTo).orElse(BigDecimal.ONE);
        BigDecimal low = window.stream().map(DailyCandle::getLow).min(BigDecimal::compareTo).orElse(BigDecimal.ZERO);
        BigDecimal close = window.get(window.size() - 1).getClose();
        BigDecimal range = high.subtract(low);
        if (range.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.valueOf(50);
        }
        return close.subtract(low)
                .divide(range, 6, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100))
                .setScale(4, RoundingMode.HALF_UP);
    }

    public static BigDecimal returnOverDays(List<DailyCandle> candles, int days) {
        List<DailyCandle> sorted = candles.stream()
                .sorted(Comparator.comparing(DailyCandle::getDate))
                .toList();
        if (sorted.size() < days + 1) {
            return BigDecimal.ZERO;
        }
        BigDecimal start = sorted.get(sorted.size() - 1 - days).getClose();
        BigDecimal end = sorted.get(sorted.size() - 1).getClose();
        if (start.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }
        return end.subtract(start)
                .divide(start, 6, RoundingMode.HALF_UP);
    }

    public static int countClosesAboveEma20(BarSeries series, int lookback) {
        ClosePriceIndicator close = new ClosePriceIndicator(series);
        EMAIndicator ema20 = new EMAIndicator(close, 20);
        int end = series.getEndIndex();
        int start = Math.max(series.getBeginIndex(), end - lookback + 1);
        int count = 0;
        for (int i = start; i <= end; i++) {
            if (close.getValue(i).doubleValue() >= ema20.getValue(i).doubleValue()) {
                count++;
            }
        }
        return count;
    }

    public static boolean ema20CrossedAbove50Recently(BarSeries series, int withinDays) {
        ClosePriceIndicator close = new ClosePriceIndicator(series);
        EMAIndicator ema20 = new EMAIndicator(close, 20);
        EMAIndicator ema50 = new EMAIndicator(close, 50);
        int end = series.getEndIndex();
        int start = Math.max(series.getBeginIndex() + 1, end - withinDays);
        for (int i = start; i <= end; i++) {
            boolean nowAbove = ema20.getValue(i).isGreaterThan(ema50.getValue(i));
            boolean prevBelow = ema20.getValue(i - 1).isLessThanOrEqual(ema50.getValue(i - 1));
            if (nowAbove && prevBelow) {
                return true;
            }
        }
        return false;
    }

    public static BigDecimal distanceFromHighPct(BarSeries series, int lookback) {
        HighPriceIndicator high = new HighPriceIndicator(series);
        ClosePriceIndicator close = new ClosePriceIndicator(series);
        int end = series.getEndIndex();
        int start = Math.max(series.getBeginIndex(), end - lookback + 1);
        double maxHigh = 0;
        for (int i = start; i <= end; i++) {
            maxHigh = Math.max(maxHigh, high.getValue(i).doubleValue());
        }
        double c = close.getValue(end).doubleValue();
        if (maxHigh <= 0) {
            return BigDecimal.ZERO;
        }
        return BigDecimal.valueOf((maxHigh - c) / maxHigh).setScale(6, RoundingMode.HALF_UP);
    }

    public static BigDecimal pullbackToEma20Pct(BigDecimal close, BigDecimal ema20) {
        if (ema20.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }
        return close.subtract(ema20).abs()
                .divide(ema20, 6, RoundingMode.HALF_UP);
    }

    /** EMA slope as % change over lookback days (positive = rising). */
    public static BigDecimal emaSlopePct(BarSeries series, int period, int lookbackDays) {
        ClosePriceIndicator close = new ClosePriceIndicator(series);
        EMAIndicator ema = new EMAIndicator(close, period);
        int end = series.getEndIndex();
        int start = Math.max(series.getBeginIndex(), end - lookbackDays);
        double now = ema.getValue(end).doubleValue();
        double then = ema.getValue(start).doubleValue();
        if (then <= 0) {
            return BigDecimal.ZERO;
        }
        return BigDecimal.valueOf((now - then) / then * 100.0)
                .setScale(2, RoundingMode.HALF_UP);
    }

    /** Recent 5d avg volume / prior 20d avg volume. */
    public static BigDecimal volumeExpansionRatio(BarSeries series) {
        int end = series.getEndIndex();
        int start = Math.max(series.getBeginIndex(), end - 25);
        double recent = 0;
        double prior = 0;
        int recentN = 0;
        int priorN = 0;
        for (int i = end - 4; i <= end; i++) {
            if (i >= start) {
                recent += series.getBar(i).getVolume().doubleValue();
                recentN++;
            }
        }
        for (int i = end - 24; i <= end - 5; i++) {
            if (i >= start) {
                prior += series.getBar(i).getVolume().doubleValue();
                priorN++;
            }
        }
        if (priorN == 0 || prior <= 0) {
            return BigDecimal.ONE;
        }
        double recentAvg = recentN > 0 ? recent / recentN : 0;
        double priorAvg = prior / priorN;
        return BigDecimal.valueOf(recentAvg / priorAvg).setScale(2, RoundingMode.HALF_UP);
    }

    public static BigDecimal distanceFromEmaPct(BigDecimal close, BigDecimal ema) {
        if (ema == null || ema.compareTo(BigDecimal.ZERO) <= 0 || close == null) {
            return BigDecimal.ZERO;
        }
        return close.subtract(ema)
                .divide(ema, 6, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100))
                .setScale(2, RoundingMode.HALF_UP);
    }

    private static BigDecimal toBd(org.ta4j.core.num.Num num) {
        if (num == null) {
            return BigDecimal.ZERO;
        }
        return BigDecimal.valueOf(num.doubleValue()).setScale(6, RoundingMode.HALF_UP);
    }
}
