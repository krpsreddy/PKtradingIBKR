package com.tradingbot.swing.scanner;

import com.tradingbot.config.SwingDailyProperties;
import com.tradingbot.services.TradingSymbolService;
import com.tradingbot.swing.portfolio.SwingPortfolioService;
import com.tradingbot.swing.validation.SwingPredictionCaptureService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicReference;

/** Phase 226 — operational swing scanner (ranked longs + shorts). */
@Slf4j
@Service
public class DailySwingScannerService {

    private static final long HTTP_REFRESH_WAIT_SEC = 90;
    private static final long SCHEDULED_REFRESH_WAIT_MIN = 15;

    private final SwingDailyProperties properties;
    private final DailySymbolIntelligenceEngine intelligenceEngine;
    private final TradingSymbolService tradingSymbolService;
    private final SwingPredictionCaptureService predictionCaptureService;
    private final SwingPortfolioService swingPortfolioService;

    private final AtomicReference<ScanCache> cache = new AtomicReference<>();
    private final Object refreshLock = new Object();
    private volatile CompletableFuture<DailySwingDtos.DailySwingScanSnapshotDto> refreshFuture;

    public DailySwingScannerService(
            SwingDailyProperties properties,
            DailySymbolIntelligenceEngine intelligenceEngine,
            TradingSymbolService tradingSymbolService,
            SwingPredictionCaptureService predictionCaptureService,
            @Lazy SwingPortfolioService swingPortfolioService
    ) {
        this.properties = properties;
        this.intelligenceEngine = intelligenceEngine;
        this.tradingSymbolService = tradingSymbolService;
        this.predictionCaptureService = predictionCaptureService;
        this.swingPortfolioService = swingPortfolioService;
    }

    public DailySwingDtos.DailySwingListDto longs(int limit) {
        ensureLoaded();
        ScanCache c = cache.get();
        if (c == null) {
            return emptyList("LONG");
        }
        List<DailySwingOpportunity> rows = c.longs().stream().limit(Math.max(1, limit)).toList();
        return new DailySwingDtos.DailySwingListDto("LONG", c.refreshedAt(), rows.size(), rows);
    }

    public DailySwingDtos.DailySwingListDto shorts(int limit) {
        ensureLoaded();
        ScanCache c = cache.get();
        if (c == null) {
            return emptyList("SHORT");
        }
        List<DailySwingOpportunity> rows = c.shorts().stream().limit(Math.max(1, limit)).toList();
        return new DailySwingDtos.DailySwingListDto("SHORT", c.refreshedAt(), rows.size(), rows);
    }

    public SwingTradePlanResponse tradePlan(String symbol) {
        DailySwingOpportunity row = symbol(symbol);
        if (row == null) {
            return null;
        }
        boolean longSide = row.dailyLongGrade() != DailyLongGrade.AVOID
                && row.longEntryState() != null
                && row.longEntryState() != EntryState.AVOID;
        boolean shortSide = row.dailyShortGrade().actionable()
                && row.putEntryState() != null
                && row.putEntryState().actionable();
        if (longSide && (!shortSide || row.finalRankScore() >= 0)) {
            return SwingTradePlanResponse.from(row, true);
        }
        if (shortSide) {
            return SwingTradePlanResponse.from(row, false);
        }
        return SwingTradePlanResponse.from(row, longSide);
    }

    public DailySwingOpportunity symbol(String symbol) {
        String sym = symbol.toUpperCase();
        String sector = tradingSymbolService.findScanEnabled().stream()
                .filter(t -> t.getSymbol() != null && sym.equalsIgnoreCase(t.getSymbol()))
                .findFirst()
                .map(t -> t.getSector() != null ? t.getSector() : "—")
                .orElse("—");
        return intelligenceEngine.evaluate(sym, sector).orElse(null);
    }

    /** Cron / discovery — runs heavy scan off the HTTP thread (avoids OSIV connection leak). */
    public DailySwingDtos.DailySwingScanSnapshotDto refresh() {
        return awaitRefresh(SCHEDULED_REFRESH_WAIT_MIN, TimeUnit.MINUTES);
    }

    /** HTTP POST — bounded wait; returns cache if scan still running on slow remote DB. */
    public DailySwingDtos.DailySwingScanSnapshotDto refreshForRequest() {
        return awaitRefresh(HTTP_REFRESH_WAIT_SEC, TimeUnit.SECONDS);
    }

    private DailySwingDtos.DailySwingScanSnapshotDto awaitRefresh(long timeout, TimeUnit unit) {
        if (!properties.isEnabled()) {
            var empty = new DailySwingDtos.DailySwingScanSnapshotDto(
                    LocalDateTime.now(), false, 0, List.of(), List.of());
            cache.set(new ScanCache(LocalDateTime.now(), List.of(), List.of()));
            return empty;
        }
        CompletableFuture<DailySwingDtos.DailySwingScanSnapshotDto> job = startRefreshIfNeeded();
        try {
            return job.get(timeout, unit);
        } catch (TimeoutException ex) {
            log.warn("Daily swing refresh still running after {} {} — returning cached snapshot",
                    timeout, unit.name().toLowerCase());
            return cachedSnapshotDto();
        } catch (Exception ex) {
            log.warn("Daily swing refresh failed: {}", ex.getMessage());
            return cachedSnapshotDto();
        }
    }

    private CompletableFuture<DailySwingDtos.DailySwingScanSnapshotDto> startRefreshIfNeeded() {
        synchronized (refreshLock) {
            if (refreshFuture != null && !refreshFuture.isDone()) {
                return refreshFuture;
            }
            refreshFuture = CompletableFuture.supplyAsync(this::refreshInternal);
            return refreshFuture;
        }
    }

    private DailySwingDtos.DailySwingScanSnapshotDto refreshInternal() {
        List<DailySwingOpportunity> all = intelligenceEngine.evaluateAll();
        List<DailySwingOpportunity> longs = all.stream()
                .filter(o -> o.dailyLongGrade() != DailyLongGrade.AVOID)
                .filter(o -> o.longEntryState() == null || o.longEntryState() != EntryState.AVOID)
                .sorted(OperationalRanking.longComparator())
                .toList();

        List<DailySwingOpportunity> shorts = all.stream()
                .filter(o -> o.dailyShortGrade().actionable())
                .filter(o -> o.putEntryState() != null && o.putEntryState().actionable())
                .sorted(OperationalRanking.shortComparator())
                .toList();

        cache.set(new ScanCache(LocalDateTime.now(), longs, shorts));
        predictionCaptureService.captureFromScan(all);
        try {
            swingPortfolioService.rebuild(null);
        } catch (RuntimeException ex) {
            log.warn("Swing portfolio rebuild skipped: {}", ex.getMessage());
        }
        log.info("Daily swing scanner: {} longs, {} shorts from {} symbols",
                longs.size(), shorts.size(), all.size());

        return new DailySwingDtos.DailySwingScanSnapshotDto(
                LocalDateTime.now(), true, all.size(), longs, shorts);
    }

    private DailySwingDtos.DailySwingScanSnapshotDto cachedSnapshotDto() {
        ScanCache c = cache.get();
        if (c == null) {
            return new DailySwingDtos.DailySwingScanSnapshotDto(
                    LocalDateTime.now(), false, 0, List.of(), List.of());
        }
        return new DailySwingDtos.DailySwingScanSnapshotDto(
                c.refreshedAt(), true, c.longs().size() + c.shorts().size(), c.longs(), c.shorts());
    }

    private void ensureLoaded() {
        if (cache.get() == null) {
            startRefreshIfNeeded();
        }
    }

    private static DailySwingDtos.DailySwingListDto emptyList(String direction) {
        return new DailySwingDtos.DailySwingListDto(direction, LocalDateTime.now(), 0, List.of());
    }

    public List<DailySwingOpportunity> cachedLongs() {
        ScanCache c = cache.get();
        return c != null ? c.longs() : List.of();
    }

    public List<DailySwingOpportunity> cachedShorts() {
        ScanCache c = cache.get();
        return c != null ? c.shorts() : List.of();
    }

    private record ScanCache(LocalDateTime refreshedAt, List<DailySwingOpportunity> longs, List<DailySwingOpportunity> shorts) {
    }
}
