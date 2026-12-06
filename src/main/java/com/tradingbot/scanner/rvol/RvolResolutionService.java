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

/** Same-time session RVOL when the hydrator marked it OK. Daily volume stays an audit baseline and is not the ratio. */
@Service
@RequiredArgsConstructor
public class RvolResolutionService {

    private final DailyVolumeProfileService dailyVolumeProfileService;
    private final TradingSymbolService tradingSymbolService;
    private final CandleAggregatorService candleAggregatorService;

    /**
     * Returns the same-time RVOL already stored on the context.
     * Daily and symbol average volumes are recorded for audit only.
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

        if (ctx != null && ctx.getRelativeVolume() != null && SameTimeRvol.OK.equals(ctx.getRvolStatus())) {
            return new RvolResolved(
                    ctx.getRelativeVolume(),
                    RvolSource.COMPUTED_SESSION,
                    avg20,
                    avg50,
                    baseline,
                    todayVolume,
                    SameTimeRvol.OK
            );
        }
        String sufficiency = ctx != null && ctx.getRvolStatus() != null
                ? ctx.getRvolStatus() : SameTimeRvol.INSUFFICIENT_HISTORY;
        return new RvolResolved(null, RvolSource.NONE, avg20, avg50, baseline, todayVolume, sufficiency);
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
        if (!SameTimeRvol.OK.equals(ctx.getRvolStatus())) {
            ctx.setRvolBaselineSource(resolved.sufficiency());
            ctx.setRelativeVolume(null);
        } else {
            ctx.setRvolBaselineSource(resolved.sourceLabel());
        }
        if (profile.avgVolume20d() > 0) {
            ctx.setAvgDailyVolume(profile.avgVolume20d());
        }
        return resolved;
    }

    /**
     * Ranking and audit input from a hydrated context only.
     * A display label is not a measurement, including when the context is missing.
     */
    public Double resolveFromLabel(String rvolLabel, SymbolContext ctx) {
        if (ctx == null || !SameTimeRvol.OK.equals(ctx.getRvolStatus()) || ctx.getRelativeVolume() == null) {
            return null;
        }
        return ctx.getRelativeVolume();
    }

    private long todayVolume(String symbol) {
        Optional<LiveCandleSnapshot> live = candleAggregatorService.getLiveSnapshot(symbol);
        return live.map(LiveCandleSnapshot::volume).orElse(0L);
    }
}
