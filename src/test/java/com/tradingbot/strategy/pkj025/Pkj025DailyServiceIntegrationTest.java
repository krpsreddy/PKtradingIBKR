package com.tradingbot.strategy.pkj025;

import com.tradingbot.config.PaperExecutionProperties;
import com.tradingbot.paper.BrokerOrderGate;
import com.tradingbot.repository.PaperExecutionRecordRepository;
import com.tradingbot.services.NyseSessionCalendar;
import com.tradingbot.strategy.IntradaySignalEngineStrategy;
import com.tradingbot.strategy.StrategyIds;
import com.tradingbot.strategy.StrategyRegistry;
import com.tradingbot.strategy.StrategySelectionRepository;
import com.tradingbot.strategy.StrategySelectionService;
import com.tradingbot.strategy.StrategySwitchListener;
import com.tradingbot.strategy.daily.DailyBar;
import com.tradingbot.strategy.daily.DailyOrderRouter;
import com.tradingbot.strategy.daily.DailyStrategyEnums.OrderSide;
import com.tradingbot.strategy.daily.DailyStrategyEnums.OrderStatus;
import com.tradingbot.strategy.daily.DailyStrategyEnums.PositionStatus;
import com.tradingbot.strategy.daily.DailyStrategyEnums.SignalType;
import com.tradingbot.strategy.daily.StrategyOrder;
import com.tradingbot.strategy.daily.StrategyOrderRepository;
import com.tradingbot.strategy.daily.StrategyPosition;
import com.tradingbot.strategy.daily.StrategyPositionRepository;
import com.tradingbot.strategy.daily.StrategyBenchmarkSessionRepository;
import com.tradingbot.strategy.daily.StrategyBlockedSetupRepository;
import com.tradingbot.strategy.daily.StrategyRunStateRepository;
import com.tradingbot.strategy.daily.StrategySignal;
import com.tradingbot.strategy.daily.StrategySignalRepository;
import com.tradingbot.swing.daily.DailyCandle;
import com.tradingbot.swing.storage.DailyCandleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.support.StaticListableBeanFactory;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * H2 integration test of the PKJ-025 daily pipeline over the reference fixture mapped onto real NYSE sessions.
 */
@DataJpaTest
class Pkj025DailyServiceIntegrationTest {

    static final ZoneId ET = ZoneId.of("America/New_York");

    @Autowired DailyCandleRepository candles;
    @Autowired StrategySignalRepository signals;
    @Autowired StrategyOrderRepository orders;
    @Autowired StrategyPositionRepository positions;
    @Autowired StrategyRunStateRepository runStates;
    @Autowired StrategyBenchmarkSessionRepository benchmarkSessions;
    @Autowired StrategyBlockedSetupRepository blockedSetupsRepo;
    @Autowired StrategySelectionRepository selectionRepo;
    @Autowired PaperExecutionRecordRepository intradayRecords;

    final NyseSessionCalendar calendar = new NyseSessionCalendar();
    Pkj025Properties props;
    Pkj025Strategy strategy;
    StrategySelectionService selection;
    BrokerOrderGate gate;
    PaperExecutionProperties paperProps;
    Map<String, List<DailyBar>> mapped;
    List<LocalDate> sessions;

    @BeforeEach
    void setUp() throws Exception {
        props = new Pkj025Properties();
        props.setUniverse(new ArrayList<>(List.of("AAA", "CCC")));
        strategy = new Pkj025Strategy(props);
        gate = mock(BrokerOrderGate.class);
        when(gate.activationDecision()).thenReturn(BrokerOrderGate.Decision.allow());
        paperProps = new PaperExecutionProperties();
        paperProps.setSimulatedFillsOnly(true);
        sessions = new ArrayList<>();
        LocalDate d = LocalDate.of(2025, 1, 2);
        while (sessions.size() < 460) {
            if (calendar.isTradingDay(d)) {
                sessions.add(d);
            }
            d = d.plusDays(1);
        }
        mapped = new TreeMap<>();
        for (String sym : List.of("SPY", "AAA", "CCC")) {
            List<DailyBar> src = Pkj025ReferenceCrossCheckTest.bars(sym);
            List<DailyBar> out = new ArrayList<>();
            for (int i = 0; i < src.size(); i++) {
                DailyBar b = src.get(i);
                out.add(new DailyBar(sessions.get(i), b.open(), b.high(), b.low(), b.close()));
            }
            mapped.put(sym, out);
        }
    }

    void insert(String sym, LocalDate skip, LocalDate until) {
        for (DailyBar b : mapped.get(sym)) {
            if (b.date().equals(skip) || (until != null && b.date().isAfter(until))) {
                continue;
            }
            candles.save(DailyCandle.builder().symbol(sym).date(b.date()).open(BigDecimal.valueOf(b.open()))
                    .high(BigDecimal.valueOf(b.high())).low(BigDecimal.valueOf(b.low())).close(BigDecimal.valueOf(b.close()))
                    .volume(1_000_000L).source("TEST").createdAt(LocalDateTime.now()).build());
        }
    }

    void insertAll() {
        insert("SPY", null, null);
        insert("AAA", null, null);
        insert("CCC", null, null);
    }

    Pkj025DailyService service(Clock clock) {
        StaticListableBeanFactory bf = new StaticListableBeanFactory();
        StrategyRegistry registry = new StrategyRegistry(List.of(new IntradaySignalEngineStrategy(), strategy));
        selection = new StrategySelectionService(selectionRepo, registry, bf.getBeanProvider(StrategySwitchListener.class),
                StrategyIds.INTRADAY);
        Pkj025DailyService svc = new Pkj025DailyService(strategy, props, candles, calendar, selection, signals, orders,
                positions, runStates, benchmarkSessions, blockedSetupsRepo, new DailyOrderRouter(gate, paperProps), clock);
        bf.addBean("pkj025", svc);
        return svc;
    }

    Pkj025DailyService service() {
        return service(Clock.fixed(ZonedDateTime.of(2026, 12, 7, 21, 0, 0, 0, ET).toInstant(), ET));
    }

    LocalDate first() {
        return sessions.get(199);
    }

    LocalDate last() {
        return sessions.get(459);
    }

    List<String> expectedTrades() {
        List<String> out = new ArrayList<>();
        for (String sym : List.of("AAA", "CCC")) {
            for (Pkj025Strategy.SimTrade t : strategy.simulateSingleSymbol(mapped.get(sym), mapped.get("SPY"))) {
                if (t.exitDate() != null) {
                    out.add(sym + "," + t.entryDate() + "," + t.exitDate() + "," + t.exitReason());
                }
            }
        }
        out.sort(null);
        return out;
    }

    List<String> actualTrades() {
        List<String> out = new ArrayList<>();
        for (StrategyPosition p : positions.findByStrategyIdAndStatusOrderByExitDateDescIdDesc(StrategyIds.PKJ_025, PositionStatus.CLOSED)) {
            out.add(p.getSymbol() + "," + p.getEntryDate() + "," + p.getExitDate() + "," + p.getExitReason());
        }
        out.sort(null);
        return out;
    }

    @Test
    void replayMatchesReference_nextOpenFills_sizing_noSameDayReentry() {
        insertAll();
        Pkj025DailyService svc = service();
        selection.select(StrategyIds.PKJ_025, "test");
        Pkj025Dtos.RunReport r = svc.runThrough(last(), "REPLAY", first());
        assertThat(r.status()).isEqualTo("OK");
        assertThat(r.lastEvaluatedSession()).isEqualTo(last());
        List<String> expected = expectedTrades();
        assertThat(expected).hasSizeGreaterThanOrEqualTo(8);
        assertThat(actualTrades()).containsExactlyElementsOf(expected);

        StrategyPosition firstPos = positions.findAll().stream()
                .min((a, b) -> a.getEntryDate().compareTo(b.getEntryDate())).orElseThrow();
        DailyBar entryBar = mapped.get(firstPos.getSymbol()).stream().filter(b -> b.date().equals(firstPos.getEntryDate())).findFirst().orElseThrow();
        assertThat(firstPos.getEntryPrice()).isEqualTo(Math.round((entryBar.open() + 0.02) * 10000.0) / 10000.0);
        assertThat(firstPos.getQuantity()).isEqualTo((int) Math.floor(100_000 * 0.10 / firstPos.getEntryPrice()));
        assertThat(svc.nextTradingDay(firstPos.getEntrySignalDate())).isEqualTo(firstPos.getEntryDate());

        Set<String> exitKeys = new HashSet<>();
        for (StrategySignal s : signals.findAll()) {
            if (s.getSignalType() == SignalType.EXIT) {
                exitKeys.add(s.getSymbol() + s.getSignalDate());
            }
        }
        for (StrategySignal s : signals.findAll()) {
            if (s.getSignalType() == SignalType.ENTRY) {
                assertThat(exitKeys).doesNotContain(s.getSymbol() + s.getSignalDate());
            }
        }
        for (StrategyOrder o : orders.findAll()) {
            assertThat(calendar.isTradingDay(o.getExecuteOn())).isTrue();
            assertThat(o.getExecutionSource()).isIn(DailyOrderRouter.SIMULATED, null);
        }
        Pkj025Dtos.Dashboard dash = svc.dashboard();
        assertThat(dash.performance().closedTrades()).isEqualTo(expected.size());
        assertThat(dash.timeframe()).isEqualTo("1D");
        assertThat(dash.executionMode()).isEqualTo("SIMULATOR");
        assertThat(intradayRecords.count()).isZero();
    }

    @Test
    void rerunsAreIdempotent_andReplayCannotRewindTheClock() {
        insertAll();
        Pkj025DailyService svc = service();
        selection.select(StrategyIds.PKJ_025, "test");
        svc.runThrough(last(), "REPLAY", first());
        long s = signals.count();
        long o = orders.count();
        long p = positions.count();
        assertThat(svc.runThrough(last(), "MANUAL", null).status()).isEqualTo("UP_TO_DATE");
        assertThat(svc.runThrough(last(), "REPLAY", first()).status()).isEqualTo("REJECTED");
        assertThat(service().runThrough(last(), "RECOVERY", null).status()).isEqualTo("UP_TO_DATE");
        // Sessions after the fixture have no SPY candle: the run stops with a clear status and invents nothing.
        assertThat(svc.runLatest("MANUAL").status()).isEqualTo(Pkj025Strategy.BENCHMARK_MISSING);
        assertThat(signals.count()).isEqualTo(s);
        assertThat(orders.count()).isEqualTo(o);
        assertThat(positions.count()).isEqualTo(p);
        Set<String> keys = new HashSet<>();
        signals.findAll().forEach(x -> assertThat(keys.add(x.getIdempotencyKey())).isTrue());
    }

    @Test
    void restartMidwayRecoversPendingOrdersAndPositions() {
        insertAll();
        Pkj025DailyService a = service();
        selection.select(StrategyIds.PKJ_025, "test");
        LocalDate mid = sessions.get(330);
        a.runThrough(mid, "REPLAY", first());
        long pendingOrOpen = orders.countByStrategyIdAndStatus(StrategyIds.PKJ_025, OrderStatus.PENDING_NEXT_OPEN)
                + positions.countByStrategyIdAndStatus(StrategyIds.PKJ_025, PositionStatus.OPEN);
        Pkj025DailyService restarted = service(); // new instance, state only from the database
        assertThat(restarted.recoverySummary()).contains("lastEvaluatedSession=" + mid);
        restarted.runThrough(last(), "CATCHUP", null);
        assertThat(actualTrades()).containsExactlyElementsOf(expectedTrades());
        assertThat(pendingOrOpen).isGreaterThanOrEqualTo(0);
    }

    @Test
    void maxPositionsRespected() {
        insertAll();
        props.setMaxOpenPositions(1);
        Pkj025DailyService svc = service();
        selection.select(StrategyIds.PKJ_025, "test");
        svc.runThrough(last(), "REPLAY", first());
        List<StrategyPosition> all = positions.findAll();
        for (StrategyPosition x : all) {
            for (StrategyPosition y : all) {
                if (x != y && x.getExitDate() != null && y.getExitDate() != null) {
                    boolean overlap = x.getEntryDate().isBefore(y.getExitDate()) && y.getEntryDate().isBefore(x.getExitDate());
                    assertThat(overlap).as(x.getSymbol() + " vs " + y.getSymbol()).isFalse();
                }
            }
        }
        assertThat(positions.countByStrategyIdAndStatus(StrategyIds.PKJ_025, PositionStatus.OPEN)).isLessThanOrEqualTo(1);
    }

    @Test
    void insufficientCapitalBlocksEntries() {
        insertAll();
        props.setInitialEquity(50);
        Pkj025DailyService svc = service();
        selection.select(StrategyIds.PKJ_025, "test");
        svc.runThrough(last(), "REPLAY", first());
        assertThat(positions.count()).isZero();
        assertThat(orders.findAll()).isNotEmpty()
                .allSatisfy(o -> assertThat(o.getRouteDecision()).contains("insufficient capital"));
    }

    @Test
    void gateBlockMeansNoFills() {
        insertAll();
        when(gate.activationDecision()).thenReturn(BrokerOrderGate.Decision.reject("Paper execution is blocked on LIVE runtime"));
        Pkj025DailyService svc = service();
        selection.select(StrategyIds.PKJ_025, "test");
        svc.runThrough(last(), "REPLAY", first());
        assertThat(positions.count()).isZero();
        assertThat(orders.countByStrategyIdAndStatus(StrategyIds.PKJ_025, OrderStatus.FILLED)).isZero();
        assertThat(orders.countByStrategyIdAndStatus(StrategyIds.PKJ_025, OrderStatus.BLOCKED)).isPositive();
    }

    @Test
    void missingSpyStopsWithClearStatus_missingStockCandleIsSkippedNotInvented() {
        LocalDate spyUntil = sessions.get(300);
        LocalDate aaaHole = sessions.get(250);
        insert("SPY", null, spyUntil);
        insert("AAA", aaaHole, null);
        insert("CCC", null, null);
        Pkj025DailyService svc = service();
        selection.select(StrategyIds.PKJ_025, "test");
        Pkj025Dtos.RunReport r = svc.runThrough(last(), "REPLAY", first());
        assertThat(r.status()).isEqualTo(Pkj025Strategy.BENCHMARK_MISSING);
        assertThat(r.lastEvaluatedSession()).isEqualTo(spyUntil);
        assertThat(r.benchmarkStatus()).contains("BENCHMARK_MISSING");
        assertThat(signals.findAll()).allSatisfy(s -> assertThat(s.getSignalDate()).isBeforeOrEqualTo(sessions.get(301)));
        assertThat(signals.findAll()).noneMatch(s -> s.getSymbol().equals("AAA") && s.getSignalDate().equals(aaaHole));
        assertThat(candles.findBySymbolAndDate("AAA", aaaHole)).isEmpty();
    }

    @Test
    void holidaysHalfDaysAndSessionCompleteness() {
        Pkj025DailyService svc = service();
        assertThat(svc.nextTradingDay(LocalDate.of(2025, 11, 26))).isEqualTo(LocalDate.of(2025, 11, 28));
        assertThat(svc.nextTradingDay(LocalDate.of(2025, 7, 3))).isEqualTo(LocalDate.of(2025, 7, 7));
        assertThat(svc.nextTradingDay(LocalDate.of(2025, 12, 24))).isEqualTo(LocalDate.of(2025, 12, 26));
        assertThat(service(at(2025, 11, 28, 13, 20)).lastCompletedSession()).isEqualTo(LocalDate.of(2025, 11, 28));
        assertThat(service(at(2025, 11, 28, 12, 50)).lastCompletedSession()).isEqualTo(LocalDate.of(2025, 11, 26));
        assertThat(service(at(2025, 11, 27, 20, 0)).lastCompletedSession()).isEqualTo(LocalDate.of(2025, 11, 26));
        assertThat(service(at(2025, 12, 1, 15, 0)).lastCompletedSession()).isEqualTo(LocalDate.of(2025, 11, 28));
        assertThat(service(at(2025, 12, 1, 15, 0)).runThrough(LocalDate.of(2025, 12, 1), "MANUAL", null).status())
                .isEqualTo("REJECTED");
        assertThat(svc.runThrough(LocalDate.of(2025, 12, 25), "MANUAL", null).status()).isEqualTo("REJECTED");
    }

    static Clock at(int y, int m, int d, int h, int min) {
        return Clock.fixed(ZonedDateTime.of(y, m, d, h, min, 0, 0, ET).toInstant(), ET);
    }

    @Test
    void switchingAwayCancelsQueuedEntries_keepsExitManagement_noNewEntries() {
        insertAll();
        Pkj025DailyService svc = service();
        selection.select(StrategyIds.PKJ_025, "test");
        int i = 199;
        svc.runThrough(sessions.get(i), "REPLAY", sessions.get(i));
        while (orders.countByStrategyIdAndStatus(StrategyIds.PKJ_025, OrderStatus.PENDING_NEXT_OPEN) == 0 && i < 450) {
            i++;
            svc.runThrough(sessions.get(i), "MANUAL", null);
        }
        assertThat(orders.findByStrategyIdAndStatusOrderByExecuteOnAscIdAsc(StrategyIds.PKJ_025, OrderStatus.PENDING_NEXT_OPEN))
                .anyMatch(o -> o.getSide() == OrderSide.BUY);
        LocalDate switchedOn = sessions.get(i);
        selection.select(StrategyIds.INTRADAY, "test");
        assertThat(orders.findAll().stream().filter(o -> o.getSide() == OrderSide.BUY && o.getStatus() == OrderStatus.CANCELLED))
                .isNotEmpty().allSatisfy(o -> assertThat(o.getRouteDecision()).contains("switched to " + StrategyIds.INTRADAY));
        svc.runThrough(last(), "MANUAL", null);
        assertThat(signals.findAll()).filteredOn(s -> s.getSignalType() == SignalType.ENTRY)
                .allSatisfy(s -> assertThat(s.getSignalDate()).isBeforeOrEqualTo(switchedOn));
        assertThat(positions.countByStrategyIdAndStatus(StrategyIds.PKJ_025, PositionStatus.OPEN)).isZero();
        assertThat(intradayRecords.count()).isZero();
        assertThat(svc.dashboard().active()).isFalse();
    }
}