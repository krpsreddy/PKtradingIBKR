package com.tradingbot.ibkr;

import com.ib.client.Bar;
import com.tradingbot.candle.CandleWriteService;
import com.tradingbot.config.TradingProperties;
import com.tradingbot.models.Candle;
import com.tradingbot.recovery.RecoveryFixtures;
import com.tradingbot.repository.CandleRepository;
import com.tradingbot.scanner.rvol.IntradaySessionBars;
import com.tradingbot.services.SessionStatus;
import com.tradingbot.services.TradingPipelineService;
import com.tradingbot.symbol.SymbolContextRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.data.jpa.repository.Query;

import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

/**
 * Historical 5-minute recovery against an in-memory candle table. No broker socket and no database.
 */
class HistoricalCandleRecoveryTest {

    @Test
    void oneMissingCandle_isTheOnlyInsert() {
        Harness h = new Harness();
        List<LocalTime> slots = RecoveryFixtures.slots(RecoveryFixtures.NORMAL);
        LocalTime missing = LocalTime.of(11, 15);
        seed(h, RecoveryFixtures.NORMAL, slots, Set.of(missing));
        int saved = h.recover("aapl", bars(RecoveryFixtures.NORMAL, slots, t -> true));
        assertEquals(1, saved);
        assertNotNull(h.table.get("AAPL", LocalDateTime.of(RecoveryFixtures.NORMAL, missing)));
        assertEquals(slots.size(), count("AAPL", h));
        assertClose(h, LocalTime.of(9, 30), closePrice(slots, LocalTime.of(9, 30)));
    }

    @Test
    void consecutiveMissingCandles_areInsertedTogether() {
        Harness h = new Harness();
        List<LocalTime> slots = RecoveryFixtures.slots(RecoveryFixtures.NORMAL);
        Set<LocalTime> missing = Set.of(
                LocalTime.of(10, 0), LocalTime.of(10, 5), LocalTime.of(10, 10), LocalTime.of(10, 15));
        seed(h, RecoveryFixtures.NORMAL, slots, missing);
        int saved = h.recover("AAPL", bars(RecoveryFixtures.NORMAL, slots, t -> true));
        assertEquals(missing.size(), saved);
        for (LocalTime t : missing) {
            assertNotNull(h.table.get("AAPL", LocalDateTime.of(RecoveryFixtures.NORMAL, t)), t.toString());
        }
        assertEquals(slots.size(), count("AAPL", h));
    }

    @Test
    void openingMiddleAndClosingGaps_recoverWithoutTouchingNeighbors() {
        Harness h = new Harness();
        List<LocalTime> slots = RecoveryFixtures.slots(RecoveryFixtures.NORMAL);
        LocalTime open = slots.get(0);
        LocalTime middle = LocalTime.of(12, 0);
        LocalTime close = slots.get(slots.size() - 1);
        assertEquals(LocalTime.of(9, 30), open);
        assertEquals(LocalTime.of(15, 55), close);
        seed(h, RecoveryFixtures.NORMAL, slots, Set.of(open, middle, close));
        BigDecimal neighbor = h.table.get("AAPL", LocalDateTime.of(RecoveryFixtures.NORMAL, LocalTime.of(9, 35))).getClose();
        int saved = h.recover("AAPL", bars(RecoveryFixtures.NORMAL, slots, t -> true));
        assertEquals(3, saved);
        assertNotNull(h.table.get("AAPL", LocalDateTime.of(RecoveryFixtures.NORMAL, open)));
        assertNotNull(h.table.get("AAPL", LocalDateTime.of(RecoveryFixtures.NORMAL, middle)));
        assertNotNull(h.table.get("AAPL", LocalDateTime.of(RecoveryFixtures.NORMAL, close)));
        assertEquals(0, neighbor.compareTo(
                h.table.get("AAPL", LocalDateTime.of(RecoveryFixtures.NORMAL, LocalTime.of(9, 35))).getClose()));
    }

    @Test
    void entireSession_insertsEachSlotOnce() {
        Harness h = new Harness();
        List<LocalTime> slots = RecoveryFixtures.slots(RecoveryFixtures.NORMAL);
        assertEquals(78, slots.size());
        int saved = h.recover("AAPL", bars(RecoveryFixtures.NORMAL, slots, t -> true));
        assertEquals(78, saved);
        assertEquals(78, count("AAPL", h));
        assertEquals(0, h.recover("AAPL", bars(RecoveryFixtures.NORMAL, slots, t -> true)));
        assertEquals(78, count("AAPL", h));
    }

    @Test
    void duplicateTimestamps_collapseToOneRow_firstValuesWin() {
        Harness h = new Harness();
        LocalTime slot = LocalTime.of(10, 30);
        Bar first = RecoveryFixtures.ibBar(RecoveryFixtures.NORMAL, slot, 10);
        Bar conflict = RecoveryFixtures.ibBar(RecoveryFixtures.NORMAL, slot, 99);
        int saved = h.recover("AAPL", List.of(first, conflict));
        assertEquals(1, saved);
        assertEquals(1, count("AAPL", h));
        assertEquals(0, BigDecimal.valueOf(10).compareTo(
                h.table.get("AAPL", LocalDateTime.of(RecoveryFixtures.NORMAL, slot)).getClose()));
    }

    @Test
    void existingValidCandle_isNotOverwritten_andNotMixedWithHistoricalValues() {
        Harness h = new Harness();
        LocalDateTime open = LocalDateTime.of(RecoveryFixtures.NORMAL, LocalTime.of(10, 0));
        h.table.putExisting(Candle.builder()
                .symbol("AAPL").timeframe("5MIN")
                .open(BigDecimal.valueOf(1)).high(BigDecimal.valueOf(2))
                .low(BigDecimal.valueOf(0.5)).close(BigDecimal.valueOf(1.5))
                .volume(50L).openTime(open).closeTime(open.plusMinutes(5))
                .build());
        int saved = h.recover("AAPL", List.of(RecoveryFixtures.ibBar(RecoveryFixtures.NORMAL, LocalTime.of(10, 0), 40)));
        assertEquals(0, saved);
        Candle kept = h.table.get("AAPL", open);
        assertEquals(0, BigDecimal.valueOf(1).compareTo(kept.getOpen()));
        assertEquals(0, BigDecimal.valueOf(2).compareTo(kept.getHigh()));
        assertEquals(0, BigDecimal.valueOf(0.5).compareTo(kept.getLow()));
        assertEquals(0, BigDecimal.valueOf(1.5).compareTo(kept.getClose()));
        assertEquals(50L, kept.getVolume());
        assertEquals(1, count("AAPL", h));
    }

    @Test
    void partialApiResponse_doesNotInventTheMissingSlots() {
        Harness h = new Harness();
        List<Bar> partial = List.of(
                RecoveryFixtures.ibBar(RecoveryFixtures.NORMAL, LocalTime.of(9, 30), 10),
                RecoveryFixtures.ibBar(RecoveryFixtures.NORMAL, LocalTime.of(9, 35), 11));
        assertEquals(2, h.recover("AAPL", partial));
        assertNull(h.table.get("AAPL", LocalDateTime.of(RecoveryFixtures.NORMAL, LocalTime.of(9, 40))));
        IntradaySessionBars view = view(h, "AAPL", RecoveryFixtures.NORMAL);
        assertNull(view.officialSessionClose());
        assertNotEquals(SessionStatus.COMPLETE, view.sessionStatus());
    }

    @Test
    void databaseFailureMidBatch_keepsBarsAlreadyInserted() {
        Harness h = new Harness();
        h.table.failInsertAt = LocalDateTime.of(RecoveryFixtures.NORMAL, LocalTime.of(9, 40));
        List<Bar> bars = List.of(
                RecoveryFixtures.ibBar(RecoveryFixtures.NORMAL, LocalTime.of(9, 30), 10),
                RecoveryFixtures.ibBar(RecoveryFixtures.NORMAL, LocalTime.of(9, 35), 11),
                RecoveryFixtures.ibBar(RecoveryFixtures.NORMAL, LocalTime.of(9, 40), 12),
                RecoveryFixtures.ibBar(RecoveryFixtures.NORMAL, LocalTime.of(9, 45), 13));
        assertThrows(DataAccessResourceFailureException.class, () -> h.recover("AAPL", bars));
        assertNotNull(h.table.get("AAPL", LocalDateTime.of(RecoveryFixtures.NORMAL, LocalTime.of(9, 30))));
        assertNotNull(h.table.get("AAPL", LocalDateTime.of(RecoveryFixtures.NORMAL, LocalTime.of(9, 35))));
        assertNull(h.table.get("AAPL", LocalDateTime.of(RecoveryFixtures.NORMAL, LocalTime.of(9, 40))));
        assertNull(h.table.get("AAPL", LocalDateTime.of(RecoveryFixtures.NORMAL, LocalTime.of(9, 45))));
        assertEquals(0, BigDecimal.valueOf(10).compareTo(
                h.table.get("AAPL", LocalDateTime.of(RecoveryFixtures.NORMAL, LocalTime.of(9, 30))).getClose()));
    }

    @Test
    void retryAfterPartialCompletion_insertsOnlyWhatIsStillMissing() {
        Harness h = new Harness();
        h.table.failInsertAt = LocalDateTime.of(RecoveryFixtures.NORMAL, LocalTime.of(9, 40));
        List<Bar> bars = List.of(
                RecoveryFixtures.ibBar(RecoveryFixtures.NORMAL, LocalTime.of(9, 30), 10),
                RecoveryFixtures.ibBar(RecoveryFixtures.NORMAL, LocalTime.of(9, 35), 11),
                RecoveryFixtures.ibBar(RecoveryFixtures.NORMAL, LocalTime.of(9, 40), 12));
        assertThrows(DataAccessResourceFailureException.class, () -> h.recover("AAPL", bars));
        h.table.failInsertAt = null;
        int saved = h.recover("AAPL", List.of(
                RecoveryFixtures.ibBar(RecoveryFixtures.NORMAL, LocalTime.of(9, 30), 90),
                RecoveryFixtures.ibBar(RecoveryFixtures.NORMAL, LocalTime.of(9, 35), 91),
                RecoveryFixtures.ibBar(RecoveryFixtures.NORMAL, LocalTime.of(9, 40), 12)));
        assertEquals(1, saved);
        assertEquals(0, BigDecimal.valueOf(10).compareTo(
                h.table.get("AAPL", LocalDateTime.of(RecoveryFixtures.NORMAL, LocalTime.of(9, 30))).getClose()));
        assertEquals(0, BigDecimal.valueOf(12).compareTo(
                h.table.get("AAPL", LocalDateTime.of(RecoveryFixtures.NORMAL, LocalTime.of(9, 40))).getClose()));
        assertEquals(3, count("AAPL", h));
    }

    @Test
    void failedRequest_doesNotDropASymbolAlreadyRecovered() {
        Harness h = new Harness();
        assertEquals(1, h.recover("AAPL", List.of(RecoveryFixtures.ibBar(RecoveryFixtures.NORMAL, LocalTime.of(10, 0), 15))));
        var job = h.service.startRecovery("MSFT", 30, n -> { }).orElseThrow();
        h.service.onHistoricalBar(job.reqId(), RecoveryFixtures.ibBar(RecoveryFixtures.NORMAL, LocalTime.of(10, 0), 8));
        h.service.onHistoricalFailed(job.reqId());
        assertEquals(1, count("AAPL", h));
        assertEquals(0, count("MSFT", h));
        assertEquals(0, BigDecimal.valueOf(15).compareTo(
                h.table.get("AAPL", LocalDateTime.of(RecoveryFixtures.NORMAL, LocalTime.of(10, 0))).getClose()));
    }

    @Test
    void emptyResponse_savesNothing_andDoesNotMarkTheSymbolLoaded() {
        Harness h = new Harness();
        assertEquals(0, h.recover("AAPL", List.of()));
        assertEquals(0, count("AAPL", h));
        assertFalse(h.registry.getOrCreate("AAPL").isHistoricalLoaded());
    }

    @Test
    void unparseableOrBlankTimestamp_isNotStoredAsTheLiveClock() {
        Harness h = new Harness();
        Bar blank = new Bar("   ", 1, 1, 1, 1, com.ib.client.Decimal.get(1), 1, com.ib.client.Decimal.get(1));
        Bar garbage = new Bar("not-a-timestamp", 2, 2, 2, 2, com.ib.client.Decimal.get(1), 1, com.ib.client.Decimal.get(1));
        assertEquals(0, h.recover("AAPL", List.of(blank, garbage)));
        assertEquals(0, h.table.rows.size());
        assertTrue(h.table.rows.keySet().stream().noneMatch(k -> k.contains(LocalDate.now().toString())
                || k.contains(java.time.LocalDate.now(RecoveryFixtures.NY).toString())));
    }

    @Test
    void recoveryDropsBarsThatAreNotNyseSessionSlots() {
        Harness h = new Harness();
        List<Bar> bars = List.of(
                RecoveryFixtures.ibBar(RecoveryFixtures.HOLIDAY, LocalTime.of(10, 0), 1),
                RecoveryFixtures.ibBar(LocalDate.of(2026, 11, 28), LocalTime.of(10, 0), 2),
                RecoveryFixtures.ibBar(RecoveryFixtures.NORMAL, LocalTime.of(8, 0), 3),
                RecoveryFixtures.ibBar(RecoveryFixtures.NORMAL, LocalTime.of(9, 25), 4),
                RecoveryFixtures.ibBar(RecoveryFixtures.NORMAL, LocalTime.of(9, 32), 5),
                RecoveryFixtures.ibBar(RecoveryFixtures.NORMAL, LocalTime.of(16, 0), 6),
                RecoveryFixtures.ibBar(RecoveryFixtures.EARLY, LocalTime.of(13, 0), 7),
                RecoveryFixtures.ibBar(RecoveryFixtures.NORMAL, LocalTime.of(9, 30), 8),
                RecoveryFixtures.ibBar(RecoveryFixtures.EARLY, LocalTime.of(12, 55), 9));
        assertEquals(2, h.recover("AAPL", bars));
        assertNotNull(h.table.get("AAPL", LocalDateTime.of(RecoveryFixtures.NORMAL, LocalTime.of(9, 30))));
        assertNotNull(h.table.get("AAPL", LocalDateTime.of(RecoveryFixtures.EARLY, LocalTime.of(12, 55))));
        assertEquals(2, h.table.rows.size());
    }

    @Test
    void recoveryAcceptsOpenAndCloseOnDstMondays() {
        Harness h = new Harness();
        int saved = h.recover("SPY", List.of(
                RecoveryFixtures.ibBar(RecoveryFixtures.SPRING, LocalTime.of(9, 30), 10),
                RecoveryFixtures.ibBar(RecoveryFixtures.SPRING, LocalTime.of(15, 55), 11),
                RecoveryFixtures.ibBar(RecoveryFixtures.FALL, LocalTime.of(9, 30), 12),
                RecoveryFixtures.ibBar(RecoveryFixtures.FALL, LocalTime.of(15, 55), 13)));
        assertEquals(4, saved);
        assertEquals(78, RecoveryFixtures.slots(RecoveryFixtures.SPRING).size());
        assertEquals(78, RecoveryFixtures.slots(RecoveryFixtures.FALL).size());
    }

    @Test
    void batchPreload_stillStoresAnOffSessionBar() {
        Harness h = new Harness();
        assertTrue(h.service.startBatch(List.of("AAPL"), () -> { }));
        HistoricalDataService.HistoricalPreloadJob job = h.service.pollNextJob().orElseThrow();
        h.service.onHistoricalBar(job.reqId(), RecoveryFixtures.ibBar(RecoveryFixtures.NORMAL, LocalTime.of(8, 0), 4));
        h.service.onHistoricalDataEnd(job.reqId());
        assertEquals(1, h.table.rows.size());
    }

    @Test
    void missingCloseBar_staysNullUntilThatBarIsRecovered_andRetryDoesNotReplaceIt() {
        Harness h = new Harness();
        List<LocalTime> slots = RecoveryFixtures.slots(RecoveryFixtures.NORMAL);
        LocalTime closeSlot = LocalTime.of(15, 55);
        seed(h, RecoveryFixtures.NORMAL, slots, Set.of(closeSlot));
        IntradaySessionBars before = view(h, "AAPL", RecoveryFixtures.NORMAL);
        assertEquals(SessionStatus.COMPLETE, before.sessionStatus());
        assertTrue(before.session().missingFinalSlots().contains(closeSlot));
        assertNull(before.officialSessionClose());
        assertNotNull(before.lastClose());
        assertNotEquals(before.lastClose(), closePrice(slots, closeSlot));
        int saved = h.recover("AAPL", List.of(RecoveryFixtures.ibBar(RecoveryFixtures.NORMAL, closeSlot, closePrice(slots, closeSlot))));
        assertEquals(1, saved);
        IntradaySessionBars after = view(h, "AAPL", RecoveryFixtures.NORMAL);
        assertEquals(closePrice(slots, closeSlot), after.officialSessionClose(), 1e-9);
        assertEquals(after.lastClose(), after.officialSessionClose());
        assertEquals(0, h.recover("AAPL", List.of(RecoveryFixtures.ibBar(RecoveryFixtures.NORMAL, closeSlot, 999))));
        assertEquals(closePrice(slots, closeSlot), view(h, "AAPL", RecoveryFixtures.NORMAL).officialSessionClose(), 1e-9);
    }

    @Test
    void truncatedSession_isIncompleteUntilTheTailIsRecovered() {
        Harness h = new Harness();
        List<LocalTime> slots = RecoveryFixtures.slots(RecoveryFixtures.NORMAL);
        LocalTime lastKept = LocalTime.of(14, 0);
        seed(h, RecoveryFixtures.NORMAL, slots, slots.stream().filter(t -> t.isAfter(lastKept)).collect(java.util.stream.Collectors.toSet()));
        IntradaySessionBars before = view(h, "AAPL", RecoveryFixtures.NORMAL);
        assertEquals(SessionStatus.INCOMPLETE, before.sessionStatus());
        assertNotEquals(SessionStatus.COMPLETE, before.sessionStatus());
        assertNotEquals(SessionStatus.PARTIAL, before.sessionStatus());
        assertNull(before.officialSessionClose());
        assertEquals(closePrice(slots, lastKept), before.lastClose(), 1e-9);
        h.recover("AAPL", bars(RecoveryFixtures.NORMAL, slots, t -> t.isAfter(lastKept)));
        IntradaySessionBars after = view(h, "AAPL", RecoveryFixtures.NORMAL);
        assertEquals(SessionStatus.COMPLETE, after.sessionStatus());
        assertTrue(after.session().missingSlots().isEmpty());
        assertEquals(closePrice(slots, LocalTime.of(15, 55)), after.officialSessionClose(), 1e-9);
        assertEquals(closePrice(slots, lastKept),
                h.table.get("AAPL", LocalDateTime.of(RecoveryFixtures.NORMAL, lastKept)).getClose().doubleValue(), 1e-9);
    }

    @Test
    void interiorGap_isPartial_andFillingItDoesNotRewriteTheClose() {
        Harness h = new Harness();
        List<LocalTime> slots = RecoveryFixtures.slots(RecoveryFixtures.NORMAL);
        LocalTime hole = LocalTime.of(11, 0);
        seed(h, RecoveryFixtures.NORMAL, slots, Set.of(hole));
        IntradaySessionBars before = view(h, "AAPL", RecoveryFixtures.NORMAL);
        assertEquals(SessionStatus.PARTIAL, before.sessionStatus());
        assertNotEquals(SessionStatus.COMPLETE, before.sessionStatus());
        double official = before.officialSessionClose();
        h.recover("AAPL", List.of(RecoveryFixtures.ibBar(RecoveryFixtures.NORMAL, hole, closePrice(slots, hole))));
        IntradaySessionBars after = view(h, "AAPL", RecoveryFixtures.NORMAL);
        assertEquals(SessionStatus.COMPLETE, after.sessionStatus());
        assertEquals(official, after.officialSessionClose(), 1e-9);
    }

    @Test
    void restartLosesOnlyUnpersistedBars_retryFillsThoseSlots() {
        Harness first = new Harness();
        var job = first.service.startRecovery("AAPL", 30, n -> { }).orElseThrow();
        first.service.onHistoricalBar(job.reqId(), RecoveryFixtures.ibBar(RecoveryFixtures.NORMAL, LocalTime.of(9, 30), 10));
        first.service.onHistoricalDataEnd(job.reqId());
        Harness restarted = new Harness(first.table);
        assertEquals(1, count("AAPL", restarted));
        int saved = restarted.recover("AAPL", List.of(
                RecoveryFixtures.ibBar(RecoveryFixtures.NORMAL, LocalTime.of(9, 30), 99),
                RecoveryFixtures.ibBar(RecoveryFixtures.NORMAL, LocalTime.of(9, 35), 11)));
        assertEquals(1, saved);
        assertEquals(0, BigDecimal.valueOf(10).compareTo(
                restarted.table.get("AAPL", LocalDateTime.of(RecoveryFixtures.NORMAL, LocalTime.of(9, 30))).getClose()));
    }

    @Test
    void insertSql_doesNothingOnSymbolTimeframeOpenTimeConflict() throws Exception {
        Method m = CandleRepository.class.getDeclaredMethod(
                "insertIgnoreDuplicate",
                String.class, String.class,
                BigDecimal.class, BigDecimal.class, BigDecimal.class, BigDecimal.class,
                Long.class, LocalDateTime.class, LocalDateTime.class);
        String sql = m.getAnnotation(Query.class).value();
        assertTrue(sql.contains("ON CONFLICT (symbol, timeframe, open_time) DO NOTHING"), sql);
        UniqueConstraint[] unique = Candle.class.getAnnotation(Table.class).uniqueConstraints();
        assertArrayEquals(new String[]{"symbol", "timeframe", "open_time"}, unique[0].columnNames());
    }

    private static void seed(Harness h, LocalDate date, List<LocalTime> slots, Set<LocalTime> missing) {
        int i = 0;
        for (LocalTime t : slots) {
            if (!missing.contains(t)) {
                LocalDateTime open = LocalDateTime.of(date, t);
                double close = closePrice(slots, t);
                h.table.putExisting(Candle.builder()
                        .symbol("AAPL").timeframe("5MIN")
                        .open(BigDecimal.valueOf(close - 1)).high(BigDecimal.valueOf(close + 1))
                        .low(BigDecimal.valueOf(close - 2)).close(BigDecimal.valueOf(close))
                        .volume(1000L).openTime(open).closeTime(open.plusMinutes(5))
                        .build());
            }
            i++;
        }
        assertTrue(i > 0);
    }

    private static List<Bar> bars(LocalDate date, List<LocalTime> slots, java.util.function.Predicate<LocalTime> include) {
        List<Bar> bars = new ArrayList<>();
        for (LocalTime t : slots) {
            if (include.test(t)) {
                bars.add(RecoveryFixtures.ibBar(date, t, closePrice(slots, t)));
            }
        }
        return bars;
    }

    private static double closePrice(List<LocalTime> slots, LocalTime slot) {
        return 100 + slots.indexOf(slot);
    }

    private static void assertClose(Harness h, LocalTime slot, double expected) {
        assertEquals(0, BigDecimal.valueOf(expected).compareTo(
                h.table.get("AAPL", LocalDateTime.of(RecoveryFixtures.NORMAL, slot)).getClose()));
    }

    private static int count(String symbol, Harness h) {
        return (int) h.table.rows.values().stream().filter(c -> c.getSymbol().equals(symbol)).count();
    }

    private static IntradaySessionBars view(Harness h, String symbol, LocalDate session) {
        List<Candle> candles = h.table.rows.values().stream().filter(c -> c.getSymbol().equals(symbol)).toList();
        return IntradaySessionBars.from(symbol, candles, ZonedDateTime.of(session, LocalTime.of(18, 0), RecoveryFixtures.NY));
    }

    private static final class Harness {
        final RecoveryFixtures.InMemoryCandles table;
        final SymbolContextRegistry registry = new SymbolContextRegistry();
        final HistoricalDataService service;

        Harness() {
            this(new RecoveryFixtures.InMemoryCandles());
        }

        Harness(RecoveryFixtures.InMemoryCandles table) {
            this.table = table;
            this.service = new HistoricalDataService(
                    new CandleWriteService(table.repository()),
                    new TradingProperties(),
                    mock(TradingPipelineService.class),
                    registry);
        }

        int recover(String symbol, List<Bar> bars) {
            AtomicInteger saved = new AtomicInteger(-1);
            HistoricalDataService.HistoricalPreloadJob job = service.startRecovery(symbol, 30, saved::set).orElseThrow();
            for (Bar bar : bars) {
                service.onHistoricalBar(job.reqId(), bar);
            }
            service.onHistoricalDataEnd(job.reqId());
            return saved.get();
        }
    }
}
