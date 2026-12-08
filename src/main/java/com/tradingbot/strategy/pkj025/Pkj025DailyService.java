package com.tradingbot.strategy.pkj025;

import com.tradingbot.services.NyseSessionCalendar;
import com.tradingbot.services.SessionCalendar;
import com.tradingbot.strategy.StrategyIds;
import com.tradingbot.strategy.StrategySelectionService;
import com.tradingbot.strategy.StrategySwitchListener;
import com.tradingbot.strategy.daily.DailyBar;
import com.tradingbot.strategy.daily.DailyOrderRouter;
import com.tradingbot.strategy.daily.DailyStrategyEnums.OrderSide;
import com.tradingbot.strategy.daily.DailyStrategyEnums.OrderStatus;
import com.tradingbot.strategy.daily.DailyStrategyEnums.PositionStatus;
import com.tradingbot.strategy.daily.DailyStrategyEnums.SignalStatus;
import com.tradingbot.strategy.daily.DailyStrategyEnums.SignalType;
import com.tradingbot.strategy.daily.StrategyOrder;
import com.tradingbot.strategy.daily.StrategyOrderRepository;
import com.tradingbot.strategy.daily.StrategyPosition;
import com.tradingbot.strategy.daily.StrategyPositionRepository;
import com.tradingbot.strategy.daily.StrategyRunState;
import com.tradingbot.strategy.daily.StrategyBenchmarkSession;
import com.tradingbot.strategy.daily.StrategyBenchmarkSessionRepository;
import com.tradingbot.strategy.daily.StrategyBlockedSetup;
import com.tradingbot.strategy.daily.StrategyBlockedSetupRepository;
import com.tradingbot.strategy.daily.StrategyRunStateRepository;
import com.tradingbot.strategy.daily.StrategySignal;
import com.tradingbot.strategy.daily.StrategySignalRepository;
import com.tradingbot.swing.daily.DailyCandle;
import com.tradingbot.swing.storage.DailyCandleRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Runs PKJ-025 over completed daily sessions. For each session, in order:
 * (1) fill orders due at that session's open (exits first, then entries) through {@link DailyOrderRouter};
 * (2) mark open positions at the close and queue exits for the next open;
 * (3) if PKJ-025 is the active strategy and the SPY candle exists, queue entries for the next open.
 * Signals and orders carry idempotency keys, and progress is kept in strategy_run_state, so re-runs,
 * restarts and catch-up never duplicate work. Everything is scoped by strategy id.
 */
@Slf4j
@Service
public class Pkj025DailyService implements StrategySwitchListener {

    public static final String ID = StrategyIds.PKJ_025;
    static final int SETTLE_MINUTES = 15;
    private static final int MAX_LISTED_MISSING = 25;

    private final Pkj025Strategy strategy;
    private final Pkj025Properties props;
    private final DailyCandleRepository candles;
    private final NyseSessionCalendar calendar;
    private final StrategySelectionService selection;
    private final StrategySignalRepository signals;
    private final StrategyOrderRepository orders;
    private final StrategyPositionRepository positions;
    private final StrategyRunStateRepository runStates;
    private final StrategyBenchmarkSessionRepository benchmarkSessions;
    private final StrategyBlockedSetupRepository blockedSetups;
    private final DailyOrderRouter router;
    private final Clock clock;

    @Autowired
    public Pkj025DailyService(Pkj025Strategy strategy, Pkj025Properties props, DailyCandleRepository candles,
                              NyseSessionCalendar calendar, StrategySelectionService selection,
                              StrategySignalRepository signals, StrategyOrderRepository orders,
                              StrategyPositionRepository positions, StrategyRunStateRepository runStates,
                              StrategyBenchmarkSessionRepository benchmarkSessions,
                              StrategyBlockedSetupRepository blockedSetups,
                              DailyOrderRouter router) {
        this(strategy, props, candles, calendar, selection, signals, orders, positions, runStates, benchmarkSessions, blockedSetups, router,
                Clock.system(SessionCalendar.MARKET_ZONE));
    }

    Pkj025DailyService(Pkj025Strategy strategy, Pkj025Properties props, DailyCandleRepository candles,
                       NyseSessionCalendar calendar, StrategySelectionService selection,
                       StrategySignalRepository signals, StrategyOrderRepository orders,
                       StrategyPositionRepository positions, StrategyRunStateRepository runStates,
                       StrategyBenchmarkSessionRepository benchmarkSessions,
                       StrategyBlockedSetupRepository blockedSetups,
                       DailyOrderRouter router, Clock clock) {
        this.strategy = strategy;
        this.props = props;
        this.candles = candles;
        this.calendar = calendar;
        this.selection = selection;
        this.signals = signals;
        this.orders = orders;
        this.positions = positions;
        this.runStates = runStates;
        this.benchmarkSessions = benchmarkSessions;
        this.blockedSetups = blockedSetups;
        this.router = router;
        this.clock = clock;
    }

    // ------------------------------------------------------------------ sessions

    /** The latest session whose regular close (incl. half days) passed at least 15 minutes ago. */
    public LocalDate lastCompletedSession() {
        ZonedDateTime now = ZonedDateTime.now(clock).withZoneSameInstant(SessionCalendar.MARKET_ZONE);
        LocalDate today = now.toLocalDate();
        LocalTime close = calendar.isTradingDay(today) ? calendar.closeTime(today) : null;
        if (close != null && !now.toLocalTime().isBefore(close.plusMinutes(SETTLE_MINUTES))) {
            return today;
        }
        return previousTradingDay(today);
    }

    LocalDate previousTradingDay(LocalDate d) {
        LocalDate x = d.minusDays(1);
        for (int i = 0; i < 14 && !calendar.isTradingDay(x); i++) {
            x = x.minusDays(1);
        }
        return x;
    }

    LocalDate nextTradingDay(LocalDate d) {
        LocalDate x = d.plusDays(1);
        for (int i = 0; i < 14 && !calendar.isTradingDay(x); i++) {
            x = x.plusDays(1);
        }
        return x;
    }

    public boolean hasWork() {
        return selection.isActive(ID)
                || positions.countByStrategyIdAndStatus(ID, PositionStatus.OPEN) > 0
                || orders.countByStrategyIdAndStatus(ID, OrderStatus.PENDING_NEXT_OPEN) > 0;
    }

    public String recoverySummary() {
        StrategyRunState st = runStates.findById(ID).orElse(null);
        return "active=" + selection.isActive(ID)
                + " openPositions=" + positions.countByStrategyIdAndStatus(ID, PositionStatus.OPEN)
                + " pendingOrders=" + orders.countByStrategyIdAndStatus(ID, OrderStatus.PENDING_NEXT_OPEN)
                + " lastEvaluatedSession=" + (st == null ? null : st.getLastEvaluatedSession());
    }

    // ------------------------------------------------------------------ run

    @Transactional
    public synchronized Pkj025Dtos.RunReport runLatest(String origin) {
        return runThrough(lastCompletedSession(), origin, null);
    }

    @Transactional
    public synchronized Pkj025Dtos.RunReport runThrough(LocalDate target, String origin, LocalDate replayFrom) {
        LocalDate latestAllowed = lastCompletedSession();
        StrategyRunState state = runStates.findById(ID).orElseGet(() -> {
            StrategyRunState s = new StrategyRunState();
            s.setStrategyId(ID);
            return s;
        });
        if (target == null || target.isAfter(latestAllowed)) {
            return rejected("Session " + target + " is not complete yet; latest completed session is " + latestAllowed, state);
        }
        if (!calendar.isCovered(target) || !calendar.isTradingDay(target)) {
            return rejected(target + " is not a covered NYSE trading session", state);
        }
        LocalDate start;
        if (state.getLastEvaluatedSession() == null) {
            start = replayFrom != null ? replayFrom : target;
        } else if (replayFrom != null) {
            if (!replayFrom.isAfter(state.getLastEvaluatedSession())) {
                return rejected("Replay must start after the last evaluated session " + state.getLastEvaluatedSession(), state);
            }
            start = replayFrom;
        } else {
            start = nextTradingDay(state.getLastEvaluatedSession());
        }
        if (!calendar.isCovered(start)) {
            return rejected(start + " is outside the NYSE calendar coverage", state);
        }
        while (!calendar.isTradingDay(start) && !start.isAfter(target)) {
            start = start.plusDays(1);
        }
        if (start.isAfter(target)) {
            return new Pkj025Dtos.RunReport("UP_TO_DATE", "Already evaluated through " + state.getLastEvaluatedSession(),
                    List.of(), 0, 0, 0, 0, 0, List.of(), state.getBenchmarkStatus(), state.getLastEvaluatedSession());
        }
        List<LocalDate> sessions = new ArrayList<>();
        for (LocalDate d = start; !d.isAfter(target); d = d.plusDays(1)) {
            if (calendar.isTradingDay(d)) {
                sessions.add(d);
            }
        }
        if (sessions.size() > props.getMaxReplaySessions()) {
            return rejected(sessions.size() + " sessions requested; the limit is " + props.getMaxReplaySessions(), state);
        }

        Set<String> universe = universe();
        Set<String> needed = new TreeSet<>(universe);
        needed.add(norm(props.getBenchmarkSymbol()));
        positions.findByStrategyIdAndStatusOrderBySymbolAsc(ID, PositionStatus.OPEN).forEach(p -> needed.add(p.getSymbol()));
        orders.findByStrategyIdAndStatusOrderByExecuteOnAscIdAsc(ID, OrderStatus.PENDING_NEXT_OPEN)
                .forEach(o -> needed.add(o.getSymbol()));
        LocalDate from = start.minusDays(650);
        Map<String, List<DailyBar>> data = new HashMap<>();
        for (String sym : needed) {
            data.put(sym, load(sym, from, target));
        }

        Counters c = new Counters();
        List<LocalDate> processed = new ArrayList<>();
        for (LocalDate s : sessions) {
            processOpens(s, data, c, origin);
            boolean advance = evaluateSession(s, data, universe, c, origin, state);
            if (!advance) {
                break;
            }
            state.setLastEvaluatedSession(s);
            processed.add(s);
        }
        String status = c.benchmarkStatus != null && c.benchmarkStatus.startsWith(Pkj025Strategy.BENCHMARK_MISSING)
                ? Pkj025Strategy.BENCHMARK_MISSING : "OK";
        String message = "Evaluated " + processed.size() + " session(s)"
                + (processed.isEmpty() ? "" : " " + processed.get(0) + ".." + processed.get(processed.size() - 1))
                + "; fills=" + c.fills + " entriesQueued=" + c.entries + " exitsQueued=" + c.exits
                + " blocked=" + c.blocked + (c.note == null ? "" : "; " + c.note);
        state.setLastStatus(status);
        state.setLastMessage(trim(message, 1000));
        state.setBenchmarkStatus(trim(c.benchmarkStatus == null ? "OK" : c.benchmarkStatus, 200));
        state.setMissingCandles(trim(missingText(c.missing), 1000));
        state.setEvaluatedSymbols(c.evaluated);
        state.setLastRunAt(Instant.now());
        runStates.save(state);
        if (!c.missing.isEmpty()) {
            log.warn("PKJ-025: missing daily candles skipped (never invented): {}", missingText(c.missing));
        }
        log.info("PKJ-025 run [{}]: {}", origin, message);
        return new Pkj025Dtos.RunReport(status, message, processed, c.fills, c.entries, c.exits, c.skippedMax,
                c.blocked, limit(c.missing), state.getBenchmarkStatus(), state.getLastEvaluatedSession());
    }

    private Pkj025Dtos.RunReport rejected(String message, StrategyRunState state) {
        return new Pkj025Dtos.RunReport("REJECTED", message, List.of(), 0, 0, 0, 0, 0, List.of(),
                state.getBenchmarkStatus(), state.getLastEvaluatedSession());
    }

    // ------------------------------------------------------------------ opens (fills)

    private void processOpens(LocalDate session, Map<String, List<DailyBar>> data, Counters c, String origin) {
        List<StrategyOrder> due = new ArrayList<>(orders
                .findByStrategyIdAndStatusAndExecuteOnLessThanEqualOrderByExecuteOnAscIdAsc(ID, OrderStatus.PENDING_NEXT_OPEN, session));
        due.sort(Comparator.comparing((StrategyOrder o) -> o.getSide() == OrderSide.BUY)
                .thenComparing(StrategyOrder::getExecuteOn)
                .thenComparing(StrategyOrder::getId));
        for (StrategyOrder o : due) {
            DailyBar bar = barOn(data, o.getSymbol(), o.getExecuteOn());
            if (bar == null) {
                if (o.getSide() == OrderSide.BUY && tradingDaysBetween(o.getExecuteOn(), session) >= 3) {
                    finish(o, OrderStatus.CANCELLED, "CANCELLED: no daily candle for " + o.getExecuteOn() + " open");
                } else {
                    o.setRouteDecision("WAITING: no daily candle yet for " + o.getExecuteOn());
                    o.setUpdatedAt(Instant.now());
                    orders.save(o);
                    c.missing.add(o.getSymbol() + "@" + o.getExecuteOn());
                }
                continue;
            }
            DailyOrderRouter.RouteDecision route = router.decide();
            if (!route.simulatedFillAllowed()) {
                finish(o, OrderStatus.BLOCKED, route.reason());
                c.blocked++;
                continue;
            }
            if (o.getSide() == OrderSide.SELL) {
                fillSell(o, bar, route, c);
            } else {
                fillBuy(o, bar, route, c);
            }
        }
    }

    private void fillSell(StrategyOrder o, DailyBar bar, DailyOrderRouter.RouteDecision route, Counters c) {
        StrategyPosition p = o.getPositionId() == null ? null : positions.findById(o.getPositionId()).orElse(null);
        if (p == null) {
            p = positions.findFirstByStrategyIdAndSymbolAndStatus(ID, o.getSymbol(), PositionStatus.OPEN).orElse(null);
        }
        if (p == null || p.getStatus() != PositionStatus.OPEN || !ID.equals(p.getStrategyId())) {
            finish(o, OrderStatus.CANCELLED, "CANCELLED: no open PKJ-025 position for " + o.getSymbol());
            return;
        }
        double price = round4(Math.max(0.01, bar.open() - props.getSlippagePerShare()));
        int qty = p.getQuantity();
        double commission = round2((p.getEntryPrice() * qty + price * qty) * props.getCommissionPct() / 100.0);
        p.setStatus(PositionStatus.CLOSED);
        p.setExitDate(bar.date());
        p.setExitPrice(price);
        p.setExitOrderId(o.getId());
        p.setCommission(commission);
        p.setRealizedPnl(round2((price - p.getEntryPrice()) * qty - commission));
        p.setUpdatedAt(Instant.now());
        positions.save(p);
        o.setQuantity(qty);
        o.setFillPrice(price);
        o.setFilledAt(Instant.now());
        o.setExecutionSource(DailyOrderRouter.SIMULATED);
        o.setPositionId(p.getId());
        finish(o, OrderStatus.FILLED, route.reason());
        c.fills++;
    }

    private void fillBuy(StrategyOrder o, DailyBar bar, DailyOrderRouter.RouteDecision route, Counters c) {
        if (positions.findFirstByStrategyIdAndSymbolAndStatus(ID, o.getSymbol(), PositionStatus.OPEN).isPresent()) {
            finish(o, OrderStatus.CANCELLED, "CANCELLED: already holding " + o.getSymbol() + " (one position per symbol)");
            return;
        }
        long open = positions.countByStrategyIdAndStatus(ID, PositionStatus.OPEN);
        if (open >= props.getMaxOpenPositions()) {
            finish(o, OrderStatus.BLOCKED, "BLOCKED: max open positions " + props.getMaxOpenPositions() + " reached");
            c.blocked++;
            return;
        }
        Account acct = account();
        double price = round4(bar.open() + props.getSlippagePerShare());
        double commissionRate = props.getCommissionPct() / 100.0;
        int bySize = (int) Math.floor(acct.equity() * props.getPositionPctOfEquity() / 100.0 / price);
        int byCash = (int) Math.floor(acct.cash() / (price * (1.0 + commissionRate)));
        int qty = Math.min(bySize, byCash);
        if (qty < 1) {
            finish(o, OrderStatus.BLOCKED, String.format(Locale.ROOT,
                    "BLOCKED: insufficient capital (cash %.2f, equity %.2f, price %.4f)", acct.cash(), acct.equity(), price));
            c.blocked++;
            return;
        }
        StrategyPosition p = new StrategyPosition();
        p.setStrategyId(ID);
        p.setSymbol(o.getSymbol());
        p.setStatus(PositionStatus.OPEN);
        p.setEntrySignalDate(o.getSignalDate());
        p.setEntryDate(bar.date());
        p.setEntryPrice(price);
        p.setQuantity(qty);
        p.setEntryOrderId(o.getId());
        // Entry-time information only: the new position is valued at its fill price until this session's close
        // is evaluated, so later buys in the same morning are sized without the (future) same-day close.
        p.setLastClose(price);
        p.setLastMarkDate(bar.date());
        p.setCreatedAt(Instant.now());
        p.setUpdatedAt(Instant.now());
        positions.save(p);
        o.setQuantity(qty);
        o.setFillPrice(price);
        o.setFilledAt(Instant.now());
        o.setExecutionSource(DailyOrderRouter.SIMULATED);
        o.setPositionId(p.getId());
        finish(o, OrderStatus.FILLED, route.reason());
        c.fills++;
    }

    private void finish(StrategyOrder o, OrderStatus status, String reason) {
        o.setStatus(status);
        o.setRouteDecision(trim(reason, 400));
        o.setUpdatedAt(Instant.now());
        orders.save(o);
    }

    // ------------------------------------------------------------------ close (signals)

    private boolean evaluateSession(LocalDate s, Map<String, List<DailyBar>> data, Set<String> universe,
                                    Counters c, String origin, StrategyRunState state) {
        List<StrategyOrder> pending = orders.findByStrategyIdAndStatusOrderByExecuteOnAscIdAsc(ID, OrderStatus.PENDING_NEXT_OPEN);
        Set<String> pendingSell = new HashSet<>();
        Set<String> pendingAny = new HashSet<>();
        long pendingBuys = 0;
        for (StrategyOrder o : pending) {
            pendingAny.add(o.getSymbol());
            if (o.getSide() == OrderSide.SELL) {
                pendingSell.add(o.getSymbol());
            } else {
                pendingBuys++;
            }
        }
        List<StrategyPosition> open = positions.findByStrategyIdAndStatusOrderBySymbolAsc(ID, PositionStatus.OPEN);
        Set<String> held = new HashSet<>(pendingAny);
        for (StrategyPosition p : open) {
            held.add(p.getSymbol());
            Pkj025Strategy.ExitEvaluation ex = strategy.evaluateExit(upTo(data.get(p.getSymbol()), s), p.getEntryDate(), s);
            if (Pkj025Strategy.MISSING_CANDLE.equals(ex.status())) {
                c.missing.add(p.getSymbol() + "@" + s);
                continue;
            }
            p.setLastClose(ex.close());
            p.setLastMarkDate(s);
            p.setUpdatedAt(Instant.now());
            positions.save(p);
            if (pendingSell.contains(p.getSymbol()) || !ex.exit()) {
                continue;
            }
            String key = key(p.getSymbol(), s, SignalType.EXIT);
            if (signals.existsByIdempotencyKey(key)) {
                continue;
            }
            StrategySignal sig = newSignal(p.getSymbol(), s, SignalType.EXIT, SignalStatus.QUEUED, ex.reason(), key, origin);
            sig.setClosePrice(ex.close());
            sig.setSmaExit(nan(ex.smaExit()));
            signals.save(sig);
            p.setExitSignalDate(s);
            p.setExitReason(ex.reason());
            positions.save(p);
            queueOrder(sig, OrderSide.SELL, p.getId(), origin);
            c.exits++;
        }

        String benchSym = norm(props.getBenchmarkSymbol());
        List<DailyBar> benchBars = upTo(data.get(benchSym), s);
        Pkj025Strategy.BenchmarkEvaluation bench = strategy.evaluateBenchmark(benchBars, s);
        boolean active = selection.isActive(ID);
        if (!"OK".equals(bench.status())) {
            c.benchmarkStatus = bench.status() + " for " + benchSym + " on " + s + ": no entries";
            recordBenchmark(s, benchSym, benchBars, bench, active, List.of(), origin);
            // A missing benchmark candle stops the run here so the session is retried when the data arrives.
            return !Pkj025Strategy.BENCHMARK_MISSING.equals(bench.status());
        }
        c.benchmarkStatus = "OK " + benchSym + " SMA" + props.getBenchmarkSmaLength()
                + (Boolean.TRUE.equals(bench.rising()) ? " rising" : " not rising (entries blocked)") + " on " + s;
        if (!active) {
            c.note = "PKJ-025 is not the active strategy: exits only";
            recordBenchmark(s, benchSym, benchBars, bench, false, List.of(), origin);
            return true;
        }
        if (!Boolean.TRUE.equals(bench.rising())) {
            // Observability only: record the setups the filter blocked. Nothing is queued.
            List<StrategyBlockedSetup> blocked = blockedByBenchmark(s, data, universe, held, origin);
            c.benchmarkBlocked += blocked.size();
            recordBenchmark(s, benchSym, benchBars, bench, true, blocked, origin);
            if (!blocked.isEmpty()) {
                log.info("PKJ-025 {}: {} SMA{} not rising; {} eligible setup(s) blocked: {}", s, benchSym,
                        props.getBenchmarkSmaLength(), blocked.size(), trim(blockedSymbolList(blocked), 300));
            }
            return true;
        }
        recordBenchmark(s, benchSym, benchBars, bench, true, List.of(), origin);
        record Candidate(String symbol, Pkj025Strategy.EntryEvaluation eval) {
        }
        List<Candidate> candidates = new ArrayList<>();
        for (String sym : universe) {
            if (held.contains(sym)) {
                continue;
            }
            Pkj025Strategy.EntryEvaluation en = strategy.evaluateEntry(upTo(data.get(sym), s), s, bench);
            if (Pkj025Strategy.MISSING_CANDLE.equals(en.status())) {
                c.missing.add(sym + "@" + s);
                continue;
            }
            c.evaluated++;
            if (en.entry()) {
                candidates.add(new Candidate(sym, en));
            }
        }
        candidates.sort(Comparator.comparingDouble((Candidate x) -> x.eval().rsi()).thenComparing(Candidate::symbol));
        long openCount = positions.countByStrategyIdAndStatus(ID, PositionStatus.OPEN);
        long slots = props.getMaxOpenPositions() - openCount - pendingBuys;
        for (Candidate cand : candidates) {
            String key = key(cand.symbol(), s, SignalType.ENTRY);
            if (signals.existsByIdempotencyKey(key)) {
                continue;
            }
            boolean queue = slots > 0;
            StrategySignal sig = newSignal(cand.symbol(), s, SignalType.ENTRY,
                    queue ? SignalStatus.QUEUED : SignalStatus.SKIPPED_MAX_POSITIONS,
                    queue ? "RSI2_DIP_IN_UPTREND" : "max open positions reached", key, origin);
            sig.setClosePrice(cand.eval().close());
            sig.setRsi(nan(cand.eval().rsi()));
            sig.setSmaTrend(nan(cand.eval().smaTrend()));
            sig.setSmaExit(nan(cand.eval().smaExit()));
            sig.setBenchmarkRising(cand.eval().benchmarkRising());
            signals.save(sig);
            if (queue) {
                queueOrder(sig, OrderSide.BUY, null, origin);
                slots--;
                c.entries++;
            } else {
                c.skippedMax++;
            }
        }
        return true;
    }

    private StrategySignal newSignal(String sym, LocalDate s, SignalType type, SignalStatus status, String reason,
                                     String key, String origin) {
        StrategySignal sig = new StrategySignal();
        sig.setStrategyId(ID);
        sig.setSymbol(sym);
        sig.setSignalDate(s);
        sig.setSignalType(type);
        sig.setStatus(status);
        sig.setReason(reason);
        sig.setIdempotencyKey(key);
        sig.setOrigin(origin);
        sig.setCreatedAt(Instant.now());
        return sig;
    }

    private void queueOrder(StrategySignal sig, OrderSide side, Long positionId, String origin) {
        String key = sig.getIdempotencyKey() + "|" + side;
        if (orders.existsByIdempotencyKey(key)) {
            return;
        }
        StrategyOrder o = new StrategyOrder();
        o.setStrategyId(ID);
        o.setSymbol(sig.getSymbol());
        o.setSide(side);
        o.setStatus(OrderStatus.PENDING_NEXT_OPEN);
        o.setSignalId(sig.getId());
        o.setSignalDate(sig.getSignalDate());
        o.setExecuteOn(nextTradingDay(sig.getSignalDate()));
        o.setPositionId(positionId);
        o.setIdempotencyKey(key);
        o.setOrigin(origin);
        o.setRouteDecision("QUEUED for next session open");
        o.setCreatedAt(Instant.now());
        o.setUpdatedAt(Instant.now());
        orders.save(o);
    }

    static String key(String symbol, LocalDate session, SignalType type) {
        return ID + "|" + symbol + "|" + session + "|" + type;
    }

    // ------------------------------------------------------------------ switching

    /** Leaving PKJ-025 cancels its queued entries; open positions and their exits stay managed by PKJ-025. */
    @Override
    @Transactional
    public void onStrategySwitch(String fromStrategyId, String toStrategyId) {
        if (!ID.equals(fromStrategyId)) {
            return;
        }
        int cancelled = 0;
        for (StrategyOrder o : orders.findByStrategyIdAndStatusOrderByExecuteOnAscIdAsc(ID, OrderStatus.PENDING_NEXT_OPEN)) {
            if (o.getSide() == OrderSide.BUY) {
                finish(o, OrderStatus.CANCELLED, "CANCELLED: active strategy switched to " + toStrategyId);
                cancelled++;
            }
        }
        log.info("PKJ-025 deactivated (now {}): cancelled {} pending entries; open positions keep exit management",
                toStrategyId, cancelled);
    }

    // ------------------------------------------------------------------ read models

    record Account(double equity, double cash, double realized, double unrealized, double grossValue) {
    }

    Account account() {
        double realized = 0;
        for (StrategyPosition p : positions.findByStrategyIdAndStatusOrderByExitDateDescIdDesc(ID, PositionStatus.CLOSED)) {
            realized += p.getRealizedPnl() == null ? 0 : p.getRealizedPnl();
        }
        double cost = 0;
        double value = 0;
        for (StrategyPosition p : positions.findByStrategyIdAndStatusOrderBySymbolAsc(ID, PositionStatus.OPEN)) {
            cost += p.getEntryPrice() * p.getQuantity();
            value += (p.getLastClose() != null ? p.getLastClose() : p.getEntryPrice()) * p.getQuantity();
        }
        double cash = props.getInitialEquity() + realized - cost;
        return new Account(cash + value, cash, realized, value - cost, value);
    }

    @Transactional(readOnly = true)
    public Pkj025Dtos.Dashboard dashboard() {
        StrategyRunState st = runStates.findById(ID).orElse(null);
        List<StrategyOrder> pending = orders.findByStrategyIdAndStatusOrderByExecuteOnAscIdAsc(ID, OrderStatus.PENDING_NEXT_OPEN);
        Map<String, StrategyOrder> pendingSell = new HashMap<>();
        int pendingBuys = 0;
        for (StrategyOrder o : pending) {
            if (o.getSide() == OrderSide.SELL) {
                pendingSell.put(o.getSymbol(), o);
            } else {
                pendingBuys++;
            }
        }
        List<Pkj025Dtos.OpenPositionDto> open = new ArrayList<>();
        for (StrategyPosition p : positions.findByStrategyIdAndStatusOrderBySymbolAsc(ID, PositionStatus.OPEN)) {
            double mark = p.getLastClose() != null ? p.getLastClose() : p.getEntryPrice();
            double mv = mark * p.getQuantity();
            double upnl = (mark - p.getEntryPrice()) * p.getQuantity();
            StrategyOrder exit = pendingSell.get(p.getSymbol());
            int held = p.getLastMarkDate() == null ? 0 : tradingDaysBetween(p.getEntryDate(), p.getLastMarkDate()) + 1;
            open.add(new Pkj025Dtos.OpenPositionDto(p.getId(), p.getSymbol(), p.getEntryDate(), p.getEntryPrice(),
                    p.getQuantity(), p.getLastClose(), p.getLastMarkDate(), round2(mv), round2(upnl),
                    round2(upnl / (p.getEntryPrice() * p.getQuantity()) * 100.0), held, exit != null,
                    exit != null ? p.getExitReason() : null, exit != null ? exit.getExecuteOn() : null));
        }
        List<Pkj025Dtos.ClosedTradeDto> closed = new ArrayList<>();
        int wins = 0;
        double grossWin = 0;
        double grossLoss = 0;
        double realized = 0;
        for (StrategyPosition p : positions.findByStrategyIdAndStatusOrderByExitDateDescIdDesc(ID, PositionStatus.CLOSED)) {
            double pnl = p.getRealizedPnl() == null ? 0 : p.getRealizedPnl();
            realized += pnl;
            if (pnl > 0) {
                wins++;
                grossWin += pnl;
            } else {
                grossLoss += -pnl;
            }
            closed.add(new Pkj025Dtos.ClosedTradeDto(p.getId(), p.getSymbol(), p.getEntryDate(), p.getEntryPrice(),
                    p.getExitDate(), p.getExitPrice() == null ? 0 : p.getExitPrice(), p.getQuantity(), p.getExitReason(),
                    pnl, round2(pnl / (p.getEntryPrice() * p.getQuantity()) * 100.0), p.getEntryOrderId(), p.getExitOrderId()));
        }
        Account acct = account();
        int n = closed.size();
        Double pf = grossLoss > 0 ? round2(grossWin / grossLoss) : null;
        Pkj025Dtos.PerformanceDto perf = new Pkj025Dtos.PerformanceDto(n, wins, n - wins,
                n == 0 ? 0 : round2(100.0 * wins / n), pf, round2(realized), round2(acct.unrealized()),
                n == 0 ? 0 : round2(realized / n), round2(acct.equity()), props.getInitialEquity(),
                round2((acct.equity() / props.getInitialEquity() - 1.0) * 100.0));
        Pkj025Dtos.ExposureDto exposure = new Pkj025Dtos.ExposureDto(open.size(), props.getMaxOpenPositions(),
                round2(acct.grossValue()), acct.equity() == 0 ? 0 : round2(acct.grossValue() / acct.equity() * 100.0),
                round2(acct.cash()), pendingBuys, pendingSell.size());
        LocalDate lastSession = st == null ? null : st.getLastEvaluatedSession();
        List<StrategySignal> current = lastSession == null ? List.of()
                : signals.findByStrategyIdAndSignalDateOrderBySymbolAsc(ID, lastSession);
        List<Pkj025Dtos.ClosedTradeDto> recentClosed = closed.size() > 100 ? closed.subList(0, 100) : closed;
        return new Pkj025Dtos.Dashboard(strategy.descriptor(), selection.isActive(ID), selection.activeStrategyId(),
                "1D", router.decide().simulatedFillAllowed() ? "SIMULATOR" : "BLOCKED (no simulator fills)",
                st, lastSession, current, pending, open, open.stream().filter(Pkj025Dtos.OpenPositionDto::exitCandidate).toList(),
                recentClosed, perf, exposure, orders.findTop100ByStrategyIdOrderByIdDesc(ID));
    }

    @Transactional(readOnly = true)
    public Pkj025Dtos.Evidence evidence() {
        return new Pkj025Dtos.Evidence(signals.countByStrategyId(ID), orders.countByStrategyId(ID),
                orders.countByStrategyIdAndStatus(ID, OrderStatus.PENDING_NEXT_OPEN),
                orders.countByStrategyIdAndStatus(ID, OrderStatus.FILLED),
                orders.countByStrategyIdAndStatus(ID, OrderStatus.BLOCKED),
                orders.countByStrategyIdAndStatus(ID, OrderStatus.CANCELLED),
                positions.countByStrategyId(ID),
                positions.countByStrategyIdAndStatus(ID, PositionStatus.OPEN),
                positions.countByStrategyIdAndStatus(ID, PositionStatus.CLOSED),
                runStates.findById(ID).orElse(null), selection.activeStrategyId());
    }

    // ------------------------------------------------------------------ benchmark observability

    /** Eligible setups (trend and RSI rules pass, symbol not held) on a session where the benchmark filter is off. */
    private List<StrategyBlockedSetup> blockedByBenchmark(LocalDate s, Map<String, List<DailyBar>> data, Set<String> universe,
                                                          Set<String> held, String origin) {
        record Setup(String symbol, Pkj025Strategy.EntryEvaluation eval) {
        }
        List<Setup> setups = new ArrayList<>();
        for (String sym : universe) {
            if (held.contains(sym)) {
                continue;
            }
            Pkj025Strategy.EntryEvaluation en = strategy.evaluateEntry(upTo(data.get(sym), s), s,
                    new Pkj025Strategy.BenchmarkEvaluation("OK", Boolean.TRUE, Double.NaN, Double.NaN));
            if (en.entry()) {
                setups.add(new Setup(sym, en));
            }
        }
        setups.sort(Comparator.comparingDouble((Setup x) -> x.eval().rsi()).thenComparing(Setup::symbol));
        List<StrategyBlockedSetup> out = new ArrayList<>();
        for (Setup st : setups) {
            if (blockedSetups.existsByStrategyIdAndSessionDateAndSymbol(ID, s, st.symbol())) {
                out.addAll(blockedSetups.findByStrategyIdAndSessionDateOrderByRsiAscSymbolAsc(ID, s).stream()
                        .filter(b -> b.getSymbol().equals(st.symbol())).toList());
                continue;
            }
            StrategyBlockedSetup b = new StrategyBlockedSetup();
            b.setStrategyId(ID);
            b.setSessionDate(s);
            b.setSymbol(st.symbol());
            b.setClosePrice(nan(st.eval().close()));
            b.setRsi(nan(st.eval().rsi()));
            b.setSmaTrend(nan(st.eval().smaTrend()));
            b.setReason("BENCHMARK_NOT_RISING");
            b.setOrigin(trim(origin, 16));
            b.setCreatedAt(Instant.now());
            out.add(blockedSetups.save(b));
        }
        return out;
    }

    private void recordBenchmark(LocalDate s, String benchSym, List<DailyBar> benchBars,
                                 Pkj025Strategy.BenchmarkEvaluation bench, boolean active,
                                 List<StrategyBlockedSetup> blocked, String origin) {
        StrategyBenchmarkSession row = benchmarkSessions.findByStrategyIdAndSessionDate(ID, s)
                .orElseGet(StrategyBenchmarkSession::new);
        row.setStrategyId(ID);
        row.setSessionDate(s);
        row.setBenchmarkSymbol(benchSym);
        DailyBar last = benchBars.isEmpty() ? null : benchBars.get(benchBars.size() - 1);
        row.setBenchmarkClose(last != null && last.date().equals(s) ? last.close() : null);
        row.setSma(nan(bench.sma()));
        row.setSmaLookback(nan(bench.smaLookback()));
        row.setSmaLength(props.getBenchmarkSmaLength());
        row.setLookbackSessions(props.getBenchmarkSlopeLookback());
        row.setStatus(bench.status());
        row.setPassed(bench.rising());
        row.setStrategyActive(active);
        row.setBlockedSetups(blocked.size());
        row.setBlockedSymbols(blocked.isEmpty() ? null : trim(blockedSymbolList(blocked), 1000));
        row.setOrigin(trim(origin, 16));
        row.setUpdatedAt(Instant.now());
        benchmarkSessions.save(row);
    }

    private static String blockedSymbolList(List<StrategyBlockedSetup> blocked) {
        List<String> parts = new ArrayList<>();
        for (StrategyBlockedSetup b : blocked) {
            parts.add(b.getSymbol());
        }
        return String.join(",", parts);
    }

    /** Per-session benchmark filter history with the setups it blocked. Without dates: the latest 60 sessions. */
    @Transactional(readOnly = true)
    public List<Pkj025Dtos.BenchmarkSessionDto> benchmarkHistory(LocalDate from, LocalDate to) {
        List<StrategyBenchmarkSession> rows;
        if (from == null && to == null) {
            rows = new ArrayList<>(benchmarkSessions.findTop60ByStrategyIdOrderBySessionDateDesc(ID));
            rows.sort(Comparator.comparing(StrategyBenchmarkSession::getSessionDate));
        } else {
            rows = benchmarkSessions.findByStrategyIdAndSessionDateBetweenOrderBySessionDateAsc(ID,
                    from != null ? from : LocalDate.of(1900, 1, 1), to != null ? to : LocalDate.of(2999, 12, 31));
        }
        if (rows.isEmpty()) {
            return List.of();
        }
        Map<LocalDate, List<Pkj025Dtos.BlockedSetupDto>> bySession = new HashMap<>();
        for (Pkj025Dtos.BlockedSetupDto b : blockedSetups(rows.get(0).getSessionDate(), rows.get(rows.size() - 1).getSessionDate())) {
            bySession.computeIfAbsent(b.sessionDate(), k -> new ArrayList<>()).add(b);
        }
        List<Pkj025Dtos.BenchmarkSessionDto> out = new ArrayList<>();
        for (StrategyBenchmarkSession r : rows) {
            out.add(new Pkj025Dtos.BenchmarkSessionDto(r.getSessionDate(), r.getBenchmarkSymbol(), r.getStatus(),
                    r.getPassed(), r.getBenchmarkClose(), r.getSma(), r.getSmaLookback(), r.getSmaLength(),
                    r.getLookbackSessions(), r.getStrategyActive(), r.getBlockedSetups() == null ? 0 : r.getBlockedSetups(),
                    bySession.getOrDefault(r.getSessionDate(), List.of())));
        }
        return out;
    }

    /** Setups blocked by the benchmark filter in [from, to] (defaults: all history). */
    @Transactional(readOnly = true)
    public List<Pkj025Dtos.BlockedSetupDto> blockedSetups(LocalDate from, LocalDate to) {
        List<Pkj025Dtos.BlockedSetupDto> out = new ArrayList<>();
        for (StrategyBlockedSetup b : blockedSetups.findByStrategyIdAndSessionDateBetweenOrderBySessionDateAscRsiAscSymbolAsc(ID,
                from != null ? from : LocalDate.of(1900, 1, 1), to != null ? to : LocalDate.of(2999, 12, 31))) {
            out.add(new Pkj025Dtos.BlockedSetupDto(b.getSessionDate(), b.getSymbol(), b.getClosePrice(), b.getRsi(),
                    b.getSmaTrend(), b.getReason()));
        }
        return out;
    }

    // ------------------------------------------------------------------ data helpers

    Set<String> universe() {
        List<String> raw = props.getUniverse() != null && !props.getUniverse().isEmpty()
                ? props.getUniverse() : candles.findSymbolsWithAtLeastDays(props.getMinHistoryBars());
        Set<String> excluded = new HashSet<>();
        props.getExcludedSymbols().forEach(x -> excluded.add(norm(x)));
        Set<String> out = new TreeSet<>();
        for (String s : raw) {
            String n = norm(s);
            if (!n.isEmpty() && !excluded.contains(n)) {
                out.add(n);
            }
        }
        return out;
    }

    private List<DailyBar> load(String sym, LocalDate from, LocalDate to) {
        List<DailyBar> out = new ArrayList<>();
        for (DailyCandle dc : candles.findBySymbolAndDateBetweenOrderByDateAsc(sym, from, to)) {
            if (dc.getDate() == null || dc.getOpen() == null || dc.getClose() == null) {
                continue;
            }
            out.add(new DailyBar(dc.getDate(), dc.getOpen().doubleValue(),
                    dc.getHigh() == null ? Double.NaN : dc.getHigh().doubleValue(),
                    dc.getLow() == null ? Double.NaN : dc.getLow().doubleValue(),
                    dc.getClose().doubleValue()));
        }
        return out;
    }

    static List<DailyBar> upTo(List<DailyBar> bars, LocalDate session) {
        if (bars == null || bars.isEmpty()) {
            return List.of();
        }
        int lo = 0;
        int hi = bars.size();
        while (lo < hi) {
            int mid = (lo + hi) >>> 1;
            if (bars.get(mid).date().isAfter(session)) {
                hi = mid;
            } else {
                lo = mid + 1;
            }
        }
        return bars.subList(0, lo);
    }

    private static DailyBar barOn(Map<String, List<DailyBar>> data, String sym, LocalDate date) {
        List<DailyBar> upto = upTo(data.get(sym), date);
        if (upto.isEmpty()) {
            return null;
        }
        DailyBar last = upto.get(upto.size() - 1);
        return last.date().equals(date) ? last : null;
    }

    private int tradingDaysBetween(LocalDate from, LocalDate to) {
        int n = 0;
        for (LocalDate d = from.plusDays(1); !d.isAfter(to); d = d.plusDays(1)) {
            if (calendar.isTradingDay(d)) {
                n++;
            }
        }
        return n;
    }

    private static String norm(String s) {
        return s == null ? "" : s.trim().toUpperCase(Locale.ROOT);
    }

    private static Double nan(double v) {
        return Double.isNaN(v) ? null : round4(v);
    }

    private static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    private static double round4(double v) {
        return Math.round(v * 10000.0) / 10000.0;
    }

    private static String trim(String s, int max) {
        return s == null || s.length() <= max ? s : s.substring(0, max);
    }

    private static List<String> limit(List<String> l) {
        return l.size() <= MAX_LISTED_MISSING ? List.copyOf(l) : List.copyOf(l.subList(0, MAX_LISTED_MISSING));
    }

    private static String missingText(List<String> l) {
        if (l.isEmpty()) {
            return null;
        }
        return String.join(",", limit(l)) + (l.size() > MAX_LISTED_MISSING ? " (+" + (l.size() - MAX_LISTED_MISSING) + " more)" : "");
    }

    private static final class Counters {
        int fills;
        int entries;
        int exits;
        int skippedMax;
        int blocked;
        int evaluated;
        int benchmarkBlocked;
        String benchmarkStatus;
        String note;
        final List<String> missing = new ArrayList<>();
    }
}