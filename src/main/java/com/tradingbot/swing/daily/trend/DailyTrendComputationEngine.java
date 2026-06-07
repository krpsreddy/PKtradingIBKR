package com.tradingbot.swing.daily.trend;

import com.tradingbot.swing.daily.DailyCandle;
import com.tradingbot.swing.storage.DailyCandleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.ta4j.core.BarSeries;

import java.time.LocalDate;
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
        if (!DailyBarMath.hasMinBars(symbolBars)) {
            return DailyTrendMetrics.invalid(sym);
        }
        BarSeries series = DailyBarMath.toSeries(symbolBars);
        DailyCandle last = symbolBars.stream()
                .max(java.util.Comparator.comparing(DailyCandle::getDate))
                .orElseThrow();

        var close = last.getClose();
        var ema20 = DailyBarMath.ema(series, 20);
        var ema50 = DailyBarMath.ema(series, 50);
        var ema200 = DailyBarMath.ema(series, 200);
        var atr = DailyBarMath.atr(series);
        var atrPct = scoreEngine.atrPercent(atr, close);
        var week52 = DailyBarMath.week52Position(symbolBars);
        var ret20 = DailyBarMath.returnOverDays(symbolBars, RETURN_DAYS);

        List<DailyCandle> spy = spyBars != null ? spyBars : dailyCandleRepository.findBySymbolOrderByDateAsc("SPY");
        List<DailyCandle> qqq = qqqBars != null ? qqqBars : dailyCandleRepository.findBySymbolOrderByDateAsc("QQQ");

        var spyRet = DailyBarMath.returnOverDays(spy, RETURN_DAYS);
        var qqqRet = DailyBarMath.returnOverDays(qqq, RETURN_DAYS);
        var rsSpy = ret20.subtract(spyRet);
        var rsQqq = ret20.subtract(qqqRet);

        int emaAlign = scoreEngine.emaAlignmentScore(close, ema20, ema50, ema200);
        int rsScore = scoreEngine.rsScore(rsSpy, rsQqq);
        int atrScore = scoreEngine.atrQualityScore(atrPct);
        int persistence = scoreEngine.persistenceScore(
                DailyBarMath.countClosesAboveEma20(series, PERSISTENCE_LOOKBACK),
                PERSISTENCE_LOOKBACK
        );
        int trendScore = scoreEngine.compositeTrendScore(emaAlign, rsScore, atrScore, persistence);

        DailySwingRegime regime = regimeClassifier.classify(
                close, ema20, ema50, ema200, week52, atrPct, rsSpy, rsQqq, series
        );
        DailyTrendMetrics partial = new DailyTrendMetrics(
                sym, last.getDate(), close, ema20, ema50, ema200, atr, atrPct, week52,
                ret20, spyRet, qqqRet, rsSpy, rsQqq,
                emaAlign, rsScore, atrScore, persistence, trendScore, regime, "", true
        );
        String summary = regimeClassifier.summarize(regime, partial);
        return new DailyTrendMetrics(
                sym, last.getDate(), close, ema20, ema50, ema200, atr, atrPct, week52,
                ret20, spyRet, qqqRet, rsSpy, rsQqq,
                emaAlign, rsScore, atrScore, persistence, trendScore, regime, summary, true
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
            return DailyTrendMetrics.invalid(sym);
        }
        DailyCandle last = symbolBars.get(symbolBars.size() - 1);
        if (!last.getDate().equals(asOf)) {
            return DailyTrendMetrics.invalid(sym);
        }
        List<DailyCandle> spy = filterThrough(spyBars, asOf);
        List<DailyCandle> qqq = filterThrough(qqqBars, asOf);
        return compute(sym, symbolBars, spy, qqq);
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
