package com.tradingbot.swing.daily.trend;

import com.tradingbot.swing.daily.DailyCandle;
import com.tradingbot.swing.storage.DailyCandleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.ta4j.core.BarSeries;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Component
@RequiredArgsConstructor
public class DailyTrendComputationEngine {

    private static final int PERSISTENCE_LOOKBACK = 20;
    private static final int RETURN_DAYS = 20;

    private final DailyCandleRepository dailyCandleRepository;
    private final DailyTrendScoreEngine scoreEngine;
    private final DailyRegimeClassifier regimeClassifier;

    public DailyTrendMetrics compute(String symbol, List<DailyCandle> symbolBars, List<DailyCandle> spyBars, List<DailyCandle> qqqBars) {
        String sym = symbol.toUpperCase();
        int barCount = symbolBars == null ? 0 : symbolBars.size();
        if (barCount < DailyBarMath.MIN_STOCK_BARS) {
            return DailyTrendMetrics.insufficientHistory(sym, barCount, DailyBarMath.MIN_STOCK_BARS);
        }
        List<DailyCandle> bars = symbolBars.stream()
                .sorted(java.util.Comparator.comparing(DailyCandle::getDate))
                .toList();
        DailyCandle last = bars.get(bars.size() - 1);
        LocalDate asOf = last.getDate();
        BarSeries series = DailyBarMath.toSeries(bars);
        List<String> warnings = new ArrayList<>();

        // ---- stock-level metrics (independent of SPY/QQQ)
        BigDecimal close = last.getClose();
        BigDecimal ema20 = DailyBarMath.ema(series, 20);
        BigDecimal ema50 = DailyBarMath.ema(series, 50);
        boolean fullHistory = DailyBarMath.hasMinBars(bars);
        BigDecimal ema200 = fullHistory ? DailyBarMath.ema(series, 200) : null;
        if (!fullHistory) {
            warnings.add(DailyTrendMetrics.INSUFFICIENT_HISTORY + ": " + barCount + "/" + DailyBarMath.MIN_BARS
                    + " daily bars - EMA200 unavailable");
        }
        BigDecimal atr = DailyBarMath.atr(series);
        BigDecimal atrPct = scoreEngine.atrPercent(atr, close);
        BigDecimal week52 = DailyBarMath.week52Position(bars);
        BigDecimal ret20 = DailyBarMath.returnOverDays(bars, RETURN_DAYS);
        int atrScore = scoreEngine.atrQualityScore(atrPct);
        int persistence = scoreEngine.persistenceScore(
                DailyBarMath.countClosesAboveEma20(series, PERSISTENCE_LOOKBACK),
                PERSISTENCE_LOOKBACK
        );
        Integer emaAlign = fullHistory ? scoreEngine.emaAlignmentScore(close, ema20, ema50, ema200) : null;

        // ---- benchmark-dependent metrics: SPY and QQQ both required, cut at the symbol's as-of date
        List<DailyCandle> spy = filterThrough(spyBars != null ? spyBars : dailyCandleRepository.findBySymbolOrderByDateAsc("SPY"), asOf);
        List<DailyCandle> qqq = filterThrough(qqqBars != null ? qqqBars : dailyCandleRepository.findBySymbolOrderByDateAsc("QQQ"), asOf);
        List<String> benchIssues = new ArrayList<>();
        String spyIssue = benchmarkIssue("SPY", spy, asOf);
        String qqqIssue = benchmarkIssue("QQQ", qqq, asOf);
        if (spyIssue != null) benchIssues.add(spyIssue);
        if (qqqIssue != null) benchIssues.add(qqqIssue);
        boolean benchOk = benchIssues.isEmpty();
        BigDecimal spyRet = null;
        BigDecimal qqqRet = null;
        BigDecimal rsSpy = null;
        BigDecimal rsQqq = null;
        Integer rsScore = null;
        if (benchOk) {
            spyRet = DailyBarMath.returnOverDays(spy, RETURN_DAYS);
            qqqRet = DailyBarMath.returnOverDays(qqq, RETURN_DAYS);
            rsSpy = ret20.subtract(spyRet);
            rsQqq = ret20.subtract(qqqRet);
            rsScore = scoreEngine.rsScore(rsSpy, rsQqq);
        } else {
            warnings.add(DailyTrendMetrics.MARKET_DATA_UNAVAILABLE + ": " + String.join("; ", benchIssues)
                    + " - relative strength unavailable");
        }

        Integer trendScore = (emaAlign != null && rsScore != null)
                ? scoreEngine.compositeTrendScore(emaAlign, rsScore, atrScore, persistence)
                : null;

        // Regime label is stock-level; RS-dependent branches cannot fire when RS is null.
        DailySwingRegime regime = regimeClassifier.classify(
                close, ema20, ema50, ema200, week52, atrPct, rsSpy, rsQqq, series
        );
        boolean valid = fullHistory && benchOk;
        DailyTrendMetrics partial = build(sym, asOf, close, ema20, ema50, ema200, atr, atrPct, week52, ret20,
                spyRet, qqqRet, rsSpy, rsQqq, emaAlign, rsScore, atrScore, persistence, trendScore, regime, "",
                valid, fullHistory, benchOk, barCount, warnings);
        String summary = regimeClassifier.summarize(regime, partial);
        if (!warnings.isEmpty()) {
            summary = summary + " | " + String.join(" | ", warnings);
        }
        return build(sym, asOf, close, ema20, ema50, ema200, atr, atrPct, week52, ret20,
                spyRet, qqqRet, rsSpy, rsQqq, emaAlign, rsScore, atrScore, persistence, trendScore, regime, summary,
                valid, fullHistory, benchOk, barCount, warnings);
    }

    private static DailyTrendMetrics build(String sym, LocalDate asOf, BigDecimal close, BigDecimal ema20, BigDecimal ema50,
                                           BigDecimal ema200, BigDecimal atr, BigDecimal atrPct, BigDecimal week52,
                                           BigDecimal ret20, BigDecimal spyRet, BigDecimal qqqRet, BigDecimal rsSpy,
                                           BigDecimal rsQqq, Integer emaAlign, Integer rsScore, int atrScore,
                                           int persistence, Integer trendScore, DailySwingRegime regime, String summary,
                                           boolean valid, boolean fullHistory, boolean benchOk, int barCount,
                                           List<String> warnings) {
        return new DailyTrendMetrics(
                sym, asOf, close, ema20, ema50, ema200, atr, atrPct, week52,
                ret20, spyRet, qqqRet, rsSpy, rsQqq,
                emaAlign, rsScore, atrScore, persistence, trendScore, regime, summary, valid,
                fullHistory ? DailyTrendMetrics.OK : DailyTrendMetrics.INSUFFICIENT_HISTORY,
                benchOk ? DailyTrendMetrics.OK : DailyTrendMetrics.MARKET_DATA_UNAVAILABLE,
                barCount, List.copyOf(warnings)
        );
    }

    public DailyTrendMetrics compute(String symbol, List<DailyCandle> spyBars, List<DailyCandle> qqqBars) {
        List<DailyCandle> bars = dailyCandleRepository.findBySymbolOrderByDateAsc(symbol.toUpperCase());
        return compute(symbol, bars, spyBars, qqqBars);
    }

    /** Historical point-in-time metrics for daily discovery (bars through asOf inclusive). */
    public DailyTrendMetrics computeAsOf(
            String symbol,
            List<DailyCandle> allSymbolBars,
            List<DailyCandle> spyBars,
            List<DailyCandle> qqqBars,
            LocalDate asOf
    ) {
        String sym = symbol.toUpperCase();
        List<DailyCandle> symbolBars = allSymbolBars.stream()
                .filter(c -> !c.getDate().isAfter(asOf))
                .sorted(java.util.Comparator.comparing(DailyCandle::getDate))
                .toList();
        if (!DailyBarMath.hasMinBars(symbolBars)) {
            return DailyTrendMetrics.insufficientHistory(sym, symbolBars.size(), DailyBarMath.MIN_BARS);
        }
        DailyCandle last = symbolBars.get(symbolBars.size() - 1);
        if (!last.getDate().equals(asOf)) {
            return DailyTrendMetrics.insufficientHistory(sym, symbolBars.size(), DailyBarMath.MIN_BARS);
        }
        List<DailyCandle> spy = filterThrough(spyBars, asOf);
        List<DailyCandle> qqq = filterThrough(qqqBars, asOf);
        return compute(sym, symbolBars, spy, qqq);
    }

    /**
     * Null when the benchmark series is usable for a 20-day return ending on {@code asOf}.
     * The stock session and the benchmark session used together must be the same trading date:
     * a benchmark whose last bar is not {@code asOf} is MARKET_DATA_UNAVAILABLE, not a neutral relative-strength reading.
     */
    static String benchmarkIssue(String name, List<DailyCandle> barsThroughAsOf, LocalDate asOf) {
        if (barsThroughAsOf == null || barsThroughAsOf.isEmpty()) {
            return name + ": no daily bars";
        }
        LocalDate lastDate = barsThroughAsOf.get(barsThroughAsOf.size() - 1).getDate();
        if (!lastDate.equals(asOf)) {
            return name + ": last daily bar " + lastDate + " does not match symbol as-of " + asOf;
        }
        if (barsThroughAsOf.size() < RETURN_DAYS + 1) {
            return name + ": " + barsThroughAsOf.size() + " daily bars (need " + (RETURN_DAYS + 1) + ")";
        }
        return null;
    }

    private static List<DailyCandle> filterThrough(List<DailyCandle> bars, LocalDate asOf) {
        if (bars == null) {
            return List.of();
        }
        return bars.stream()
                .filter(c -> !c.getDate().isAfter(asOf))
                .sorted(java.util.Comparator.comparing(DailyCandle::getDate))
                .toList();
    }
}