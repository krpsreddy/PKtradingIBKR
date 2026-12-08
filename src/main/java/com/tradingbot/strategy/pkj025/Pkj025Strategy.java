package com.tradingbot.strategy.pkj025;

import com.tradingbot.strategy.StrategyDescriptor;
import com.tradingbot.strategy.StrategyIds;
import com.tradingbot.strategy.TradingStrategy;
import com.tradingbot.strategy.daily.DailyBar;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * PKJ-025 rules (pure, no I/O). Every evaluation uses only bars dated on or before the signal session,
 * so there is no lookahead. Mirrors PKR_PKJ001_Paper_Daily.pine with the "SPY SMA50 rising" filter.
 */
@Component
public class Pkj025Strategy implements TradingStrategy {

    public static final String MISSING_CANDLE = "MISSING_CANDLE";
    public static final String INSUFFICIENT_HISTORY = "INSUFFICIENT_HISTORY";
    public static final String BENCHMARK_MISSING = "BENCHMARK_MISSING";
    public static final String EXIT_CLOSE_ABOVE_SMA = "CLOSE_ABOVE_SMA5";
    public static final String EXIT_MAX_HOLD = "MAX_HOLD";

    private final Pkj025Properties props;

    public Pkj025Strategy(Pkj025Properties props) {
        this.props = props;
    }

    @Override
    public StrategyDescriptor descriptor() {
        Map<String, Object> config = new LinkedHashMap<>();
        config.put("entry", "close > SMA(" + props.getTrendSmaLength() + ") and RSI(" + props.getRsiLength()
                + ") < " + props.getRsiEntryBelow() + " and " + props.getBenchmarkSymbol() + " SMA("
                + props.getBenchmarkSmaLength() + ") > its value " + props.getBenchmarkSlopeLookback() + " sessions earlier");
        config.put("exit", "close > SMA(" + props.getExitSmaLength() + ") or " + props.getMaxHoldSessions() + " sessions held");
        config.put("execution", "next session open");
        config.put("positionPctOfEquity", props.getPositionPctOfEquity());
        config.put("maxOpenPositions", props.getMaxOpenPositions());
        config.put("onePositionPerSymbol", true);
        config.put("atrStop", "off (not available in this build)");
        config.put("excludedSymbols", props.getExcludedSymbols().size() + " energy names");
        config.put("initialEquity", props.getInitialEquity());
        return new StrategyDescriptor(
                StrategyIds.PKJ_025,
                "PKJ-025 Daily RSI-2 dip in an uptrend (SPY SMA50 rising)",
                "DAILY_SWING",
                "1D",
                "Evaluated on completed daily candles after the close; orders fill at the next session open (simulator)",
                "Long-only daily mean reversion. Research: untouched 2005-2021 PF 1.64; 15 new symbols PF 1.15.",
                "strategy_position",
                config,
                List.of("Simulator only in this build.", "Optional ATR stop is not implemented (default off)."));
    }

    public record EntryEvaluation(boolean entry, String status, double close, double smaTrend, double rsi,
                                  double smaExit, Boolean benchmarkRising) {
    }

    public record ExitEvaluation(boolean exit, String status, String reason, double close, double smaExit,
                                 int sessionsHeld) {
    }

    public record BenchmarkEvaluation(String status, Boolean rising, double sma, double smaLookback) {
    }

    /** Benchmark filter on the signal session. The benchmark candle for that session must exist. */
    public BenchmarkEvaluation evaluateBenchmark(List<DailyBar> benchmarkBars, LocalDate session) {
        if (benchmarkBars == null || benchmarkBars.isEmpty()
                || !benchmarkBars.get(benchmarkBars.size() - 1).date().equals(session)) {
            return new BenchmarkEvaluation(BENCHMARK_MISSING, null, Double.NaN, Double.NaN);
        }
        int len = props.getBenchmarkSmaLength();
        int lb = props.getBenchmarkSlopeLookback();
        if (benchmarkBars.size() < len + lb) {
            return new BenchmarkEvaluation(INSUFFICIENT_HISTORY, null, Double.NaN, Double.NaN);
        }
        double[] closes = closes(benchmarkBars);
        double[] sma = Pkj025Indicators.sma(closes, len);
        int last = closes.length - 1;
        return new BenchmarkEvaluation("OK", sma[last] > sma[last - lb], sma[last], sma[last - lb]);
    }

    /** Entry rule on {@code bars} ending at {@code session}; the benchmark is evaluated separately. */
    public EntryEvaluation evaluateEntry(List<DailyBar> bars, LocalDate session, BenchmarkEvaluation benchmark) {
        if (bars == null || bars.isEmpty() || !bars.get(bars.size() - 1).date().equals(session)) {
            return new EntryEvaluation(false, MISSING_CANDLE, Double.NaN, Double.NaN, Double.NaN, Double.NaN, null);
        }
        if (bars.size() < Math.max(props.getTrendSmaLength(), props.getRsiLength() + 1)) {
            return new EntryEvaluation(false, INSUFFICIENT_HISTORY, Double.NaN, Double.NaN, Double.NaN, Double.NaN, null);
        }
        double[] closes = closes(bars);
        int last = closes.length - 1;
        double smaTrend = Pkj025Indicators.sma(closes, props.getTrendSmaLength())[last];
        double smaExit = Pkj025Indicators.sma(closes, props.getExitSmaLength())[last];
        double rsi = Pkj025Indicators.rsi(closes, props.getRsiLength())[last];
        double close = closes[last];
        if (benchmark == null || !"OK".equals(benchmark.status())) {
            return new EntryEvaluation(false, benchmark == null ? BENCHMARK_MISSING : benchmark.status(),
                    close, smaTrend, rsi, smaExit, null);
        }
        boolean entry = close > smaTrend && rsi < props.getRsiEntryBelow() && Boolean.TRUE.equals(benchmark.rising());
        return new EntryEvaluation(entry, "OK", close, smaTrend, rsi, smaExit, benchmark.rising());
    }

    /** Exit rule. Sessions held counts the entry session as 1, like Pine's bar_index - entry_bar_index + 1. */
    public ExitEvaluation evaluateExit(List<DailyBar> bars, LocalDate entryDate, LocalDate session) {
        if (bars == null || bars.isEmpty() || !bars.get(bars.size() - 1).date().equals(session)) {
            return new ExitEvaluation(false, MISSING_CANDLE, null, Double.NaN, Double.NaN, 0);
        }
        int held = 0;
        for (DailyBar b : bars) {
            if (!b.date().isBefore(entryDate) && !b.date().isAfter(session)) {
                held++;
            }
        }
        double[] closes = closes(bars);
        int last = closes.length - 1;
        if (closes.length < props.getExitSmaLength()) {
            boolean maxHold = held >= props.getMaxHoldSessions();
            return new ExitEvaluation(maxHold, INSUFFICIENT_HISTORY, maxHold ? EXIT_MAX_HOLD : null,
                    closes[last], Double.NaN, held);
        }
        double smaExit = Pkj025Indicators.sma(closes, props.getExitSmaLength())[last];
        if (closes[last] > smaExit) {
            return new ExitEvaluation(true, "OK", EXIT_CLOSE_ABOVE_SMA, closes[last], smaExit, held);
        }
        if (held >= props.getMaxHoldSessions()) {
            return new ExitEvaluation(true, "OK", EXIT_MAX_HOLD, closes[last], smaExit, held);
        }
        return new ExitEvaluation(false, "OK", null, closes[last], smaExit, held);
    }

    public record SimTrade(LocalDate entrySignalDate, LocalDate entryDate, LocalDate exitSignalDate,
                           LocalDate exitDate, String exitReason) {
    }

    /**
     * Single-symbol walk-forward with Pine order semantics (used to cross-check against the reference):
     * pending orders fill at the bar open, then the close is evaluated; entries only while flat.
     */
    public List<SimTrade> simulateSingleSymbol(List<DailyBar> bars, List<DailyBar> benchmarkBars) {
        Map<LocalDate, Integer> benchIndex = new HashMap<>();
        for (int i = 0; i < benchmarkBars.size(); i++) {
            benchIndex.put(benchmarkBars.get(i).date(), i);
        }
        List<SimTrade> trades = new ArrayList<>();
        boolean inPosition = false;
        boolean pendingEntry = false;
        boolean pendingExit = false;
        LocalDate entrySignal = null;
        LocalDate entryDate = null;
        LocalDate exitSignal = null;
        String exitReason = null;
        for (int i = 0; i < bars.size(); i++) {
            DailyBar bar = bars.get(i);
            if (pendingExit) {
                trades.add(new SimTrade(entrySignal, entryDate, exitSignal, bar.date(), exitReason));
                inPosition = false;
                pendingExit = false;
            }
            if (pendingEntry) {
                inPosition = true;
                pendingEntry = false;
                entryDate = bar.date();
            }
            List<DailyBar> prefix = bars.subList(0, i + 1);
            if (inPosition) {
                ExitEvaluation ex = evaluateExit(prefix, entryDate, bar.date());
                if (ex.exit()) {
                    pendingExit = true;
                    exitSignal = bar.date();
                    exitReason = ex.reason();
                }
            } else {
                Integer bi = benchIndex.get(bar.date());
                List<DailyBar> benchPrefix = bi == null ? List.of() : benchmarkBars.subList(0, bi + 1);
                EntryEvaluation en = evaluateEntry(prefix, bar.date(), evaluateBenchmark(benchPrefix, bar.date()));
                if (en.entry()) {
                    pendingEntry = true;
                    entrySignal = bar.date();
                }
            }
        }
        if (inPosition) {
            trades.add(new SimTrade(entrySignal, entryDate, pendingExit ? exitSignal : null, null,
                    pendingExit ? exitReason : "OPEN"));
        }
        return trades;
    }

    private static double[] closes(List<DailyBar> bars) {
        double[] c = new double[bars.size()];
        for (int i = 0; i < c.length; i++) {
            c[i] = bars.get(i).close();
        }
        return c;
    }
}