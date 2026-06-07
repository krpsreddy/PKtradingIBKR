package com.tradingbot.scanner.rvol;

import com.tradingbot.api.dto.IndicatorDto;
import com.tradingbot.candle.CandleAggregatorService;
import com.tradingbot.candle.LiveCandleSnapshot;
import com.tradingbot.models.TradingSymbol;
import com.tradingbot.services.TradingSymbolService;
import com.tradingbot.swing.daily.DailyVolumeProfile;
import com.tradingbot.swing.daily.DailyVolumeProfileService;
import com.tradingbot.symbol.SymbolContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Locale;
import java.util.Optional;

/** Phase 237.5 — canonical RVOL resolution (daily candle first). */
@Service
@RequiredArgsConstructor
public class RvolResolutionService {

    private final DailyVolumeProfileService dailyVolumeProfileService;
    private final TradingSymbolService tradingSymbolService;
    private final CandleAggregatorService candleAggregatorService;

    /**
     * Resolution order for computed RVOL:
     * 1–3 daily / symbol baseline denominators, then 4–5 live fallbacks, else NONE.
     */
    public RvolResolved resolve(String symbol, SymbolContext ctx) {
        if (symbol == null || symbol.isBlank()) {
            return RvolResolved.none();
        }
        String sym = symbol.toUpperCase(Locale.US);
        DailyVolumeProfile profile = dailyVolumeProfileService.getDailyVolumeProfile(sym);
        TradingSymbol row = tradingSymbolService.findActive(sym).orElse(null);
        long todayVolume = todayVolume(sym);
        return resolve(sym, ctx, profile, row, todayVolume);
    }

    public RvolResolved resolve(
            String symbol,
            SymbolContext ctx,
            DailyVolumeProfile profile,
            TradingSymbol row,
            long todayVolume
    ) {
        long avg20 = profile != null ? profile.avgVolume20d() : 0;
        long avg50 = profile != null ? profile.avgVolume50d() : 0;
        Long symbolAvg = row != null ? row.getAvgDailyVolume() : null;
        long baseline = 0;
        RvolSource baselineSource = RvolSource.NONE;

        if (avg20 > 0) {
            baseline = avg20;
            baselineSource = RvolSource.DAILY_CANDLE_20D;
        } else if (avg50 > 0) {
            baseline = avg50;
            baselineSource = RvolSource.DAILY_CANDLE_50D;
        } else if (symbolAvg != null && symbolAvg > 0) {
            baseline = symbolAvg;
            baselineSource = RvolSource.TRADING_SYMBOL_AVG;
        } else if (ctx != null && ctx.getAvgDailyVolume() != null && ctx.getAvgDailyVolume() > 0) {
            baseline = ctx.getAvgDailyVolume();
            baselineSource = RvolSource.TRADING_SYMBOL_AVG;
        }

        if (todayVolume > 0 && baseline > 0) {
            return new RvolResolved(
                    (double) todayVolume / baseline,
                    baselineSource,
                    avg20,
                    avg50,
                    baseline,
                    todayVolume
            );
        }

        if (ctx != null && ctx.getLiveEstimatedRvol() != null && ctx.getLiveEstimatedRvol() > 0) {
            return new RvolResolved(
                    ctx.getLiveEstimatedRvol(),
                    RvolSource.LIVE_ESTIMATED,
                    avg20,
                    avg50,
                    baseline,
                    todayVolume
            );
        }

        if (ctx != null && ctx.getRelativeVolume() != null && ctx.getRelativeVolume() > 0
                && baselineSource == RvolSource.NONE) {
            return new RvolResolved(
                    ctx.getRelativeVolume(),
                    RvolSource.CONTEXT_RELATIVE,
                    avg20,
                    avg50,
                    baseline,
                    todayVolume
            );
        }

        IndicatorDto ind = ctx != null ? ctx.getLatestIndicators() : null;
        if (ind != null && ind.getRelativeVolume() > 0) {
            return new RvolResolved(
                    ind.getRelativeVolume(),
                    RvolSource.CONTEXT_RELATIVE,
                    avg20,
                    avg50,
                    baseline,
                    todayVolume
            );
        }

        return new RvolResolved(0, RvolSource.NONE, avg20, avg50, baseline, todayVolume);
    }

    /** Hydrate SymbolContext before live scan / regime evaluation. */
    public RvolResolved hydrateSymbolContext(String symbol, SymbolContext ctx) {
        RvolResolved resolved = resolve(symbol, ctx);
        if (ctx == null) {
            return resolved;
        }
        DailyVolumeProfile profile = dailyVolumeProfileService.getDailyVolumeProfile(symbol);
        ctx.setDailyAvgVolume20d(profile.avgVolume20d());
        ctx.setDailyAvgVolume50d(profile.avgVolume50d());
        ctx.setRvolBaselineSource(resolved.sourceLabel());
        if (profile.avgVolume20d() > 0) {
            ctx.setAvgDailyVolume(profile.avgVolume20d());
        }
        if (resolved.computedRvol() > 0) {
            ctx.setRelativeVolume(resolved.computedRvol());
        }
        return resolved;
    }

    public double resolveFromLabel(String rvolLabel, SymbolContext ctx) {
        if (ctx != null && ctx.getRelativeVolume() != null && ctx.getRelativeVolume() > 0) {
            return ctx.getRelativeVolume();
        }
        RvolResolved resolved = ctx != null ? resolve(ctx.getSymbol(), ctx) : RvolResolved.none();
        if (resolved.computedRvol() > 0) {
            return resolved.computedRvol();
        }
        if (rvolLabel != null && rvolLabel.contains("x")) {
            try {
                return Double.parseDouble(rvolLabel.replaceAll("[^0-9.]", ""));
            } catch (Exception ignored) {
            }
        }
        return 0;
    }

    private long todayVolume(String symbol) {
        Optional<LiveCandleSnapshot> live = candleAggregatorService.getLiveSnapshot(symbol);
        return live.map(LiveCandleSnapshot::volume).orElse(0L);
    }
}
