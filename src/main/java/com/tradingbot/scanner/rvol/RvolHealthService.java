package com.tradingbot.scanner.rvol;

import com.tradingbot.models.TradingSymbol;
import com.tradingbot.scanner.regime.PenaltyLegitimacyRules;
import com.tradingbot.scanner.regime.RegimeDecisionAuditStore;
import com.tradingbot.scanner.regime.RegimeDecisionSnapshot;
import com.tradingbot.services.TradingSymbolService;
import com.tradingbot.symbol.SymbolContext;
import com.tradingbot.symbol.SymbolContextRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Phase 237.3/237.5 — RVOL health with daily-candle-primary resolution. */
@Service
@RequiredArgsConstructor
public class RvolHealthService {

    private final SymbolContextRegistry symbolContextRegistry;
    private final TradingSymbolService tradingSymbolService;
    private final RvolDataFailureGuard failureGuard;
    private final RegimeDecisionAuditStore regimeAuditStore;
    private final RvolResolutionService rvolResolutionService;

    public RvolHealthAuditDtos.RvolHealthReport buildReport() {
        Set<String> symbols = tradingSymbolService.getEnabledSymbolSet();
        List<RvolHealthAuditDtos.RvolSymbolHealthRow> rows = new ArrayList<>();
        for (String sym : symbols) {
            SymbolContext ctx = symbolContextRegistry.get(sym);
            TradingSymbol row = tradingSymbolService.findActive(sym).orElse(null);
            rows.add(inspect(sym, ctx, row));
        }
        rows.sort(Comparator.comparing(
                RvolHealthAuditDtos.RvolSymbolHealthRow::computedRvol,
                Comparator.nullsLast(Comparator.naturalOrder())));
        RvolHealthAuditDtos.RvolUniverseSummary summary = summarize(rows);
        failureGuard.update(summary);
        List<RvolHealthAuditDtos.ScannerHealthFlag> flags = buildFlags(summary, failureGuard.isFailsafeActive());
        List<RvolHealthAuditDtos.RvolSourceMixEntry> sourceMix = buildSourceMix(rows);
        return new RvolHealthAuditDtos.RvolHealthReport(
                summary,
                rows,
                failureGuard.getUniverseState(),
                failureGuard.isFailsafeActive(),
                failureGuard.isFailsafeActive(),
                flags,
                sourceMix,
                System.currentTimeMillis()
        );
    }

    public void refreshFromUniverse() {
        failureGuard.update(summarize(collectCurrentRows()));
    }

    private List<RvolHealthAuditDtos.RvolSymbolHealthRow> collectCurrentRows() {
        Set<String> symbols = tradingSymbolService.getEnabledSymbolSet();
        List<RvolHealthAuditDtos.RvolSymbolHealthRow> rows = new ArrayList<>();
        for (String sym : symbols) {
            rows.add(inspect(sym, symbolContextRegistry.get(sym),
                    tradingSymbolService.findActive(sym).orElse(null)));
        }
        return rows;
    }

    public RvolHealthAuditDtos.RvolSymbolHealthRow inspect(
            String symbol,
            SymbolContext ctx,
            TradingSymbol row
    ) {
        String sym = symbol.toUpperCase(Locale.US);
        RvolResolved resolved = rvolResolutionService.resolve(sym, ctx);
        boolean hasLive = resolved.todayVolume() > 0;
        boolean hasHist = resolved.averageVolume20dUsed() > 0 || resolved.averageVolume50dUsed() > 0
                || (row != null && row.getAvgDailyVolume() != null && row.getAvgDailyVolume() > 0);

        RegimeDecisionSnapshot audit = regimeAuditStore.latest(sym);
        boolean penaltyApplied = audit != null && audit.getRvolPenalty() > 0;
        Double computed = resolved.computedRvol();
        boolean wouldPenalize = computed != null
                && computed > 0
                && computed < PenaltyLegitimacyRules.RVOL_THRESHOLD;
        if (audit == null) {
            penaltyApplied = wouldPenalize && !failureGuard.isFailsafeActive();
        }

        RvolHealthState symbolState = symbolState(computed, hasLive, hasHist);

        return new RvolHealthAuditDtos.RvolSymbolHealthRow(
                sym,
                resolved.todayVolume(),
                resolved.averageVolume20dUsed(),
                resolved.averageVolume50dUsed(),
                round2(resolved.computedRvol()),
                resolved.sourceLabel(),
                null,
                hasLive,
                hasHist,
                -1,
                penaltyApplied,
                symbolState
        );
    }

    public static RvolHealthState symbolState(Double rvol, boolean hasLive, boolean hasHistorical) {
        if (rvol == null) {
            return RvolHealthState.FAILED;
        }
        return symbolState(rvol.doubleValue(), hasLive, hasHistorical);
    }

    public static RvolHealthState symbolState(double rvol, boolean hasLive, boolean hasHistorical) {
        if (rvol >= PenaltyLegitimacyRules.RVOL_THRESHOLD) {
            return RvolHealthState.HEALTHY;
        }
        if (rvol <= 0 && !hasLive && !hasHistorical) {
            return RvolHealthState.FAILED;
        }
        if (rvol <= 0) {
            return RvolHealthState.FAILED;
        }
        return RvolHealthState.DEGRADED;
    }

    static RvolHealthAuditDtos.RvolUniverseSummary summarize(
            List<RvolHealthAuditDtos.RvolSymbolHealthRow> rows
    ) {
        int n = rows.size();
        int zero = 0;
        int below = 0;
        int healthy = 0;
        for (var r : rows) {
            Double value = r.computedRvol();
            if (value == null) {
                continue;
            }
            if (value <= 0.001) {
                zero++;
            }
            if (value < PenaltyLegitimacyRules.RVOL_THRESHOLD) {
                below++;
            }
            if (value >= PenaltyLegitimacyRules.RVOL_THRESHOLD) {
                healthy++;
            }
        }
        double zeroPct = n == 0 ? 0 : round1(100.0 * zero / n);
        double healthyPct = n == 0 ? 0 : round1(100.0 * healthy / n);
        double belowPct = n == 0 ? 0 : round1(100.0 * below / n);
        return new RvolHealthAuditDtos.RvolUniverseSummary(
                n, zero, below, healthy, zeroPct, healthyPct, belowPct
        );
    }

    private static List<RvolHealthAuditDtos.RvolSourceMixEntry> buildSourceMix(
            List<RvolHealthAuditDtos.RvolSymbolHealthRow> rows
    ) {
        Map<String, Integer> counts = new HashMap<>();
        for (var r : rows) {
            String src = r.rvolSource() != null ? r.rvolSource() : RvolSource.NONE.label();
            counts.merge(src, 1, Integer::sum);
        }
        return counts.entrySet().stream()
                .map(e -> new RvolHealthAuditDtos.RvolSourceMixEntry(e.getKey(), e.getValue()))
                .sorted(Comparator.comparingInt(RvolHealthAuditDtos.RvolSourceMixEntry::count).reversed())
                .toList();
    }

    private static List<RvolHealthAuditDtos.ScannerHealthFlag> buildFlags(
            RvolHealthAuditDtos.RvolUniverseSummary summary,
            boolean failsafe
    ) {
        List<RvolHealthAuditDtos.ScannerHealthFlag> flags = new ArrayList<>();
        flags.add(new RvolHealthAuditDtos.ScannerHealthFlag(
                RvolDataFailureGuard.FLAG_RVOL_DATA_FAILURE,
                failsafe,
                failsafe
                        ? String.format(Locale.US,
                        "RVOL_DATA_FAILURE: %.0f%% symbols at RVOL=0, %.0f%% healthy — RVOL penalties suppressed",
                        summary.zeroRvolPercent(), summary.healthyRvolPercent())
                        : "RVOL feed within normal parameters"
        ));
        return flags;
    }

    private static double round1(double v) {
        return Math.round(v * 10.0) / 10.0;
    }

    private static Double round2(Double v) {
        if (v == null) {
            return null;
        }
        return Math.round(v * 100.0) / 100.0;
    }
}
