package com.tradingbot.strategy.pkj025;

import com.tradingbot.strategy.daily.DailyBar;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class Pkj025StrategyTest {

    private final Pkj025Properties props = new Pkj025Properties();
    private final Pkj025Strategy strategy = new Pkj025Strategy(props);

    /** 220 rising bars then two sharp down days: close stays above SMA200 and RSI(2) collapses. */
    static List<DailyBar> uptrendWithDip(LocalDate start, int n) {
        List<DailyBar> bars = new ArrayList<>();
        double p = 100;
        for (int i = 0; i < n; i++) {
            p = i >= n - 2 ? p * 0.97 : p * 1.003;
            bars.add(new DailyBar(start.plusDays(i), p, p, p, p));
        }
        return bars;
    }

    static List<DailyBar> rising(LocalDate start, int n, double step) {
        List<DailyBar> bars = new ArrayList<>();
        double p = 100;
        for (int i = 0; i < n; i++) {
            p += step;
            bars.add(new DailyBar(start.plusDays(i), p, p, p, p));
        }
        return bars;
    }

    @Test
    void rsiMatchesPineWilderSeededWithSma() {
        double[] c = {10, 11, 10.5, 11.5, 11.0, 12.0};
        double[] r = Pkj025Indicators.rsi(c, 2);
        assertThat(Double.isNaN(r[1])).isTrue();
        // seed: up=(1+0)/2=0.5, down=(0+0.5)/2=0.25 -> 66.666..
        assertThat(r[2]).isCloseTo(66.6667, within(1e-3));
        // next: up=0.5*1+0.5*0.5=0.75, down=0.5*0+0.5*0.25=0.125 -> 85.714..
        assertThat(r[3]).isCloseTo(85.7143, within(1e-3));
        assertThat(Pkj025Indicators.sma(c, 3)[2]).isCloseTo(10.5, within(1e-9));
        assertThat(Pkj025Indicators.rsi(new double[]{1, 2, 3, 4}, 2)[3]).isEqualTo(100.0);
        assertThat(Pkj025Indicators.rsi(new double[]{4, 3, 2, 1}, 2)[3]).isEqualTo(0.0);
    }

    @Test
    void entryWhenUptrendDipAndBenchmarkRising() {
        LocalDate start = LocalDate.of(2025, 1, 1);
        List<DailyBar> bars = uptrendWithDip(start, 230);
        LocalDate session = bars.get(bars.size() - 1).date();
        List<DailyBar> spy = rising(start, 230, 0.5);
        Pkj025Strategy.BenchmarkEvaluation bench = strategy.evaluateBenchmark(spy, session);
        assertThat(bench.status()).isEqualTo("OK");
        assertThat(bench.rising()).isTrue();
        Pkj025Strategy.EntryEvaluation e = strategy.evaluateEntry(bars, session, bench);
        assertThat(e.entry()).isTrue();
        assertThat(e.rsi()).isLessThan(15.0);
        assertThat(e.close()).isGreaterThan(e.smaTrend());
    }

    @Test
    void noEntryWhenBenchmarkFallingOrMissing() {
        LocalDate start = LocalDate.of(2025, 1, 1);
        List<DailyBar> bars = uptrendWithDip(start, 230);
        LocalDate session = bars.get(bars.size() - 1).date();
        Pkj025Strategy.BenchmarkEvaluation falling = strategy.evaluateBenchmark(rising(start, 230, -0.2), session);
        assertThat(falling.rising()).isFalse();
        assertThat(strategy.evaluateEntry(bars, session, falling).entry()).isFalse();
        List<DailyBar> spyMissingToday = rising(start, 229, 0.5);
        Pkj025Strategy.BenchmarkEvaluation missing = strategy.evaluateBenchmark(spyMissingToday, session);
        assertThat(missing.status()).isEqualTo(Pkj025Strategy.BENCHMARK_MISSING);
        Pkj025Strategy.EntryEvaluation e = strategy.evaluateEntry(bars, session, missing);
        assertThat(e.entry()).isFalse();
        assertThat(e.status()).isEqualTo(Pkj025Strategy.BENCHMARK_MISSING);
    }

    @Test
    void noEntryBelowTrendOrRsiNotLowOrShortHistory() {
        LocalDate start = LocalDate.of(2025, 1, 1);
        List<DailyBar> spy = rising(start, 400, 0.5);
        List<DailyBar> up = rising(start, 230, 0.4); // RSI 100, no dip
        LocalDate s = up.get(229).date();
        assertThat(strategy.evaluateEntry(up, s, strategy.evaluateBenchmark(spy.subList(0, 230), s)).entry()).isFalse();
        List<DailyBar> shortHist = uptrendWithDip(start, 150);
        LocalDate s2 = shortHist.get(149).date();
        assertThat(strategy.evaluateEntry(shortHist, s2, strategy.evaluateBenchmark(spy.subList(0, 150), s2)).status())
                .isEqualTo(Pkj025Strategy.INSUFFICIENT_HISTORY);
        List<DailyBar> down = rising(start, 230, -0.2);
        LocalDate s3 = down.get(229).date();
        assertThat(strategy.evaluateEntry(down, s3, strategy.evaluateBenchmark(spy.subList(0, 230), s3)).entry()).isFalse();
    }

    @Test
    void missingCandleOnSessionIsNeverInvented() {
        LocalDate start = LocalDate.of(2025, 1, 1);
        List<DailyBar> bars = uptrendWithDip(start, 230);
        LocalDate dayAfter = bars.get(229).date().plusDays(1);
        Pkj025Strategy.EntryEvaluation e = strategy.evaluateEntry(bars, dayAfter,
                strategy.evaluateBenchmark(rising(start, 231, 0.5), dayAfter));
        assertThat(e.status()).isEqualTo(Pkj025Strategy.MISSING_CANDLE);
        assertThat(e.entry()).isFalse();
        assertThat(strategy.evaluateExit(bars, start, dayAfter).status()).isEqualTo(Pkj025Strategy.MISSING_CANDLE);
    }

    @Test
    void exitOnCloseAboveSma5() {
        LocalDate start = LocalDate.of(2025, 1, 1);
        List<DailyBar> bars = rising(start, 30, 0.5);
        Pkj025Strategy.ExitEvaluation x = strategy.evaluateExit(bars, bars.get(28).date(), bars.get(29).date());
        assertThat(x.exit()).isTrue();
        assertThat(x.reason()).isEqualTo(Pkj025Strategy.EXIT_CLOSE_ABOVE_SMA);
        assertThat(x.sessionsHeld()).isEqualTo(2);
    }

    @Test
    void exitAfterMaxHoldOnTenthSessionCountingEntrySession() {
        LocalDate start = LocalDate.of(2025, 1, 1);
        List<DailyBar> bars = rising(start, 40, -0.3); // falling: close never above SMA5
        LocalDate entry = bars.get(20).date();
        assertThat(strategy.evaluateExit(bars.subList(0, 29), entry, bars.get(28).date()).exit()).isFalse(); // held 9
        Pkj025Strategy.ExitEvaluation x = strategy.evaluateExit(bars.subList(0, 30), entry, bars.get(29).date());
        assertThat(x.sessionsHeld()).isEqualTo(10);
        assertThat(x.exit()).isTrue();
        assertThat(x.reason()).isEqualTo(Pkj025Strategy.EXIT_MAX_HOLD);
    }

    @Test
    void noLookahead_futureBarsDoNotChangePastEvaluation() {
        LocalDate start = LocalDate.of(2025, 1, 1);
        List<DailyBar> bars = uptrendWithDip(start, 230);
        List<DailyBar> extended = new ArrayList<>(bars);
        double p = bars.get(229).close();
        for (int i = 1; i <= 20; i++) {
            p *= 1.05;
            extended.add(new DailyBar(start.plusDays(229 + i), p, p, p, p));
        }
        List<DailyBar> spy = rising(start, 250, 0.5);
        LocalDate s = bars.get(229).date();
        Pkj025Strategy.EntryEvaluation a = strategy.evaluateEntry(bars, s, strategy.evaluateBenchmark(spy.subList(0, 230), s));
        Pkj025Strategy.EntryEvaluation b = strategy.evaluateEntry(Pkj025DailyService.upTo(extended, s), s,
                strategy.evaluateBenchmark(Pkj025DailyService.upTo(spy, s), s));
        assertThat(b).isEqualTo(a);
        // Passing bars that run past the session is refused rather than silently using future data.
        assertThat(strategy.evaluateEntry(extended, s, strategy.evaluateBenchmark(spy, s)).status())
                .isEqualTo(Pkj025Strategy.MISSING_CANDLE);
    }
}