package com.tradingbot.scanner.rvol;

import com.tradingbot.api.dto.IndicatorDto;
import com.tradingbot.candle.CandleAggregatorService;
import com.tradingbot.candle.LiveCandleSnapshot;
import com.tradingbot.config.TradingProperties;
import com.tradingbot.historical.CandleHistoryService;
import com.tradingbot.indicators.IndicatorCalculationService;
import com.tradingbot.indicators.IndicatorResult;
import com.tradingbot.models.Candle;
import com.tradingbot.models.TradingSymbol;
import com.tradingbot.services.TradingSymbolService;
import com.tradingbot.swing.daily.DailyCandle;
import com.tradingbot.swing.storage.DailyCandleRepository;
import com.tradingbot.symbol.SymbolContext;
import com.tradingbot.symbol.SymbolContextRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

/** Phase 237.4 — end-to-end RVOL source trace and universe audit. */
@Service
@RequiredArgsConstructor
public class RvolTraceService {

    private static final int DAILY_TRACE_DAYS = 30;

    private final DailyCandleRepository dailyCandleRepository;
    private final CandleHistoryService candleHistoryService;
    private final TradingProperties tradingProperties;
    private final IndicatorCalculationService indicatorCalculationService;
    private final TradingSymbolService tradingSymbolService;
    private final SymbolContextRegistry symbolContextRegistry;
    private final CandleAggregatorService candleAggregatorService;
    private final RvolHealthService rvolHealthService;
    private final RvolResolutionService rvolResolutionService;

    public Optional<RvolTraceAuditDtos.RvolSymbolTraceResponse> traceSymbol(String symbol) {
        if (symbol == null || symbol.isBlank()) {
            return Optional.empty();
        }
        String sym = symbol.toUpperCase(Locale.US);
        SymbolContext ctx = symbolContextRegistry.get(sym);
        TradingSymbol row = tradingSymbolService.findActive(sym).orElse(null);

        List<DailyCandle> dailyAll = dailyCandleRepository.findBySymbolOrderByDateAsc(sym);
        List<DailyCandle> last30 = dailyAll.stream()
                .sorted(Comparator.comparing(DailyCandle::getDate).reversed())
                .limit(DAILY_TRACE_DAYS)
                .sorted(Comparator.comparing(DailyCandle::getDate))
                .toList();

        long avg20Daily = RvolVolumeMath.averageVolumeLastDays(dailyAll, 20);
        long avg50Daily = RvolVolumeMath.averageVolumeLastDays(dailyAll, 50);
        int withVol = RvolVolumeMath.countWithVolume(dailyAll);
        int withoutVol = RvolVolumeMath.countWithoutVolume(dailyAll);

        List<Candle> intraday = candleHistoryService.loadSessionCandles(sym);
        long intradayAvgBar = computeIntradayAvgBarVolume(intraday);
        IndicatorDto ind = ctx != null ? ctx.getLatestIndicators() : null;

        Optional<LiveCandleSnapshot> live = candleAggregatorService.getLiveSnapshot(sym);
        long todayVolume = live.map(LiveCandleSnapshot::volume).orElse(0L);
        String todaySource = live.isPresent() ? "CandleAggregatorService live 5m bar" : "none";

        RvolResolved resolved = rvolResolutionService.resolve(sym, ctx);
        RvolHealthAuditDtos.RvolSymbolHealthRow health = rvolHealthService.inspect(sym, ctx, row);

        var dailyBaseline = new RvolTraceAuditDtos.VolumeBaselineTrace(
                "DailyCandle (swing)",
                "daily_candle",
                dailyAll.size(),
                avg20Daily,
                avg50Daily,
                "avg = mean(volume) over last N trading days with volume > 0"
        );
        var intradayBaseline = new RvolTraceAuditDtos.VolumeBaselineTrace(
                "Intraday 5m candles",
                "candles",
                intraday.size(),
                intradayAvgBar,
                intradayAvgBar,
                "avg = IndicatorCalculationService avgVolume over "
                        + tradingProperties.getAvgVolumePeriod() + " bars (OpenScout RVOL baseline)"
        );
        Long symbolAvg = row != null ? row.getAvgDailyVolume() : null;
        var tradingSymbolBaseline = new RvolTraceAuditDtos.VolumeBaselineTrace(
                "TradingSymbol metadata",
                "trading_symbol.avg_daily_volume",
                symbolAvg != null && symbolAvg > 0 ? 1 : 0,
                symbolAvg != null ? symbolAvg : 0,
                symbolAvg != null ? symbolAvg : 0,
                "static column — scanner reads via SymbolContext after OpenScout tick"
        );

        var scannerCtx = new RvolTraceAuditDtos.ScannerContextTrace(
                symbolAvg,
                ctx != null ? ctx.getAvgDailyVolume() : null,
                ctx != null ? ctx.getLiveEstimatedRvol() : null,
                ctx != null ? ctx.getRelativeVolume() : resolved.computedRvol(),
                ind != null ? ind.getAvgVolume() : null,
                ind != null ? ind.getRelativeVolume() : null,
                ind != null,
                intraday.size(),
                intradayAvgBar,
                tradingProperties.getTimeframe()
        );

        List<String> steps = buildResolutionSteps(resolved, ctx, todayVolume, avg20Daily, intradayAvgBar);
        var engine = new RvolTraceAuditDtos.RvolEngineTrace(
                todayVolume,
                todaySource,
                resolved.averageVolume20dUsed(),
                resolved.averageVolume50dUsed(),
                resolved.baselineVolumeUsed(),
                resolved.sourceLabel(),
                resolved.computedRvol(),
                health.rvolSource(),
                steps
        );

        String failureReason = resolveFailureReason(dailyAll, withVol, avg20Daily, health);
        String scannerFailure = resolveScannerFailureReason(ctx, ind, health, dailyAll, symbolAvg, intradayAvgBar);
        List<String> fixes = recommendedFixes(scannerFailure, dailyAll, symbolAvg, ctx, ind);

        return Optional.of(new RvolTraceAuditDtos.RvolSymbolTraceResponse(
                sym,
                !dailyAll.isEmpty(),
                dailyAll.size(),
                withVol,
                withoutVol,
                health.averageVolume20d(),
                health.averageVolume50d(),
                avg20Daily,
                avg50Daily,
                resolved.averageVolume20dUsed(),
                resolved.averageVolume50dUsed(),
                resolved.sourceLabel(),
                todayVolume,
                health.computedRvol(),
                health.rvolSource(),
                failureReason,
                scannerFailure,
                dailyBaseline,
                intradayBaseline,
                tradingSymbolBaseline,
                scannerCtx,
                engine,
                last30.stream().map(this::toDailyRow).toList(),
                fixes,
                System.currentTimeMillis()
        ));
    }

    public RvolTraceAuditDtos.RvolSourceAuditResponse sourceAudit() {
        Set<String> symbols = tradingSymbolService.getEnabledSymbolSet();
        int withDaily = 0;
        int withoutDaily = 0;
        int withVolHist = 0;
        int withoutVolHist = 0;
        int working = 0;
        int notWorking = 0;
        List<String> noDailySample = new ArrayList<>();
        List<String> noVolSample = new ArrayList<>();
        List<String> noRvolSample = new ArrayList<>();

        for (String sym : symbols) {
            List<DailyCandle> daily = dailyCandleRepository.findBySymbolOrderByDateAsc(sym);
            boolean hasDaily = !daily.isEmpty();
            boolean hasVol = RvolVolumeMath.countWithVolume(daily) > 0;
            SymbolContext ctx = symbolContextRegistry.get(sym);
            TradingSymbol row = tradingSymbolService.findActive(sym).orElse(null);
            var health = rvolHealthService.inspect(sym, ctx, row);
            Double computed = health.computedRvol();
            boolean rvolOk = computed != null && computed > 0
                    && !"NONE".equals(health.rvolSource());

            if (hasDaily) {
                withDaily++;
            } else {
                withoutDaily++;
                if (noDailySample.size() < 12) {
                    noDailySample.add(sym);
                }
            }
            if (hasVol) {
                withVolHist++;
            } else {
                withoutVolHist++;
                if (noVolSample.size() < 12) {
                    noVolSample.add(sym);
                }
            }
            if (rvolOk) {
                working++;
            } else {
                notWorking++;
                if (noRvolSample.size() < 12) {
                    noRvolSample.add(sym);
                }
            }
        }

        String root = resolvePrimaryRootCause(withoutDaily, symbols.size(), notWorking, symbols.size());
        return new RvolTraceAuditDtos.RvolSourceAuditResponse(
                symbols.size(),
                withDaily,
                withoutDaily,
                withVolHist,
                withoutVolHist,
                working,
                notWorking,
                noDailySample,
                noVolSample,
                noRvolSample,
                root,
                universeRecommendedFixes(root),
                System.currentTimeMillis()
        );
    }

    private long computeIntradayAvgBarVolume(List<Candle> candles) {
        if (candles == null || candles.isEmpty()) {
            return 0;
        }
        IndicatorResult result = indicatorCalculationService.calculateIndicators(candles);
        if (!result.isValid() || result.getAvgVolume() == null) {
            return 0;
        }
        return result.getAvgVolume();
    }

    private RvolTraceAuditDtos.DailyCandleRow toDailyRow(DailyCandle c) {
        return new RvolTraceAuditDtos.DailyCandleRow(
                c.getDate().toString(),
                c.getOpen().doubleValue(),
                c.getHigh().doubleValue(),
                c.getLow().doubleValue(),
                c.getClose().doubleValue(),
                c.getVolume(),
                c.getSource()
        );
    }

    private static List<String> buildResolutionSteps(
            RvolResolved resolved,
            SymbolContext ctx,
            long todayVolume,
            long avg20Daily,
            long intradayAvgBar
    ) {
        List<String> steps = new ArrayList<>();
        steps.add("1. daily_candle avg20=" + avg20Daily + " avg50=" + resolved.averageVolume50dUsed());
        steps.add("2. baseline used=" + resolved.baselineVolumeUsed() + " source=" + resolved.sourceLabel());
        steps.add("3. todayVolume=" + todayVolume);
        steps.add("4. computedRvol=" + resolved.computedRvol()
                + " sufficiency=" + resolved.sufficiency());
        steps.add("5. ctx.relativeVolume=" + (ctx != null ? ctx.getRelativeVolume() : null)
                + " liveEstimated=" + (ctx != null ? ctx.getLiveEstimatedRvol() : null));
        steps.add("6. OpenScout intraday avgBarVolume=" + intradayAvgBar + " (fallback only)");
        return steps;
    }

    static String resolveFailureReason(
            List<DailyCandle> daily,
            int withVol,
            long avg20Daily,
            RvolHealthAuditDtos.RvolSymbolHealthRow health
    ) {
        if (health.computedRvol() != null && health.computedRvol() > 0 && !"NONE".equals(health.rvolSource())) {
            if (health.rvolSource().startsWith("DAILY_CANDLE")) {
                return "RVOL_COMPUTED";
            }
            if ("LIVE_ESTIMATED".equals(health.rvolSource())) {
                return "RVOL_SOURCE_LIVE_ESTIMATED";
            }
            if ("CONTEXT_RELATIVE".equals(health.rvolSource())) {
                return "RVOL_SOURCE_INDICATOR";
            }
            return "RVOL_COMPUTED";
        }
        if (daily.isEmpty()) {
            return "NO_DAILY_CANDLES";
        }
        if (withVol == 0) {
            return "NO_VOLUME_IN_CANDLES";
        }
        if (avg20Daily <= 0 && health.averageVolume20d() <= 0) {
            return "AVERAGE_VOLUME_ZERO";
        }
        if (health.todayVolume() <= 0) {
            return "NO_LIVE_SESSION_VOLUME";
        }
        return "RVOL_SOURCE_NONE";
    }

    static String resolveScannerFailureReason(
            SymbolContext ctx,
            IndicatorDto ind,
            RvolHealthAuditDtos.RvolSymbolHealthRow health,
            List<DailyCandle> daily,
            Long symbolAvg,
            long intradayAvgBar
    ) {
        if (health.computedRvol() != null && health.computedRvol() > 0 && !"NONE".equals(health.rvolSource())) {
            return "NONE";
        }
        if (health.rvolSource() != null && health.rvolSource().startsWith("DAILY_CANDLE")) {
            return "NONE";
        }
        if (!daily.isEmpty() && RvolVolumeMath.averageVolumeLastDays(daily, 20) > 0
                && (symbolAvg == null || symbolAvg <= 0)
                && (ctx == null || ctx.getAvgDailyVolume() == null || ctx.getAvgDailyVolume() <= 0)
                && (ind == null || ind.getAvgVolume() <= 0)) {
            return "SCANNER_NOT_USING_DAILY_CANDLES";
        }
        if (ind == null && (ctx == null || ctx.getLiveEstimatedRvol() == null)) {
            return "SYMBOL_CONTEXT_INDICATORS_NEVER_HYDRATED";
        }
        if ((symbolAvg == null || symbolAvg <= 0)
                && (ctx == null || ctx.getAvgDailyVolume() == null || ctx.getAvgDailyVolume() <= 0)
                && (ind == null || ind.getAvgVolume() <= 0)) {
            return "MISSING_TRADING_SYMBOL_AVG_DAILY_VOLUME";
        }
        if (intradayAvgBar <= 0) {
            return "NO_INTRADAY_BARS_FOR_AVG_VOLUME";
        }
        if (ctx == null || ctx.getLiveEstimatedRvol() == null) {
            return "OPEN_SCOUT_NOT_POPULATING_LIVE_ESTIMATED_RVOL";
        }
        if (health.todayVolume() <= 0) {
            return "NO_LIVE_TICK_VOLUME";
        }
        return "RVOL_SOURCE_NONE";
    }

    static String resolvePrimaryRootCause(int withoutDaily, int universe, int notWorking, int universeSize) {
        if (universe > 0 && withoutDaily * 100 / universe >= 70) {
            return "Majority of symbols lack daily_candle rows — run DailyHistoryHydration / IBKR daily loader";
        }
        if (universeSize > 0 && notWorking * 100 / universeSize >= 70) {
            return "Scanner RVOL path does not read daily_candle; SymbolContext.latestIndicators never hydrated on live scan";
        }
        return "Mixed — inspect per-symbol via /api/scanner/rvol-trace/{symbol}";
    }

    private static List<String> recommendedFixes(
            String scannerFailure,
            List<DailyCandle> daily,
            Long symbolAvg,
            SymbolContext ctx,
            IndicatorDto ind
    ) {
        List<String> fixes = new ArrayList<>();
        switch (scannerFailure) {
            case "SCANNER_NOT_USING_DAILY_CANDLES" -> fixes.add(
                    "Wire RvolHealthService.resolveAvg20/50 to DailyCandleRepository averages (daily data exists but unused)");
            case "MISSING_TRADING_SYMBOL_AVG_DAILY_VOLUME" -> fixes.add(
                    "Backfill trading_symbol.avg_daily_volume from daily_candle or IBKR fundamentals");
            case "SYMBOL_CONTEXT_INDICATORS_NEVER_HYDRATED" -> fixes.add(
                    "On LiveScannerService.refreshInternal, compute IndicatorCalculationService from CandleHistoryService and ctx.setLatestIndicators()");
            case "OPEN_SCOUT_NOT_POPULATING_LIVE_ESTIMATED_RVOL" -> fixes.add(
                    "Ensure IBKR ticks reach CandleAggregatorService.onTick and OpenScoutSignalService.evaluateLive runs per symbol");
            case "NO_INTRADAY_BARS_FOR_AVG_VOLUME" -> fixes.add(
                    "Hydrate intraday candles table (candles) via IBKR historical 5m load for watchlist");
            case "NO_LIVE_TICK_VOLUME" -> fixes.add(
                    "Verify market data subscription and CandleAggregatorService active candle map");
            default -> {
            }
        }
        if (daily.isEmpty()) {
            fixes.add("Load daily history: IbkrDailyHistoricalLoader → daily_candle table");
        }
        if (symbolAvg == null || symbolAvg <= 0) {
            fixes.add("Populate trading_symbol.avg_daily_volume during symbol sync");
        }
        if (ind == null && ctx != null && ctx.getLiveEstimatedRvol() == null) {
            fixes.add("Bridge daily avg into scanner refresh (single fix restores RVOL for universe)");
        }
        if (fixes.isEmpty()) {
            fixes.add("RVOL path healthy for this symbol");
        }
        return fixes;
    }

    private static List<String> universeRecommendedFixes(String root) {
        return List.of(
                root,
                "Primary code path: LiveScannerService → SymbolContext (no daily_candle join today)",
                "OpenScout RVOL: estimateRvol(liveVolume, avgBarVolume) requires intraday bars + ticks",
                "Fix: hydrate indicators on scan + use daily_candle 20d avg as RVOL denominator"
        );
    }
}
