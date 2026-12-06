package com.tradingbot.swing.loader;

import com.ib.client.Bar;
import com.ib.client.Contract;
import com.tradingbot.config.SwingDailyProperties;
import com.tradingbot.ibkr.HistoricalDataService;
import com.tradingbot.ibkr.IBKRClientService;
import com.tradingbot.recovery.RecoveryFixtures;
import com.tradingbot.services.NyseSessionCalendar;
import com.tradingbot.swing.daily.DailyCandle;
import com.tradingbot.swing.daily.DailyCandleSource;
import com.tradingbot.swing.daily.trend.DailyRegimeClassifier;
import com.tradingbot.swing.daily.trend.DailyTrendComputationEngine;
import com.tradingbot.swing.daily.trend.DailyTrendMetrics;
import com.tradingbot.swing.daily.trend.DailyTrendScoreEngine;
import com.tradingbot.swing.storage.DailyCandleRepository;
import com.tradingbot.swing.storage.DailyCandleStorageService;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.data.jpa.repository.Query;

import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Daily-bar recovery against an in-memory table and the existing trend engine.
 * No broker socket and no database.
 */
class DailyCandleRecoveryTest {

    private static final LocalDate WED = LocalDate.of(2026, 12, 2);
    private static final LocalDate THU = LocalDate.of(2026, 12, 3);
    private static final LocalDate FRI = LocalDate.of(2026, 12, 4);

    @Test
    void oneMissingSession_isTheOnlyInsert() {
        Harness h = new Harness();
        h.table.putExisting(day("AAPL", WED, 10));
        h.table.putExisting(day("AAPL", FRI, 12));
        int saved = h.load("AAPL", List.of(daily(WED, 90), daily(THU, 11), daily(FRI, 99)));
        assertEquals(1, saved);
        assertClose("AAPL", WED, 10, h);
        assertClose("AAPL", THU, 11, h);
        assertClose("AAPL", FRI, 12, h);
        verify(h.ibkr).requestDailyHistorical(anyInt(), any(), eq("1 Y"));
    }

    @Test
    void consecutiveMissingSessions_insertOnlyThoseDates() {
        Harness h = new Harness();
        h.table.putExisting(day("AAPL", WED, 10));
        int saved = h.load("AAPL", List.of(daily(WED, 90), daily(THU, 11), daily(FRI, 12)));
        assertEquals(2, saved);
        assertClose("AAPL", WED, 10, h);
        assertClose("AAPL", THU, 11, h);
        assertClose("AAPL", FRI, 12, h);
    }

    @Test
    void symbolsKeepIndependentEndDates() {
        Harness h = new Harness();
        h.table.putExisting(day("AAPL", FRI, 30));
        h.table.putExisting(day("MSFT", WED, 20));
        int saved = h.load("MSFT", List.of(daily(WED, 99), daily(THU, 21), daily(FRI, 22)));
        assertEquals(2, saved);
        assertClose("MSFT", WED, 20, h);
        assertClose("MSFT", THU, 21, h);
        assertClose("MSFT", FRI, 22, h);
        assertClose("AAPL", FRI, 30, h);
        assertNull(h.table.get("AAPL", THU));
    }

    @Test
    void duplicateSymbolDate_andConflictingReplay_doNotCreateOrOverwrite() {
        Harness h = new Harness();
        int saved = h.load("AAPL", List.of(daily(FRI, 10), daily(FRI, 77)));
        assertEquals(1, saved);
        assertEquals(1, h.table.rows.size());
        assertClose("AAPL", FRI, 10, h);
        LocalDateTime createdAt = h.table.get("AAPL", FRI).getCreatedAt();
        assertEquals(0, h.load("AAPL", List.of(daily(FRI, 88))));
        assertClose("AAPL", FRI, 10, h);
        assertEquals(createdAt, h.table.get("AAPL", FRI).getCreatedAt());
    }

    @Test
    void partialResponse_doesNotInventTheDatesTheBrokerLeftOut() {
        Harness h = new Harness();
        assertEquals(1, h.load("AAPL", List.of(daily(WED, 10))));
        assertNull(h.table.get("AAPL", THU));
        assertNull(h.table.get("AAPL", FRI));
        assertEquals(1, h.load("AAPL", List.of(daily(THU, 11))));
        assertClose("AAPL", WED, 10, h);
        assertClose("AAPL", THU, 11, h);
    }

    @Test
    void holidayAndWeekendBars_areNotStored_earlyCloseDayIs() {
        Harness h = new Harness();
        int saved = h.load("AAPL", List.of(
                daily(RecoveryFixtures.HOLIDAY, 1),
                daily(LocalDate.of(2026, 11, 28), 2),
                daily(LocalDate.of(2026, 11, 29), 3),
                daily(RecoveryFixtures.EARLY, 4)));
        assertEquals(1, saved);
        assertNull(h.table.get("AAPL", RecoveryFixtures.HOLIDAY));
        assertNull(h.table.get("AAPL", LocalDate.of(2026, 11, 28)));
        assertClose("AAPL", RecoveryFixtures.EARLY, 4, h);
        assertTrue(NyseSessionCalendar.isTradingDayDate(RecoveryFixtures.EARLY));
        assertFalse(NyseSessionCalendar.isTradingDayDate(RecoveryFixtures.HOLIDAY));
    }

    @Test
    void unparseableDailyTimestamp_isNotStoredAsToday() {
        assertNull(IbkrDailyHistoricalLoader.parseBarDate("not-a-date"));
        assertNull(IbkrDailyHistoricalLoader.parseBarDate(""));
        Harness h = new Harness();
        Bar garbage = new Bar("not-a-date", 5, 5, 5, 5, com.ib.client.Decimal.get(1), 1, com.ib.client.Decimal.get(5));
        assertEquals(0, h.load("AAPL", List.of(garbage)));
        assertTrue(h.table.rows.isEmpty());
    }

    @Test
    void emptyResponse_insertsNothing() {
        Harness h = new Harness();
        h.table.putExisting(day("AAPL", FRI, 10));
        assertEquals(0, h.load("AAPL", List.of()));
        assertEquals(1, h.table.rows.size());
        assertClose("AAPL", FRI, 10, h);
    }

    @Test
    void ibkrUnavailable_doesNotRequestAndDoesNotWrite() {
        Harness h = new Harness();
        when(h.ibkr.isConnected()).thenReturn(false);
        assertTrue(h.loader.startLoad("AAPL", n -> { }).isEmpty());
        verify(h.ibkr, never()).requestDailyHistorical(anyInt(), any(), anyString());
        assertTrue(h.table.rows.isEmpty());
    }

    @Test
    void databaseFailure_keepsThePreviouslyCommittedDay() {
        Harness h = new Harness();
        assertEquals(1, h.load("AAPL", List.of(daily(WED, 10))));
        h.table.failInsertOn = THU;
        assertThrows(DataAccessResourceFailureException.class,
                () -> h.load("AAPL", List.of(daily(WED, 90), daily(THU, 11), daily(FRI, 12))));
        assertClose("AAPL", WED, 10, h);
        assertNull(h.table.get("AAPL", THU));
    }

    @Test
    void retryAfterFailure_isIdempotentForDatesAlreadyStored() {
        // Thursday is committed by an earlier request. The next request fails on Friday.
        // saveAllIgnoreDuplicate is one Spring transaction in production, so this test does not
        // treat rows from the failed call as committed. The earlier Thursday row must remain.
        Harness h = new Harness();
        assertEquals(1, h.load("AAPL", List.of(daily(THU, 11))));
        h.table.failInsertOn = FRI;
        assertThrows(DataAccessResourceFailureException.class,
                () -> h.load("AAPL", List.of(daily(THU, 99), daily(FRI, 12))));
        h.table.failInsertOn = null;
        int saved = h.load("AAPL", List.of(daily(THU, 99), daily(FRI, 12)));
        assertEquals(1, saved);
        assertClose("AAPL", THU, 11, h);
        assertClose("AAPL", FRI, 12, h);
    }

    @Test
    void interruptedSecondSymbol_leavesTheFirstSymbolInPlace() {
        Harness h = new Harness();
        assertEquals(1, h.load("AAPL", List.of(daily(FRI, 10))));
        var job = h.loader.startLoad("MSFT", n -> { }).orElseThrow();
        h.loader.onHistoricalBar(job.reqId(), daily(FRI, 8));
        h.loader.onHistoricalFailed(job.reqId());
        assertClose("AAPL", FRI, 10, h);
        assertNull(h.table.get("MSFT", FRI));
    }

    @Test
    void restart_keepsCommittedRows_andRetryDoesNotRewriteThem() {
        Harness first = new Harness();
        assertEquals(1, first.load("AAPL", List.of(daily(FRI, 10))));
        Harness restarted = new Harness(first.table);
        assertEquals(0, restarted.load("AAPL", List.of(daily(FRI, 99))));
        assertEquals(1, restarted.load("AAPL", List.of(daily(THU, 11))));
        assertClose("AAPL", FRI, 10, restarted);
        assertClose("AAPL", THU, 11, restarted);
    }

    @Test
    void fewerThan60Bars_leavesEma20Ema50AndEma200Null() {
        DailyTrendComputationEngine engine = engine();
        for (int n : new int[]{0, 1, 19, 20, 50, 59}) {
            DailyTrendMetrics m = engine.compute("AAPL", RecoveryFixtures.tradingDays("AAPL", n, FRI), List.of(), List.of());
            assertEquals(DailyTrendMetrics.INSUFFICIENT_HISTORY, m.historyStatus(), "bars=" + n);
            assertFalse(m.valid(), "bars=" + n);
            assertFalse(m.stockMetricsAvailable(), "bars=" + n);
            assertNull(m.ema20(), "bars=" + n);
            assertNull(m.ema50(), "bars=" + n);
            assertNull(m.ema200(), "bars=" + n);
            assertNull(m.regime(), "bars=" + n);
            assertNull(m.trendScore(), "bars=" + n);
        }
    }

    @Test
    void sixtyThrough209Bars_computeEma20And50_andLeaveEma200Null() {
        DailyTrendComputationEngine engine = engine();
        List<DailyCandle> spy = RecoveryFixtures.tradingDays("SPY", 210, FRI);
        List<DailyCandle> qqq = RecoveryFixtures.tradingDays("QQQ", 210, FRI);
        for (int n : new int[]{60, 209}) {
            DailyTrendMetrics m = engine.compute("AAPL", RecoveryFixtures.tradingDays("AAPL", n, FRI), spy, qqq);
            assertNotNull(m.ema20(), "bars=" + n);
            assertNotNull(m.ema50(), "bars=" + n);
            assertNull(m.ema200(), "bars=" + n);
            assertFalse(m.ema200Available(), "bars=" + n);
            assertEquals(DailyTrendMetrics.INSUFFICIENT_HISTORY, m.historyStatus(), "bars=" + n);
            assertFalse(m.valid(), "bars=" + n);
            assertNull(m.trendScore(), "bars=" + n);
        }
    }

    @Test
    void twoHundredTenBars_withAlignedBenchmarks_publishEma200() {
        DailyTrendComputationEngine engine = engine();
        List<DailyCandle> stock = RecoveryFixtures.tradingDays("AAPL", 210, FRI);
        DailyTrendMetrics m = engine.compute("AAPL", stock,
                RecoveryFixtures.tradingDays("SPY", 210, FRI),
                RecoveryFixtures.tradingDays("QQQ", 210, FRI));
        assertNotNull(m.ema200());
        assertEquals(DailyTrendMetrics.OK, m.historyStatus());
        assertEquals(DailyTrendMetrics.OK, m.benchmarkStatus());
        assertTrue(m.valid());
    }

    @Test
    void benchmarkMissing_whileStockExists_isUnavailable_notANeutralScore() {
        DailyTrendComputationEngine engine = engine();
        List<DailyCandle> stock = RecoveryFixtures.tradingDays("AAPL", 210, FRI);
        List<DailyCandle> qqq = RecoveryFixtures.tradingDays("QQQ", 210, FRI);
        DailyTrendMetrics missingSpy = engine.compute("AAPL", stock, List.of(), qqq);
        assertTrue(missingSpy.stockMetricsAvailable());
        assertNotNull(missingSpy.ema20());
        assertNotNull(missingSpy.ema200());
        assertEquals(DailyTrendMetrics.MARKET_DATA_UNAVAILABLE, missingSpy.benchmarkStatus());
        assertFalse(missingSpy.valid());
        assertNull(missingSpy.rsVsSpy());
        assertNull(missingSpy.rsVsQqq());
        assertNull(missingSpy.rsScore());
        assertNull(missingSpy.trendScore());
        assertTrue(missingSpy.warnings().stream().anyMatch(w -> w.contains("SPY: no daily bars")), missingSpy.warnings().toString());
    }

    @Test
    void benchmarkEndingOnAnEarlierSession_isNotAligned() {
        DailyTrendComputationEngine engine = engine();
        List<DailyCandle> stock = RecoveryFixtures.tradingDays("AAPL", 210, FRI);
        List<DailyCandle> spy = RecoveryFixtures.tradingDays("SPY", 210, WED);
        List<DailyCandle> qqq = RecoveryFixtures.tradingDays("QQQ", 210, FRI);
        assertNotEquals(stock.get(stock.size() - 1).getDate(), spy.get(spy.size() - 1).getDate());
        DailyTrendMetrics m = engine.compute("AAPL", stock, spy, qqq);
        assertEquals(FRI, m.asOfDate());
        assertEquals(DailyTrendMetrics.MARKET_DATA_UNAVAILABLE, m.benchmarkStatus());
        assertNull(m.rsVsSpy());
        assertNull(m.trendScore());
        assertFalse(m.valid());
        assertTrue(m.warnings().stream().anyMatch(w -> w.contains("does not match symbol as-of")), m.warnings().toString());
    }

    @Test
    void dailyInsertSql_doesNothingOnSymbolDateConflict() throws Exception {
        Method m = DailyCandleRepository.class.getDeclaredMethod(
                "insertIgnoreDuplicate",
                String.class, LocalDate.class,
                BigDecimal.class, BigDecimal.class, BigDecimal.class, BigDecimal.class,
                Long.class, String.class, LocalDateTime.class);
        String sql = m.getAnnotation(Query.class).value();
        assertTrue(sql.contains("ON CONFLICT (symbol, \"date\") DO NOTHING"), sql);
        UniqueConstraint[] unique = DailyCandle.class.getAnnotation(Table.class).uniqueConstraints();
        assertArrayEquals(new String[]{"symbol", "date"}, unique[0].columnNames());
    }

    private static DailyTrendComputationEngine engine() {
        return new DailyTrendComputationEngine(
                mock(DailyCandleRepository.class), new DailyTrendScoreEngine(), new DailyRegimeClassifier());
    }

    private static DailyCandle day(String symbol, LocalDate date, double close) {
        BigDecimal px = BigDecimal.valueOf(close);
        return DailyCandle.builder()
                .symbol(symbol).date(date).open(px).high(px).low(px).close(px)
                .volume(1L).source(DailyCandleSource.IBKR.name())
                .createdAt(LocalDateTime.of(2026, 12, 1, 18, 0))
                .build();
    }

    private static Bar daily(LocalDate date, double close) {
        return RecoveryFixtures.dailyBar(date, close);
    }

    private static void assertClose(String symbol, LocalDate date, double expected, Harness h) {
        DailyCandle row = h.table.get(symbol, date);
        assertNotNull(row, symbol + " " + date);
        assertEquals(0, BigDecimal.valueOf(expected).compareTo(row.getClose()), symbol + " " + date);
    }

    private static final class Harness {
        final RecoveryFixtures.InMemoryDaily table;
        final IBKRClientService ibkr = mock(IBKRClientService.class);
        final IbkrDailyHistoricalLoader loader;

        Harness() {
            this(new RecoveryFixtures.InMemoryDaily());
        }

        Harness(RecoveryFixtures.InMemoryDaily table) {
            this.table = table;
            HistoricalDataService historical = mock(HistoricalDataService.class);
            when(historical.buildStockContract(anyString())).thenReturn(new Contract());
            when(ibkr.isConnected()).thenReturn(true);
            this.loader = new IbkrDailyHistoricalLoader(
                    new SwingDailyProperties(),
                    new DailyCandleStorageService(table.repository()),
                    historical,
                    ibkr);
        }

        int load(String symbol, List<Bar> bars) {
            AtomicInteger saved = new AtomicInteger(-1);
            IbkrDailyHistoricalLoader.DailyLoadJob job = loader.startLoad(symbol, saved::set).orElseThrow();
            for (Bar bar : bars) {
                loader.onHistoricalBar(job.reqId(), bar);
            }
            loader.onHistoricalDataEnd(job.reqId());
            return saved.get();
        }
    }
}
