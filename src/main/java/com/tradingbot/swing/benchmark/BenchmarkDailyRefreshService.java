package com.tradingbot.swing.benchmark;

import com.tradingbot.services.SessionCalendar;
import com.tradingbot.swing.daily.DailyCandle;
import com.tradingbot.swing.loader.IbkrDailyHistoricalLoader;
import com.tradingbot.swing.storage.DailyCandleRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * History-only refresh of SPY/QQQ daily bars.
 * <ul>
 *   <li>Uses {@link IbkrDailyHistoricalLoader} (reqHistoricalData "1 day" TRADES RTH) - no market-data lines, no orders.</li>
 *   <li>Insert-missing only: the loader stores via saveIfAbsent / ON CONFLICT (symbol,date) DO NOTHING; existing rows are never overwritten.</li>
 *   <li>Never connects or reconnects IBKR: if the broker is not connected the run is skipped.</li>
 * </ul>
 */
@Slf4j
@Service
public class BenchmarkDailyRefreshService {

    public static final String DISABLED = "SKIPPED_DISABLED";
    public static final String NOT_CONNECTED = "SKIPPED_IBKR_NOT_CONNECTED";
    public static final String NOT_TRADING_DAY = "SKIPPED_NOT_TRADING_DAY";
    public static final String SESSION_OPEN = "SKIPPED_SESSION_NOT_FINISHED";
    /** Minutes after the close before a daily bar is considered settled. */
    public static final int SETTLE_MINUTES = 15;
    public static final String STARTED = "STARTED";
    public static final String PARTIAL = "PARTIAL";
    public static final String FAILED = "FAILED_TO_START";

    private final BenchmarkDailyRefreshProperties properties;
    private final IbkrDailyHistoricalLoader loader;
    private final DailyCandleRepository repository;
    private final Clock clock;
    private final SessionCalendar calendar;

    private final Map<String, SymbolStatus> symbolStatus = new ConcurrentHashMap<>();
    private volatile RunResult lastRun;

    @org.springframework.beans.factory.annotation.Autowired
    public BenchmarkDailyRefreshService(BenchmarkDailyRefreshProperties properties,
                                        IbkrDailyHistoricalLoader loader,
                                        DailyCandleRepository repository,
                                        SessionCalendar calendar) {
        this(properties, loader, repository, Clock.systemUTC(), calendar);
    }

    BenchmarkDailyRefreshService(BenchmarkDailyRefreshProperties properties,
                                 IbkrDailyHistoricalLoader loader,
                                 DailyCandleRepository repository,
                                 Clock clock,
                                 SessionCalendar calendar) {
        this.properties = properties;
        this.loader = loader;
        this.repository = repository;
        this.clock = clock;
        this.calendar = calendar;
    }

    /** Runs only when {@code swing.benchmark-refresh.enabled=true}. */
    public RunResult refresh(String trigger) {
        Instant now = clock.instant();
        if (!properties.isEnabled()) {
            return record(new RunResult(trigger, now, DISABLED, List.of(), List.of(), "swing.benchmark-refresh.enabled=false"));
        }
        // Explicit America/New_York, independent of the JVM/OS zone.
        ZonedDateTime nowEt = now.atZone(SessionCalendar.MARKET_ZONE);
        LocalDate today = nowEt.toLocalDate();
        if ("SCHEDULED".equals(trigger) && !calendar.isTradingDay(today)) {
            return record(new RunResult(trigger, now, NOT_TRADING_DAY, List.of(), List.of(), "weekend/holiday " + today));
        }
        java.time.LocalTime close = calendar.closeTime(today);
        if (close != null && nowEt.toLocalTime().isBefore(close.plusMinutes(SETTLE_MINUTES))
                && !nowEt.toLocalTime().isBefore(SessionCalendar.OPEN)) {
            // never persist a partial daily bar: insert-missing would keep it forever
            return record(new RunResult(trigger, now, SESSION_OPEN, List.of(), List.of(),
                    "session closes " + close + " ET (+" + SETTLE_MINUTES + " min settle)"));
        }
        if (!loader.canRequest()) {
            log.warn("Benchmark daily refresh skipped: IBKR not connected (no reconnect attempted)");
            return record(new RunResult(trigger, now, NOT_CONNECTED, List.of(), List.of(), "IBKR not connected"));
        }
        List<String> started = new ArrayList<>();
        List<String> failed = new ArrayList<>();
        for (String raw : properties.getSymbols()) {
            if (raw == null || raw.isBlank()) continue;
            String sym = raw.trim().toUpperCase(Locale.ROOT);
            Optional<IbkrDailyHistoricalLoader.DailyLoadJob> job = loader.startLoad(sym, inserted -> onComplete(sym, inserted));
            if (job.isPresent()) {
                started.add(sym);
                symbolStatus.put(sym, new SymbolStatus(sym, "REQUESTED", now, null, null, latestDate(sym)));
            } else {
                failed.add(sym);
                symbolStatus.put(sym, new SymbolStatus(sym, FAILED, now, null, null, latestDate(sym)));
            }
        }
        String outcome = failed.isEmpty() ? STARTED : (started.isEmpty() ? FAILED : PARTIAL);
        log.info("Benchmark daily refresh {}: started={} failed={}", outcome, started, failed);
        return record(new RunResult(trigger, now, outcome, List.copyOf(started), List.copyOf(failed), null));
    }

    void onComplete(String symbol, int inserted) {
        SymbolStatus prev = symbolStatus.get(symbol);
        Instant requested = prev != null ? prev.lastRequestedAt() : null;
        LocalDate latest = latestDate(symbol);
        symbolStatus.put(symbol, new SymbolStatus(symbol, "COMPLETED", requested, clock.instant(), inserted, latest));
        log.info("Benchmark daily refresh {}: inserted {} missing bars, latest {}", symbol, inserted, latest);
    }

    private LocalDate latestDate(String symbol) {
        try {
            return repository.findTopBySymbolOrderByDateDesc(symbol).map(DailyCandle::getDate).orElse(null);
        } catch (RuntimeException e) {
            return null;
        }
    }

    private RunResult record(RunResult r) {
        lastRun = r;
        return r;
    }

    public Status status() {
        Map<String, SymbolStatus> copy = new LinkedHashMap<>();
        for (String raw : properties.getSymbols()) {
            String sym = raw.trim().toUpperCase(Locale.ROOT);
            SymbolStatus s = symbolStatus.get(sym);
            copy.put(sym, s != null ? s : new SymbolStatus(sym, "NEVER_RUN", null, null, null, latestDate(sym)));
        }
        return new Status(properties.isEnabled(), properties.getCron(), properties.getZone(), lastRun, List.copyOf(copy.values()));
    }

    public record RunResult(String trigger, Instant at, String outcome, List<String> started, List<String> failed, String message) {
    }

    public record SymbolStatus(String symbol, String state, Instant lastRequestedAt, Instant lastCompletedAt,
                               Integer lastInserted, LocalDate latestBarDate) {
    }

    public record Status(boolean enabled, String cron, String zone, RunResult lastRun, List<SymbolStatus> symbols) {
    }
}