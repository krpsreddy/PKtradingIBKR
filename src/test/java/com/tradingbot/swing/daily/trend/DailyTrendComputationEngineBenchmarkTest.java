package com.tradingbot.swing.daily.trend;

import com.tradingbot.swing.daily.DailyCandle;
import com.tradingbot.swing.storage.DailyCandleRepository;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

/**
 * Uses real IBKR daily bars (TRADES, RTH) downloaded 2026-12-04 19:39 ET:
 * SPY 501, QQQ 501 (2024-12-05..2026-12-04), CBRS 142 (2026-05-14..2026-12-04).
 */
class DailyTrendComputationEngineBenchmarkTest {

    static Map<String, List<DailyCandle>> bars;
    DailyTrendComputationEngine engine = new DailyTrendComputationEngine(
            mock(DailyCandleRepository.class), new DailyTrendScoreEngine(), new DailyRegimeClassifier());

    @BeforeAll
    static synchronized void load() throws Exception {
        if (bars != null) return;
        bars = new HashMap<>();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(
                DailyTrendComputationEngineBenchmarkTest.class.getResourceAsStream("/fixtures/ibkr_daily_spy_qqq_cbrs_20261204.csv"),
                StandardCharsets.UTF_8))) {
            r.readLine();
            String line;
            while ((line = r.readLine()) != null) {
                String[] f = line.split(",");
                bars.computeIfAbsent(f[0], k -> new ArrayList<>()).add(DailyCandle.builder()
                        .symbol(f[0]).date(LocalDate.parse(f[1]))
                        .open(new BigDecimal(f[2])).high(new BigDecimal(f[3])).low(new BigDecimal(f[4])).close(new BigDecimal(f[5]))
                        .volume(new BigDecimal(f[6]).longValue()).source("IBKR").build());
            }
        }
    }

    static List<DailyCandle> through(String sym, String lastDate) {
        LocalDate d = LocalDate.parse(lastDate);
        return bars.get(sym).stream().filter(c -> !c.getDate().isAfter(d)).collect(Collectors.toList());
    }

    /** Use QQQ's real bars as a stand-in "stock" so the symbol has 501 bars. */
    static List<DailyCandle> stock() {
        return bars.get("QQQ").stream().map(c -> DailyCandle.builder().symbol("TEST").date(c.getDate())
                .open(c.getOpen()).high(c.getHigh()).low(c.getLow()).close(c.getClose()).volume(c.getVolume()).build())
                .collect(Collectors.toList());
    }

    @Test
    void fixtureCounts() {
        assertEquals(501, bars.get("SPY").size());
        assertEquals(501, bars.get("QQQ").size());
        assertEquals(142, bars.get("CBRS").size());
    }

    @Test
    void cbrs_reportsInsufficientHistory_notFailedTrend() {
        DailyTrendMetrics m = engine.compute("CBRS", bars.get("CBRS"), bars.get("SPY"), bars.get("QQQ"));
        assertFalse(m.valid());
        assertEquals(DailyTrendMetrics.INSUFFICIENT_HISTORY, m.dataStatus());
        assertEquals(142, m.barCount());
        // stock-level metrics still computed
        assertTrue(m.stockMetricsAvailable());
        assertNotNull(m.ema20());
        assertNotNull(m.ema50());
        assertNotNull(m.atrPct());
        assertNotNull(m.regime());
        assertEquals(LocalDate.of(2026, 12, 4), m.asOfDate());
        // EMA200 and everything that needs it is unavailable, not zero
        assertNull(m.ema200());
        assertFalse(m.ema200Available());
        assertNull(m.emaAlignmentScore());
        assertNull(m.trendScore());
        // benchmarks are fresh, so RS is still available
        assertEquals(DailyTrendMetrics.OK, m.benchmarkStatus());
        assertNotNull(m.rsVsSpy());
        assertNotNull(m.rsScore());
        assertTrue(m.warnings().stream().anyMatch(w -> w.startsWith("INSUFFICIENT_HISTORY: 142/210")), m.warnings().toString());
        assertTrue(m.regimeSummary().contains("EMA200 unavailable"), m.regimeSummary());
    }

    @Test
    void cbrs_ema20AndEma50_matchIndependentCalculation() {
        List<DailyCandle> c = bars.get("CBRS");
        DailyTrendMetrics m = engine.compute("CBRS", c, bars.get("SPY"), bars.get("QQQ"));
        assertEquals(DailyBarMath.ema(DailyBarMath.toSeries(c), 20).doubleValue(), m.ema20().doubleValue(), 1e-9);
        assertEquals(DailyBarMath.ema(DailyBarMath.toSeries(c), 50).doubleValue(), m.ema50().doubleValue(), 1e-9);
    }

    @Test
    void under60Bars_noMetricsAtAll() {
        List<DailyCandle> c = bars.get("CBRS").subList(0, 59);
        DailyTrendMetrics m = engine.compute("CBRS", c, bars.get("SPY"), bars.get("QQQ"));
        assertFalse(m.valid());
        assertFalse(m.stockMetricsAvailable());
        assertNull(m.regime());
        assertNull(m.ema20());
        assertEquals(DailyTrendMetrics.INSUFFICIENT_HISTORY, m.historyStatus());
        assertEquals(59, m.barCount());
    }

    @Test
    void freshBenchmarks_valid_andRsUsesRealSpyReturn() {
        DailyTrendMetrics m = engine.compute("TEST", stock(), bars.get("SPY"), bars.get("QQQ"));
        assertTrue(m.valid());
        assertEquals(DailyTrendMetrics.OK, m.dataStatus());
        assertEquals(LocalDate.of(2026, 12, 4), m.asOfDate());
        assertNotNull(m.regime());
        // SPY 20-session return from real closes, must not be the old silent 0
        List<DailyCandle> spy = bars.get("SPY");
        BigDecimal start = spy.get(spy.size() - 21).getClose();
        BigDecimal end = spy.get(spy.size() - 1).getClose();
        double expected = end.subtract(start).doubleValue() / start.doubleValue();
        assertEquals(expected, m.spyReturn20d().doubleValue(), 1e-6);
        assertNotEquals(0.0, m.spyReturn20d().doubleValue());
        assertNotNull(m.trendScore());
        assertNotNull(m.ema200());
        assertTrue(m.warnings().isEmpty());
        assertFalse(m.regimeSummary().contains("|"));
    }

    @Test
    void staleSpyEndingMay29_isMarketDataUnavailable() {
        DailyTrendMetrics m = engine.compute("TEST", stock(), through("SPY", "2026-05-29"), bars.get("QQQ"));
        assertFalse(m.valid());
        assertEquals(DailyTrendMetrics.MARKET_DATA_UNAVAILABLE, m.dataStatus());
        assertTrue(m.regimeSummary().contains("SPY: last daily bar 2026-05-29 does not match symbol as-of 2026-12-04"),
                m.regimeSummary());
        // benchmark-dependent values are null, never 0/neutral
        assertEquals(DailyTrendMetrics.MARKET_DATA_UNAVAILABLE, m.benchmarkStatus());
        assertNull(m.rsVsSpy());
        assertNull(m.rsVsQqq());
        assertNull(m.spyReturn20d());
        assertNull(m.rsScore());
        assertNull(m.trendScore());
        // stock-level metrics are NOT blocked
        assertTrue(m.stockMetricsAvailable());
        assertEquals(DailyTrendMetrics.OK, m.historyStatus());
        assertNotNull(m.ema200());
        assertNotNull(m.emaAlignmentScore());
        assertNotNull(m.regime());
        assertTrue(m.warnings().stream().anyMatch(w -> w.startsWith("MARKET_DATA_UNAVAILABLE")), m.warnings().toString());
    }

    @Test
    void staleSpy_regimeIsSameStockLevelLabelAsRsNeutralPath_neverRsDriven() {
        // With RS unavailable the classifier receives null RS: RS-only branches (e.g. DISTRIBUTION) cannot fire.
        DailyTrendMetrics m = engine.compute("TEST", stock(), through("SPY", "2026-05-29"), bars.get("QQQ"));
        assertNotEquals(DailySwingRegime.DISTRIBUTION, m.regime());
    }

    @Test
    void missingQqq_isMarketDataUnavailable() {
        DailyTrendMetrics m = engine.compute("TEST", stock(), bars.get("SPY"), List.of());
        assertFalse(m.valid());
        assertEquals(DailyTrendMetrics.MARKET_DATA_UNAVAILABLE, m.dataStatus());
        assertTrue(m.regimeSummary().contains("QQQ: no daily bars"), m.regimeSummary());
        assertNull(m.rsVsQqq());
        assertNull(m.rsVsSpy());
        assertNull(m.rsScore());
        assertNotNull(m.ema20());
        assertNotNull(m.emaAlignmentScore());
    }

    @Test
    void symbolBehindBenchmarks_usesAlignedBenchmarkWindow() {
        // Stocks in the DB end 2026-11-27 while fresh SPY/QQQ end 2026-12-04: benchmarks are cut at the stock's as-of date.
        List<DailyCandle> s = stock().stream().filter(c -> !c.getDate().isAfter(LocalDate.of(2026, 11, 27))).collect(Collectors.toList());
        DailyTrendMetrics m = engine.compute("TEST", s, bars.get("SPY"), bars.get("QQQ"));
        assertTrue(m.valid());
        assertEquals(LocalDate.of(2026, 11, 27), m.asOfDate());
        List<DailyCandle> spy = through("SPY", "2026-11-27");
        double expected = (spy.get(spy.size() - 1).getClose().doubleValue() - spy.get(spy.size() - 21).getClose().doubleValue())
                / spy.get(spy.size() - 21).getClose().doubleValue();
        assertEquals(expected, m.spyReturn20d().doubleValue(), 1e-6);
    }

    @Test
    void benchmarkTooShort_isUnavailable() {
        List<DailyCandle> shortSpy = bars.get("SPY").subList(bars.get("SPY").size() - 10, bars.get("SPY").size());
        assertEquals("SPY: 10 daily bars (need 21)",
                DailyTrendComputationEngine.benchmarkIssue("SPY", shortSpy, LocalDate.of(2026, 12, 4)));
    }
}