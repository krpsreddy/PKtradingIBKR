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
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Read-only views over PKJ-025 state for the Monitor and trade-history screens. It only reads
 * repositories and the service's existing session/universe helpers; it never evaluates signals,
 * creates orders or changes positions.
 */
@Component
public class Pkj025ReadModel {

    static final Duration FRESHNESS_TTL = Duration.ofSeconds(60);

    private final Pkj025DailyService service;
    private final Pkj025Properties props;
    private final DailyCandleRepository candles;
    private final StrategyPositionRepository positions;
    private final StrategyRunStateRepository runStates;
    private final DailyOrderRouter router;
    private final String cron;
    private final Clock clock;
    private final AtomicReference<Cached> freshness = new AtomicReference<>();

    @Autowired
    public Pkj025ReadModel(Pkj025DailyService service, Pkj025Properties props, DailyCandleRepository candles,
                           StrategyPositionRepository positions, StrategyRunStateRepository runStates,
                           DailyOrderRouter router,
                           @Value("${strategy.pkj025.cron:0 30 6,17 * * MON-SAT}") String cron) {
        this(service, props, candles, positions, runStates, router, cron, Clock.systemUTC());
    }

    Pkj025ReadModel(Pkj025DailyService service, Pkj025Properties props, DailyCandleRepository candles,
                    StrategyPositionRepository positions, StrategyRunStateRepository runStates,
                    DailyOrderRouter router, String cron, Clock clock) {
        this.service = service;
        this.props = props;
        this.candles = candles;
        this.positions = positions;
        this.runStates = runStates;
        this.router = router;
        this.cron = cron;
        this.clock = clock;
    }

    public record CandleFreshness(LocalDate expectedSession, int universe, int current, int stale, int missing,
                                  List<String> staleSymbols, LocalDate oldestLatest, Instant checkedAt) {
    }

    public record TradePage(String strategyId, int total, int offset, Integer limit, int returned,
                            List<Pkj025Dtos.ClosedTradeDto> trades) {
    }

    private record Cached(Instant at, CandleFreshness value) {
    }

    /** Closed trades, newest first. {@code limit == null} means all. */
    public TradePage trades(int offset, Integer limit) {
        List<StrategyPosition> closed = positions.findByStrategyIdAndStatusOrderByExitDateDescIdDesc(
                StrategyIds.PKJ_025, PositionStatus.CLOSED);
        int from = Math.max(0, Math.min(offset, closed.size()));
        int to = limit == null ? closed.size() : Math.min(closed.size(), from + Math.max(0, limit));
        List<Pkj025Dtos.ClosedTradeDto> out = new ArrayList<>();
        for (StrategyPosition p : closed.subList(from, to)) {
            double pnl = p.getRealizedPnl() == null ? 0 : p.getRealizedPnl();
            double basis = p.getEntryPrice() * p.getQuantity();
            out.add(new Pkj025Dtos.ClosedTradeDto(p.getId(), p.getSymbol(), p.getEntryDate(), p.getEntryPrice(),
                    p.getExitDate(), p.getExitPrice() == null ? 0 : p.getExitPrice(), p.getQuantity(),
                    p.getExitReason(), pnl, basis == 0 ? 0 : round2(pnl / basis * 100.0), p.getEntryOrderId(),
                    p.getExitOrderId()));
        }
        return new TradePage(StrategyIds.PKJ_025, closed.size(), from, limit, out.size(), out);
    }

    /** Latest daily candle per universe symbol vs the last completed session. Cached for 60 s. */
    public CandleFreshness candleFreshness() {
        Cached c = freshness.get();
        Instant now = clock.instant();
        if (c != null && Duration.between(c.at(), now).compareTo(FRESHNESS_TTL) < 0) {
            return c.value();
        }
        LocalDate expected = service.lastCompletedSession();
        Set<String> universe = service.universe();
        int current = 0;
        int missing = 0;
        LocalDate oldest = null;
        List<String> stale = new ArrayList<>();
        for (String sym : universe) {
            LocalDate latest = candles.findTopBySymbolOrderByDateDesc(sym).map(DailyCandle::getDate).orElse(null);
            if (latest == null) {
                missing++;
                stale.add(sym);
                continue;
            }
            if (oldest == null || latest.isBefore(oldest)) {
                oldest = latest;
            }
            if (latest.isBefore(expected)) {
                stale.add(sym);
            } else {
                current++;
            }
        }
        CandleFreshness value = new CandleFreshness(expected, universe.size(), current, stale.size(), missing,
                stale, oldest, now);
        freshness.set(new Cached(now, value));
        return value;
    }

    /** Health inputs for PKJ-025 (no evaluation; reads persisted run state and candles). */
    public Map<String, Object> health() {
        Map<String, Object> out = new LinkedHashMap<>();
        StrategyRunState st = runStates.findById(StrategyIds.PKJ_025).orElse(null);
        CandleFreshness fresh = candleFreshness();
        LocalDate expected = fresh.expectedSession();
        String bench = st == null ? null : st.getBenchmarkStatus();
        boolean blocked = benchmarkBlocksEntries(bench);
        LocalDate benchLatest = candles.findTopBySymbolOrderByDateDesc(props.getBenchmarkSymbol())
                .map(DailyCandle::getDate).orElse(null);
        DailyOrderRouter.RouteDecision route = router.decide();
        long open = positions.countByStrategyIdAndStatus(StrategyIds.PKJ_025, PositionStatus.OPEN);
        boolean runStale = st == null || st.getLastEvaluatedSession() == null
                || st.getLastEvaluatedSession().isBefore(expected);

        Map<String, Object> run = new LinkedHashMap<>();
        run.put("lastStatus", st == null ? null : st.getLastStatus());
        run.put("lastMessage", st == null ? null : st.getLastMessage());
        run.put("lastRunAt", st == null ? null : st.getLastRunAt());
        run.put("lastEvaluatedSession", st == null ? null : st.getLastEvaluatedSession());
        run.put("expectedSession", expected);
        run.put("stale", runStale);
        run.put("evaluatedSymbols", st == null ? null : st.getEvaluatedSymbols());
        run.put("missingCandles", st == null ? null : st.getMissingCandles());

        Map<String, Object> benchmark = new LinkedHashMap<>();
        benchmark.put("symbol", props.getBenchmarkSymbol());
        benchmark.put("rule", props.getBenchmarkSymbol() + " SMA" + props.getBenchmarkSmaLength()
                + " above its value " + props.getBenchmarkSlopeLookback() + " sessions earlier");
        benchmark.put("status", bench);
        benchmark.put("entriesBlocked", blocked);
        benchmark.put("latestCandle", benchLatest);
        benchmark.put("current", benchLatest != null && !benchLatest.isBefore(expected));

        Map<String, Object> execution = new LinkedHashMap<>();
        execution.put("mode", route.simulatedFillAllowed() ? "SIMULATOR" : "BLOCKED");
        execution.put("reason", route.reason());
        execution.put("brokerRouting", "NONE (daily strategies have no broker client)");

        Map<String, Object> scheduler = new LinkedHashMap<>();
        scheduler.put("enabled", props.isSchedulerEnabled());
        scheduler.put("cron", cron);
        scheduler.put("zone", "America/New_York");
        scheduler.put("replayEnabled", props.isReplayEnabled());

        List<String> issues = new ArrayList<>();
        if (runStale) {
            issues.add("Last evaluated session is older than " + expected);
        }
        if (st != null && st.getLastStatus() != null && !"OK".equalsIgnoreCase(st.getLastStatus())) {
            issues.add("Last run status " + st.getLastStatus());
        }
        if (fresh.stale() > 0) {
            issues.add(fresh.stale() + " of " + fresh.universe() + " universe symbols have no candle for " + expected);
        }
        if (!route.simulatedFillAllowed()) {
            issues.add("Simulator fills blocked: " + route.reason());
        }
        String status = issues.isEmpty() ? (blocked ? "OK_ENTRIES_BLOCKED" : "OK") : "WARN";

        out.put("status", status);
        out.put("issues", issues);
        out.put("run", run);
        out.put("benchmark", benchmark);
        out.put("candles", fresh);
        out.put("positions", Map.of("open", open, "max", props.getMaxOpenPositions()));
        out.put("execution", execution);
        out.put("scheduler", scheduler);
        return out;
    }

    static boolean benchmarkBlocksEntries(String status) {
        if (status == null) {
            return false;
        }
        String s = status.toUpperCase(Locale.ROOT);
        return s.contains("NOT RISING") || s.contains("ENTRIES BLOCKED") || s.contains("BLOCK");
    }

    private static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}