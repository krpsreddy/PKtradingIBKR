package com.tradingbot.strategy.pkj025;

import com.tradingbot.strategy.StrategyIds;
import com.tradingbot.strategy.daily.DailyOrderRouter;
import com.tradingbot.strategy.daily.DailyStrategyEnums.PositionStatus;
import com.tradingbot.strategy.daily.StrategyPosition;
import com.tradingbot.strategy.daily.StrategyPositionRepository;
import com.tradingbot.strategy.daily.StrategyRunState;
import com.tradingbot.strategy.daily.StrategyRunStateRepository;
import com.tradingbot.swing.daily.DailyCandle;
import com.tradingbot.swing.storage.DailyCandleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@DataJpaTest
class Pkj025ReadModelTest {

    static final LocalDate EXPECTED = LocalDate.of(2026, 12, 7);

    @Autowired DailyCandleRepository candles;
    @Autowired StrategyPositionRepository positions;
    @Autowired StrategyRunStateRepository runStates;

    Pkj025DailyService service;
    DailyOrderRouter router;
    Pkj025ReadModel model;

    @BeforeEach
    void setUp() {
        service = mock(Pkj025DailyService.class);
        when(service.lastCompletedSession()).thenReturn(EXPECTED);
        when(service.universe()).thenReturn(new TreeSet<>(List.of("AAA", "BBB", "CCC")));
        router = mock(DailyOrderRouter.class);
        when(router.decide()).thenReturn(new DailyOrderRouter.RouteDecision(true, "SIMULATED fill admitted"));
        model = new Pkj025ReadModel(service, new Pkj025Properties(), candles, positions, runStates, router,
                "0 30 6,17 * * MON-SAT", Clock.fixed(Instant.parse("2026-12-08T13:00:00Z"), ZoneOffset.UTC));
        candle("AAA", EXPECTED);
        candle("BBB", LocalDate.of(2026, 5, 29));
        candle("SPY", EXPECTED);
        // CCC has no candles at all.
    }

    void candle(String sym, LocalDate d) {
        candles.save(DailyCandle.builder().symbol(sym).date(d).open(BigDecimal.TEN).high(BigDecimal.TEN)
                .low(BigDecimal.TEN).close(BigDecimal.TEN).volume(1L).source("TEST").createdAt(LocalDateTime.now())
                .build());
    }

    void runState(String bench) {
        StrategyRunState st = new StrategyRunState();
        st.setStrategyId(StrategyIds.PKJ_025);
        st.setLastEvaluatedSession(EXPECTED);
        st.setLastStatus("OK");
        st.setBenchmarkStatus(bench);
        st.setEvaluatedSymbols(0);
        st.setLastRunAt(Instant.parse("2026-12-08T11:54:39Z"));
        runStates.save(st);
    }

    void closed(String sym, LocalDate exit, double pnl) {
        StrategyPosition p = new StrategyPosition();
        p.setStrategyId(StrategyIds.PKJ_025);
        p.setSymbol(sym);
        p.setStatus(PositionStatus.CLOSED);
        p.setEntryDate(exit.minusDays(3));
        p.setEntryPrice(100.0);
        p.setQuantity(10);
        p.setExitDate(exit);
        p.setExitPrice(100.0 + pnl / 10);
        p.setExitReason("CLOSE_ABOVE_SMA5");
        p.setRealizedPnl(pnl);
        positions.save(p);
    }

    @Test
    void candleFreshnessCountsStaleAndMissingSymbols() {
        Pkj025ReadModel.CandleFreshness f = model.candleFreshness();
        assertThat(f.expectedSession()).isEqualTo(EXPECTED);
        assertThat(f.universe()).isEqualTo(3);
        assertThat(f.current()).isEqualTo(1);
        assertThat(f.stale()).isEqualTo(2);
        assertThat(f.missing()).isEqualTo(1);
        assertThat(f.staleSymbols()).containsExactly("BBB", "CCC");
        assertThat(f.oldestLatest()).isEqualTo(LocalDate.of(2026, 5, 29));
    }

    @Test
    @SuppressWarnings("unchecked")
    void healthShowsSpyBlockAndStaleCandles() {
        runState("OK SPY SMA50 not rising (entries blocked) on 2026-12-07");
        Map<String, Object> h = model.health();
        Map<String, Object> bench = (Map<String, Object>) h.get("benchmark");
        assertThat(bench.get("entriesBlocked")).isEqualTo(true);
        assertThat(bench.get("latestCandle")).isEqualTo(EXPECTED);
        assertThat(bench.get("current")).isEqualTo(true);
        assertThat(h.get("status")).isEqualTo("WARN");
        assertThat((List<String>) h.get("issues")).anyMatch(s -> s.startsWith("2 of 3 universe symbols"));
        Map<String, Object> run = (Map<String, Object>) h.get("run");
        assertThat(run.get("stale")).isEqualTo(false);
        assertThat(((Map<String, Object>) h.get("execution")).get("mode")).isEqualTo("SIMULATOR");
    }

    @Test
    @SuppressWarnings("unchecked")
    void healthWithRisingBenchmarkAndFreshCandlesIsOk() {
        when(service.universe()).thenReturn(new TreeSet<>(List.of("AAA")));
        runState("OK SPY SMA50 rising on 2026-12-07");
        Map<String, Object> h = model.health();
        assertThat(((Map<String, Object>) h.get("benchmark")).get("entriesBlocked")).isEqualTo(false);
        assertThat(h.get("status")).isEqualTo("OK");
    }

    @Test
    void benchmarkParsing() {
        assertThat(Pkj025ReadModel.benchmarkBlocksEntries(null)).isFalse();
        assertThat(Pkj025ReadModel.benchmarkBlocksEntries("OK SPY SMA50 rising on 2026-12-07")).isFalse();
        assertThat(Pkj025ReadModel.benchmarkBlocksEntries("OK SPY SMA50 not rising (entries blocked) on 2026-12-07"))
                .isTrue();
    }

    @Test
    void tradesPageNewestFirst() {
        for (int i = 0; i < 5; i++) {
            closed("S" + i, LocalDate.of(2026, 11, 2 + i), i - 2.0);
        }
        Pkj025ReadModel.TradePage all = model.trades(0, null);
        assertThat(all.total()).isEqualTo(5);
        assertThat(all.returned()).isEqualTo(5);
        assertThat(all.trades().get(0).symbol()).isEqualTo("S4");
        Pkj025ReadModel.TradePage page = model.trades(1, 2);
        assertThat(page.trades()).extracting(Pkj025Dtos.ClosedTradeDto::symbol).containsExactly("S3", "S2");
        assertThat(model.trades(10, 2).returned()).isZero();
        assertThat(all.trades().get(0).returnPct()).isEqualTo(0.2);
    }
}