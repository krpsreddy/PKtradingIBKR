package com.tradingbot.swing.daily.trend;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * In-memory snapshot of daily technical metrics for one symbol.
 * <p>
 * {@code valid} keeps its original meaning for existing callers: every score is available
 * (>= {@link DailyBarMath#MIN_BARS} bars AND fresh SPY/QQQ benchmarks). When it is false the
 * stock-level metrics may still be present ({@link #stockMetricsAvailable()}): EMA20/EMA50, ATR,
 * 52-week position, 20d return, persistence and the regime label. Benchmark-dependent values
 * (SPY/QQQ returns, RS, rsScore, trendScore) are null when benchmarks are missing; EMA200-dependent
 * values (ema200, emaAlignmentScore, trendScore) are null when history is short. Missing data is
 * never replaced by a neutral number.
 */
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
        Integer emaAlignmentScore,
        Integer rsScore,
        int atrQualityScore,
        int persistenceScore,
        Integer trendScore,
        DailySwingRegime regime,
        String regimeSummary,
        boolean valid,
        /** OK or INSUFFICIENT_HISTORY (fewer than MIN_BARS daily bars; EMA200 unavailable). */
        String historyStatus,
        /** OK or MARKET_DATA_UNAVAILABLE (SPY/QQQ missing, short or not aligned to asOfDate). */
        String benchmarkStatus,
        int barCount,
        List<String> warnings
) {
    public static final String OK = "OK";
    public static final String INSUFFICIENT_HISTORY = "INSUFFICIENT_HISTORY";
    public static final String MARKET_DATA_UNAVAILABLE = "MARKET_DATA_UNAVAILABLE";
    /** Benchmarks were not evaluated (symbol has too few bars for any metric). */
    public static final String NOT_EVALUATED = "NOT_EVALUATED";

    /** True when stock-level metrics (EMA20/EMA50, ATR, regime) were computed. */
    public boolean stockMetricsAvailable() {
        return close != null && ema20 != null && ema50 != null && regime != null;
    }

    public boolean ema200Available() {
        return ema200 != null;
    }

    public boolean benchmarkAvailable() {
        return OK.equals(benchmarkStatus);
    }

    /** OK, or the first data issue (INSUFFICIENT_HISTORY before MARKET_DATA_UNAVAILABLE). */
    public String dataStatus() {
        if (!OK.equals(historyStatus)) return historyStatus;
        return benchmarkStatus;
    }

    /** Kept for source compatibility; prefer {@link #insufficientHistory}. */
    public static DailyTrendMetrics invalid(String symbol) {
        return insufficientHistory(symbol, 0, DailyBarMath.MIN_STOCK_BARS);
    }

    /** Too few bars even for EMA50/ATR: nothing is computed. Regime is null (never FAILED_TREND for missing data). */
    public static DailyTrendMetrics insufficientHistory(String symbol, int barCount, int requiredBars) {
        String w = INSUFFICIENT_HISTORY + ": " + barCount + "/" + requiredBars + " daily bars";
        return new DailyTrendMetrics(
                symbol, null, null, null, null, null, null, null, null,
                null, null, null, null, null,
                null, null, 0, 0, null, null, w,
                false, INSUFFICIENT_HISTORY, NOT_EVALUATED, barCount, List.of(w)
        );
    }
}