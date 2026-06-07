package com.tradingbot.swing.loader;

import com.tradingbot.config.SwingDailyProperties;
import com.tradingbot.services.TradingSymbolService;
import com.tradingbot.swing.daily.DailyHydrationStatus;
import com.tradingbot.swing.dto.DailyHydrationDtos;
import com.tradingbot.swing.daily.trend.DailyTrendIntelligenceService;
import com.tradingbot.swing.hydration.DailyDiscoveryReadinessService;
import com.tradingbot.swing.hydration.DailyHydrationJobPresenter;
import com.tradingbot.swing.hydration.DailyHydrationJobRepository;
import com.tradingbot.swing.storage.DailyCandleStorageService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Per-symbol and bulk-sequential daily candle hydration (1Y). No automatic startup load.
 */
@Slf4j
@Service
public class DailyHistoryHydrationService {

    private static final ThreadLocal<Boolean> BULK_WORKER = ThreadLocal.withInitial(() -> false);

    private final SwingDailyProperties properties;
    private final TradingSymbolService tradingSymbolService;
    private final DailyCandleStorageService storageService;
    private final IbkrDailyHistoricalLoader ibkrLoader;
    private final FinnhubDailyHistoricalLoader finnhubLoader;
    private final ObjectProvider<DailyTrendIntelligenceService> trendIntelligenceProvider;
    private final DailyHydrationJobRepository jobRepository;
    private final DailyDiscoveryReadinessService readinessService;
    private final DailyHydrationJobPresenter jobPresenter;

    private final Map<String, SymbolState> symbolStates = new ConcurrentHashMap<>();
    private final Map<String, Runnable> completionCallbacks = new ConcurrentHashMap<>();
    private volatile String loadingSymbol;
    private volatile LocalDateTime lastRefreshAt;

    public DailyHistoryHydrationService(SwingDailyProperties properties,
                                        TradingSymbolService tradingSymbolService,
                                        DailyCandleStorageService storageService,
                                        IbkrDailyHistoricalLoader ibkrLoader,
                                        FinnhubDailyHistoricalLoader finnhubLoader,
                                        ObjectProvider<DailyTrendIntelligenceService> trendIntelligenceProvider,
                                        DailyHydrationJobRepository jobRepository,
                                        DailyDiscoveryReadinessService readinessService,
                                        DailyHydrationJobPresenter jobPresenter) {
        this.properties = properties;
        this.tradingSymbolService = tradingSymbolService;
        this.storageService = storageService;
        this.ibkrLoader = ibkrLoader;
        this.finnhubLoader = finnhubLoader;
        this.trendIntelligenceProvider = trendIntelligenceProvider;
        this.jobRepository = jobRepository;
        this.readinessService = readinessService;
        this.jobPresenter = jobPresenter;
    }

    public boolean isHydrationInProgress() {
        return loadingSymbol != null;
    }

    public String loadingSymbol() {
        return loadingSymbol;
    }

    public LocalDateTime lastRefreshAt() {
        return lastRefreshAt;
    }

    public long candleCount(String symbol) {
        return storageService.countForSymbol(symbol.toUpperCase());
    }

    public boolean isSymbolAtTarget(String symbol) {
        return storageService.countForSymbol(symbol.toUpperCase()) >= properties.getTargetTradingDays();
    }

    public List<String> watchlistSymbols() {
        return tradingSymbolService.findScanEnabled().stream()
                .map(s -> s.getSymbol().toUpperCase())
                .distinct()
                .toList();
    }

    public DailyHydrationDtos.DailyHydrationStatusDto status() {
        int target = properties.getTargetTradingDays();
        int readyMin = properties.getDiscoveryReadyMinCandles();
        var readiness = readinessService.readiness();
        List<DailyHydrationDtos.DailyHydrationRowDto> rows = watchlistSymbols().stream()
                .map(sym -> toRow(sym, target, readyMin))
                .sorted(Comparator.comparing(DailyHydrationDtos.DailyHydrationRowDto::status)
                        .thenComparing(DailyHydrationDtos.DailyHydrationRowDto::symbol))
                .toList();
        DailyHydrationDtos.DailyHydrationJobDto activeJob = jobPresenter.activeOrLatestJob().orElse(null);
        return new DailyHydrationDtos.DailyHydrationStatusDto(
                properties.isEnabled(),
                target,
                readyMin,
                rows.size(),
                readiness.symbolsReady(),
                loadingSymbol,
                loadingSymbol != null || isBulkJobActive(),
                lastRefreshAt,
                activeJob,
                rows
        );
    }

    public synchronized DailyHydrationDtos.DailyHydrationLoadResultDto hydrateSymbol(String symbol) {
        if (isBulkJobActive() && !Boolean.TRUE.equals(BULK_WORKER.get())) {
            return rejected(symbol, "Bulk hydration in progress — cancel or wait");
        }
        return hydrateSymbolInternal(symbol.toUpperCase(), null);
    }

    public synchronized DailyHydrationDtos.DailyHydrationLoadResultDto hydrateSymbolForBulk(
            String symbol, Runnable onComplete) {
        BULK_WORKER.set(true);
        try {
            String sym = symbol.toUpperCase();
            if (onComplete != null) {
                completionCallbacks.put(sym, onComplete);
            }
            return hydrateSymbolInternal(sym, onComplete);
        } finally {
            BULK_WORKER.remove();
        }
    }

    public synchronized void forceReleaseLoading(String symbol) {
        String sym = symbol.toUpperCase();
        if (sym.equals(loadingSymbol)) {
            loadingSymbol = null;
        }
        signalCompletion(sym);
    }

    private DailyHydrationDtos.DailyHydrationLoadResultDto hydrateSymbolInternal(String sym, Runnable onComplete) {
        if (!properties.isEnabled()) {
            signalCompletion(sym);
            return rejected(sym, "Daily swing disabled");
        }
        if ("SPY".equals(sym) || "QQQ".equals(sym)) {
            signalCompletion(sym);
            return rejected(sym, "Use per-symbol equity tickers; SPY/QQQ are benchmarks");
        }
        int target = properties.getTargetTradingDays();
        long count = storageService.countForSymbol(sym);
        if (count >= target) {
            clearLoadingState(sym, DailyHydrationStatus.READY, "Already at target", null);
            trendIntelligenceProvider.ifAvailable(t -> t.refreshSymbol(sym));
            signalCompletion(sym);
            return new DailyHydrationDtos.DailyHydrationLoadResultDto(
                    sym, true, "Already loaded", count, DailyHydrationStatus.READY.name());
        }
        if (loadingSymbol != null && !loadingSymbol.equals(sym)) {
            signalCompletion(sym);
            return rejected(sym, "Wait — " + loadingSymbol + " is still loading");
        }
        loadingSymbol = sym;
        setState(sym, DailyHydrationStatus.LOADING, "Requesting daily bars…", null);

        if (ibkrLoader.canRequest()) {
            var job = ibkrLoader.startLoad(sym, saved -> onSymbolLoadComplete(sym, saved, target));
            if (job.isPresent()) {
                return accepted(sym, "IBKR daily request started", count);
            }
        }
        return hydrateViaFinnhubSync(sym, target);
    }

    public void refreshRecentDaysParallel() {
        if (!properties.isEnabled()) {
            return;
        }
        int lookback = properties.getRefreshLookbackDays();
        LocalDate end = com.tradingbot.services.MarketTime.nowLocal().toLocalDate();
        LocalDate start = end.minusDays(lookback);
        List<String> symbols = watchlistSymbols();
        log.info("Parallel daily live refresh for {} symbols ({} → {})", symbols.size(), start, end);
        symbols.parallelStream().forEach(sym -> refreshSymbolRange(sym, start, end));
        lastRefreshAt = LocalDateTime.now();
        trendIntelligenceProvider.ifAvailable(DailyTrendIntelligenceService::refreshAll);
    }

    public void refreshSymbolRange(String symbol, LocalDate start, LocalDate end) {
        String sym = symbol.toUpperCase();
        if (finnhubLoader.isAvailable()) {
            finnhubLoader.loadRange(sym, start, end);
            return;
        }
        if (ibkrLoader.canRequest()) {
            log.debug("Daily live refresh for {} — Finnhub unavailable, skip IBKR short window", sym);
        }
    }

    private void onSymbolLoadComplete(String sym, int saved, int target) {
        synchronized (this) {
            if (saved <= 0) {
                hydrateViaFinnhubSync(sym, target);
                return;
            }
            long count = storageService.countForSymbol(sym);
            if (count < target && finnhubLoader.isAvailable()) {
                setState(sym, DailyHydrationStatus.LOADING, "Topping up via Finnhub…", "IBKR");
                int extra = finnhubLoader.loadYear(sym);
                count = storageService.countForSymbol(sym);
                finishSymbol(sym, count, target, extra > 0 ? "IBKR+Finnhub" : "IBKR");
            } else {
                finishSymbol(sym, count, target, "IBKR");
            }
        }
    }

    private DailyHydrationDtos.DailyHydrationLoadResultDto hydrateViaFinnhubSync(String sym, int target) {
        if (!finnhubLoader.isAvailable()) {
            finishSymbol(sym, storageService.countForSymbol(sym), target, null);
            return rejected(sym,
                    "No Finnhub API key and IBKR unavailable — set FINNHUB_API_KEY or connect Gateway");
        }
        setState(sym, DailyHydrationStatus.LOADING, "Loading via Finnhub…", "Finnhub");
        int saved = finnhubLoader.loadYear(sym);
        long count = storageService.countForSymbol(sym);
        finishSymbol(sym, count, target, "Finnhub");
        SymbolState after = symbolStates.get(sym);
        DailyHydrationStatus st = after != null ? after.status()
                : (saved > 0 ? DailyHydrationStatus.PARTIAL : DailyHydrationStatus.FAILED);
        return new DailyHydrationDtos.DailyHydrationLoadResultDto(
                sym, true, saved + " bars saved", count, st.name());
    }

    private void finishSymbol(String sym, long count, int target, String source) {
        int readyMin = properties.getDiscoveryReadyMinCandles();
        int pct = historyPercent(count, target);
        DailyHydrationStatus status;
        String detail;
        if (count >= target) {
            status = DailyHydrationStatus.READY;
            detail = "Full year (" + count + " days, 100%)";
            trendIntelligenceProvider.ifAvailable(t -> t.refreshSymbol(sym));
        } else if (count >= readyMin) {
            status = DailyHydrationStatus.READY;
            detail = "Discovery-ready (" + pct + "% · " + count + "/" + target + ")";
            trendIntelligenceProvider.ifAvailable(t -> t.refreshSymbol(sym));
        } else if (count >= 60) {
            status = DailyHydrationStatus.PARTIAL;
            detail = "Partial (" + pct + "% · " + count + "/" + target + ")";
        } else if (count > 0) {
            status = DailyHydrationStatus.PARTIAL;
            detail = "Low bar count (" + pct + "%)";
        } else {
            status = DailyHydrationStatus.FAILED;
            detail = "No bars saved";
        }
        clearLoadingState(sym, status, detail, source);
        log.info("Daily hydration {} → {} bars (target {})", sym, count, target);
        signalCompletion(sym);
    }

    private void signalCompletion(String sym) {
        Runnable cb = completionCallbacks.remove(sym);
        if (cb != null) {
            try {
                cb.run();
            } catch (Exception e) {
                log.warn("Daily hydration completion callback failed for {}: {}", sym, e.getMessage());
            }
        }
    }

    private void clearLoadingState(String sym, DailyHydrationStatus status, String detail, String source) {
        if (sym.equals(loadingSymbol)) {
            loadingSymbol = null;
        }
        setState(sym, status, detail, source);
    }

    private void setState(String sym, DailyHydrationStatus status, String detail, String source) {
        symbolStates.put(sym, new SymbolState(status, detail, source, null));
    }

    private DailyHydrationDtos.DailyHydrationRowDto toRow(String sym, int target, int readyMin) {
        long count = storageService.countForSymbol(sym);
        SymbolState st = symbolStates.get(sym);
        DailyHydrationStatus status = resolveStatus(count, target, readyMin, st);
        boolean complete = count >= target;
        boolean discoveryReady = count >= readyMin;
        int pct = historyPercent(count, target);
        String label = complete
                ? count + " days (100%)"
                : count + "/" + target + " days (" + pct + "%)";
        String detail = st != null ? st.detail() : null;
        if (sym.equals(loadingSymbol)) {
            status = DailyHydrationStatus.LOADING;
            detail = st != null ? st.detail() : "Loading…";
        } else if (detail == null && discoveryReady && !complete) {
            detail = "Discovery-ready · " + pct + "%";
        }
        String source = st != null && st.source() != null ? st.source() : storageService.latestSource(sym);
        return new DailyHydrationDtos.DailyHydrationRowDto(
                sym,
                count,
                target,
                label,
                complete,
                discoveryReady,
                status.name(),
                detail,
                source,
                st != null ? st.error() : null
        );
    }

    private static int historyPercent(long count, int target) {
        if (target <= 0) {
            return 0;
        }
        return (int) Math.min(100, Math.round(100.0 * count / target));
    }

    private boolean isBulkJobActive() {
        return !jobRepository.findActiveJobs().isEmpty();
    }

    private static DailyHydrationStatus resolveStatus(long count, int target, int readyMin, SymbolState st) {
        if (st != null && st.status() == DailyHydrationStatus.LOADING) {
            return DailyHydrationStatus.LOADING;
        }
        if (count >= target || count >= readyMin) {
            return DailyHydrationStatus.READY;
        }
        if (st != null && st.status() == DailyHydrationStatus.FAILED) {
            return DailyHydrationStatus.FAILED;
        }
        if (count > 0) {
            return DailyHydrationStatus.PARTIAL;
        }
        return DailyHydrationStatus.NOT_STARTED;
    }

    private static DailyHydrationDtos.DailyHydrationLoadResultDto accepted(String sym, String msg, long count) {
        return new DailyHydrationDtos.DailyHydrationLoadResultDto(
                sym, true, msg, count, DailyHydrationStatus.LOADING.name());
    }

    private static DailyHydrationDtos.DailyHydrationLoadResultDto rejected(String sym, String msg) {
        return new DailyHydrationDtos.DailyHydrationLoadResultDto(
                sym, false, msg, 0, DailyHydrationStatus.FAILED.name());
    }

    private record SymbolState(
            DailyHydrationStatus status,
            String detail,
            String source,
            String error
    ) {
    }
}
