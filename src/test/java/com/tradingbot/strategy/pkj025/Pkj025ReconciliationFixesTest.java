package com.tradingbot.strategy.pkj025;

import com.tradingbot.config.PaperExecutionProperties;
import com.tradingbot.paper.BrokerOrderGate;
import com.tradingbot.services.NyseSessionCalendar;
import com.tradingbot.strategy.IntradaySignalEngineStrategy;
import com.tradingbot.strategy.StrategyIds;
import com.tradingbot.strategy.StrategyRegistry;
import com.tradingbot.strategy.StrategySelectionRepository;
import com.tradingbot.strategy.StrategySelectionService;
import com.tradingbot.strategy.StrategySwitchListener;
import com.tradingbot.strategy.daily.DailyOrderRouter;
import com.tradingbot.strategy.daily.DailyStrategyEnums.PositionStatus;
import com.tradingbot.strategy.daily.DailyStrategyEnums.SignalType;
import com.tradingbot.strategy.daily.StrategyBenchmarkSession;
import com.tradingbot.strategy.daily.StrategyBenchmarkSessionRepository;
import com.tradingbot.strategy.daily.StrategyBlockedSetup;
import com.tradingbot.strategy.daily.StrategyBlockedSetupRepository;
import com.tradingbot.strategy.daily.StrategyOrderRepository;
import com.tradingbot.strategy.daily.StrategyPosition;
import com.tradingbot.strategy.daily.StrategyPositionRepository;
import com.tradingbot.strategy.daily.StrategyRunStateRepository;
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
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * GB-60 reconciliation fixes: same-morning sizing uses entry-time information only, and the benchmark filter's
 * per-session outcome and blocked setups are persisted (observability only; trading behaviour unchanged).
 */
@DataJpaTest
class Pkj025ReconciliationFixesTest {

    static final ZoneId ET = ZoneId.of("America/New_York");
    static final int SIGNAL = 251;
    static final int FILL = 252;

    @Autowired DailyCandleRepository candles;
    @Autowired StrategySignalRepository signals;
    @Autowired StrategyOrderRepository orders;
    @Autowired StrategyPositionRepository positions;
    @Autowired StrategyRunStateRepository runStates;
    @Autowired StrategySelectionRepository selectionRepo;
    @Autowired StrategyBenchmarkSessionRepository benchmarkSessions;
    @Autowired StrategyBlockedSetupRepository blockedSetups;

    final NyseSessionCalendar calendar = new NyseSessionCalendar();
    Pkj025Properties props;
    Pkj025Strategy strategy;
    StrategySelectionService selection;
    List<LocalDate> sessions;

    @BeforeEach
    void setUp() {
        props = new Pkj025Properties();
        props.setUniverse(new ArrayList<>(List.of("AAA", "BBB")));
        strategy = new Pkj025Strategy(props);
        sessions = new ArrayList<>();
        LocalDate d = LocalDate.of(2025, 1, 2);
        while (sessions.size() < 260) {
            if (calendar.isTradingDay(d)) {
                sessions.add(d);
            }
            d = d.plusDays(1);
        }
    }

    Pkj025DailyService service() {
        BrokerOrderGate gate = mock(BrokerOrderGate.class);
        when(gate.activationDecision()).thenReturn(BrokerOrderGate.Decision.allow());
        PaperExecutionProperties paperProps = new PaperExecutionProperties();
        paperProps.setSimulatedFillsOnly(true);
        StaticListableBeanFactory bf = new StaticListableBeanFactory();
        StrategyRegistry registry = new StrategyRegistry(List.of(new IntradaySignalEngineStrategy(), strategy));
        selection = new StrategySelectionService(selectionRepo, registry, bf.getBeanProvider(StrategySwitchListener.class),
                StrategyIds.INTRADAY);
        Pkj025DailyService svc = new Pkj025DailyService(strategy, props, candles, calendar, selection, signals, orders,
                positions, runStates, benchmarkSessions, blockedSetups, new DailyOrderRouter(gate, paperProps),
                Clock.fixed(ZonedDateTime.of(2026, 12, 7, 21, 0, 0, 0, ET).toInstant(), ET));
        bf.addBean("pkj025", svc);
        return svc;
    }

    void bar(String sym, int i, double open, double close) {
        candles.save(DailyCandle.builder().symbol(sym).date(sessions.get(i)).open(BigDecimal.valueOf(open))
                .high(BigDecimal.valueOf(Math.max(open, close))).low(BigDecimal.valueOf(Math.min(open, close)))
                .close(BigDecimal.valueOf(close)).volume(1_000_000L).source("TEST").createdAt(LocalDateTime.now()).build());
    }

    /** 250 rising closes, two sharp down closes (RSI(2) far below 15, still above SMA200), then the fill-day bar. */
    void dipSeries(String sym, double base, double drop, double fillOpen, double fillClose) {
        double c = base;
        for (int i = 0; i < 250; i++) {
            c = base * (1 + 0.002 * i);
            bar(sym, i, c, c);
        }
        c = c * (1 - drop);
        bar(sym, 250, c, c);
        c = c * (1 - drop);
        bar(sym, SIGNAL, c, c);
        bar(sym, FILL, fillOpen, fillClose);
    }

    void spy(boolean rising) {
        for (int i = 0; i <= FILL; i++) {
            double c = 400 * (1 + (rising ? 0.001 : -0.001) * i);
            bar("SPY", i, c, c);
        }
    }

    @Test
    void sameMorningBuysAreSizedWithoutTheSameDayClose() {
        spy(true);
        // Both names gap and then close far above their open on the fill day. With the old behaviour the first fill
        // was marked at that (future) close, inflating equity for the second fill's size.
        dipSeries("AAA", 50, 0.06, 100.0, 200.0);
        dipSeries("BBB", 25, 0.05, 50.0, 100.0);
        Pkj025DailyService svc = service();
        selection.select(StrategyIds.PKJ_025, "test");
        Pkj025Dtos.RunReport r = svc.runThrough(sessions.get(FILL), "REPLAY", sessions.get(SIGNAL));
        assertThat(r.status()).isEqualTo("OK");
        assertThat(r.entriesQueued()).isEqualTo(2);

        List<StrategyPosition> open = positions.findByStrategyIdAndStatusOrderBySymbolAsc(StrategyIds.PKJ_025, PositionStatus.OPEN);
        assertThat(open).hasSize(2);
        for (StrategyPosition p : open) {
            assertThat(p.getEntryDate()).isEqualTo(sessions.get(FILL));
            double expectedPrice = p.getSymbol().equals("AAA") ? 100.02 : 50.02;
            assertThat(p.getEntryPrice()).isEqualTo(expectedPrice);
            // Equity at the open is exactly the initial capital: no same-day close leaks into sizing.
            assertThat(p.getQuantity()).isEqualTo((int) Math.floor(100_000 * 0.10 / expectedPrice));
        }
        // The benchmark passed on the signal session and nothing was blocked.
        StrategyBenchmarkSession sig = benchmarkSessions.findByStrategyIdAndSessionDate(StrategyIds.PKJ_025, sessions.get(SIGNAL)).orElseThrow();
        assertThat(sig.getPassed()).isTrue();
        assertThat(sig.getBlockedSetups()).isZero();
        assertThat(blockedSetups.count()).isZero();
    }

    @Test
    void benchmarkOffPersistsStatusAndBlockedSetupsAndQueuesNothing() {
        spy(false);
        dipSeries("AAA", 50, 0.06, 100.0, 101.0);
        dipSeries("BBB", 25, 0.05, 50.0, 51.0);
        Pkj025DailyService svc = service();
        selection.select(StrategyIds.PKJ_025, "test");
        Pkj025Dtos.RunReport r = svc.runThrough(sessions.get(FILL), "REPLAY", sessions.get(250));
        assertThat(r.status()).isEqualTo("OK");
        assertThat(r.entriesQueued()).isZero();
        assertThat(signals.findAll()).noneMatch(s -> s.getSignalType() == SignalType.ENTRY);
        assertThat(orders.count()).isZero();
        assertThat(positions.count()).isZero();

        StrategyBenchmarkSession row = benchmarkSessions.findByStrategyIdAndSessionDate(StrategyIds.PKJ_025, sessions.get(SIGNAL)).orElseThrow();
        assertThat(row.getStatus()).isEqualTo("OK");
        assertThat(row.getPassed()).isFalse();
        assertThat(row.getBenchmarkSymbol()).isEqualTo("SPY");
        assertThat(row.getSma()).isLessThan(row.getSmaLookback());
        assertThat(row.getBenchmarkClose()).isEqualTo(400 * (1 - 0.001 * SIGNAL), org.assertj.core.data.Offset.offset(1e-9));
        assertThat(row.getSmaLength()).isEqualTo(50);
        assertThat(row.getLookbackSessions()).isEqualTo(10);
        assertThat(row.getBlockedSetups()).isEqualTo(2);
        assertThat(row.getBlockedSymbols()).contains("AAA").contains("BBB");

        List<StrategyBlockedSetup> blocked = blockedSetups.findByStrategyIdAndSessionDateOrderByRsiAscSymbolAsc(StrategyIds.PKJ_025, sessions.get(SIGNAL));
        assertThat(blocked).extracting(StrategyBlockedSetup::getSymbol).containsExactlyInAnyOrder("AAA", "BBB");
        for (StrategyBlockedSetup b : blocked) {
            assertThat(b.getRsi()).isLessThan(15.0);
            assertThat(b.getClosePrice()).isGreaterThan(b.getSmaTrend());
            assertThat(b.getReason()).isEqualTo("BENCHMARK_NOT_RISING");
        }
        // One status row per evaluated session (250, 251, 252), and row counts agree with the blocked table.
        assertThat(benchmarkSessions.countByStrategyId(StrategyIds.PKJ_025)).isEqualTo(3);
        long sumBlocked = benchmarkSessions.findAll().stream().mapToLong(StrategyBenchmarkSession::getBlockedSetups).sum();
        assertThat(blockedSetups.countByStrategyId(StrategyIds.PKJ_025)).isEqualTo(sumBlocked);

        List<Pkj025Dtos.BenchmarkSessionDto> history = svc.benchmarkHistory(null, null);
        assertThat(history).hasSize(3);
        Pkj025Dtos.BenchmarkSessionDto dto = history.stream().filter(h -> h.sessionDate().equals(sessions.get(SIGNAL))).findFirst().orElseThrow();
        assertThat(dto.passed()).isFalse();
        assertThat(dto.blocked()).hasSize(2);
        assertThat(svc.blockedSetups(sessions.get(SIGNAL), sessions.get(SIGNAL))).hasSize(2);

        // A later run never duplicates the persisted rows.
        svc.runLatest("SCHEDULED");
        assertThat(blockedSetups.countByStrategyId(StrategyIds.PKJ_025)).isEqualTo(sumBlocked);
    }

    @Test
    void inactiveStrategyRecordsStatusButNoBlockedSetups() {
        spy(false);
        dipSeries("AAA", 50, 0.06, 100.0, 101.0);
        Pkj025DailyService svc = service();
        Pkj025Dtos.RunReport r = svc.runThrough(sessions.get(SIGNAL), "REPLAY", sessions.get(SIGNAL));
        assertThat(r.status()).isEqualTo("OK");
        StrategyBenchmarkSession row = benchmarkSessions.findByStrategyIdAndSessionDate(StrategyIds.PKJ_025, sessions.get(SIGNAL)).orElseThrow();
        assertThat(row.getStrategyActive()).isFalse();
        assertThat(row.getPassed()).isFalse();
        assertThat(row.getBlockedSetups()).isZero();
        assertThat(blockedSetups.count()).isZero();
    }
}
