package com.tradingbot.intelligence.live;

import com.tradingbot.api.dto.IndicatorDto;
import com.tradingbot.candle.CandleAggregatorService;
import com.tradingbot.candle.LiveCandleSnapshot;
import com.tradingbot.indicators.IndicatorCalculationService;
import com.tradingbot.indicators.IndicatorResult;
import com.tradingbot.models.Candle;
import com.tradingbot.scanner.rvol.IntradaySessionBarService;
import com.tradingbot.scanner.rvol.IntradaySessionBars;
import com.tradingbot.scanner.rvol.SameTimeRvol;
import com.tradingbot.services.MarketTime;
import com.tradingbot.symbol.SymbolContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Fills the per-symbol price the live scanner shows.
 * {@link #SOURCE_LIVE_TICK} is the in-progress tick bar. {@link #SOURCE_LAST_COMPLETED_BAR} is the
 * latest completed regular-session bar. Neither value is {@link IntradaySessionBars#officialSessionClose()}.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ScanInputHydrator {

    public static final int MIN_INDICATOR_BARS = 50;
    private static final int INDICATOR_WINDOW_BARS = 400;
    private static final long LIVE_BAR_MAX_AGE_MIN = 10;

    public static final String SOURCE_LIVE_TICK = "LIVE_TICK";
    public static final String SOURCE_LAST_COMPLETED_BAR = "LAST_COMPLETED_BAR";
    public static final String SOURCE_NONE = "NONE";

    private final IntradaySessionBarService intradaySessionBarService;
    private final IndicatorCalculationService indicatorCalculationService;
    private final CandleAggregatorService candleAggregatorService;

    public record PriceVwap(Double price, BigDecimal vwap, LocalDateTime asOf, String source) {
    }

    public void hydrate(String symbol, SymbolContext ctx) {
        if (ctx == null) {
            return;
        }
        IntradaySessionBars bars = intradaySessionBarService.bars(symbol);
        PriceVwap pv = resolvePriceAndVwap(bars, candleAggregatorService.getLiveSnapshot(symbol).orElse(null),
                MarketTime.nowLocal());
        ctx.setLastPrice(pv.price());
        ctx.setLiveVwap(pv.vwap());
        ctx.setPriceAsOf(pv.asOf());
        ctx.setPriceSource(pv.source());
        SameTimeRvol.Result sameTime = SameTimeRvol.compute(bars.slotVolumes(), bars.asOfSession(), bars.completedBars());
        ctx.setRelativeVolume(sameTime.rvol());
        ctx.setRvolStatus(sameTime.status());

        IndicatorDto indicators = null;
        if (bars.completedRthBars().size() >= MIN_INDICATOR_BARS) {
            try {
                List<Candle> window = bars.tail(INDICATOR_WINDOW_BARS);
                IndicatorResult r = indicatorCalculationService.calculateIndicators(window, MIN_INDICATOR_BARS);
                indicators = toDto(r);
            } catch (RuntimeException e) {
                log.debug("Indicator calc failed for {}: {}", symbol, e.getMessage());
            }
        }
        ctx.setLatestIndicators(indicators);
        ctx.setTrend(trendFrom(indicators));
    }

    /** Null when EMAs are missing. Neutral only when the three EMAs exist and disagree. */
    static String trendFrom(IndicatorDto dto) {
        if (dto == null || dto.getEma9() <= 0 || dto.getEma20() <= 0 || dto.getEma50() <= 0) {
            return null;
        }
        if (dto.getEma9() > dto.getEma20() && dto.getEma20() > dto.getEma50()) {
            return "bullish";
        }
        if (dto.getEma9() < dto.getEma20() && dto.getEma20() < dto.getEma50()) {
            return "bearish";
        }
        return "neutral";
    }

    /**
     * A live tick is used only when its window started within 10 minutes. Otherwise the last completed
     * bar of the as-of session is the price. A missing official closing candle stays unavailable on
     * {@link IntradaySessionBars#officialSessionClose()} and is not filled in here.
     */
    public static PriceVwap resolvePriceAndVwap(IntradaySessionBars bars, LiveCandleSnapshot live, LocalDateTime nowEt) {
        Double sessionVwap = bars != null ? bars.sessionVwap() : null;
        BigDecimal vwap = sessionVwap != null ? BigDecimal.valueOf(sessionVwap) : null;
        if (live != null && live.close() != null && live.openTime() != null && nowEt != null
                && !live.openTime().isAfter(nowEt)
                && Duration.between(live.openTime(), nowEt).toMinutes() <= LIVE_BAR_MAX_AGE_MIN) {
            return new PriceVwap(live.close().doubleValue(), vwap, live.openTime(), SOURCE_LIVE_TICK);
        }
        Double close = bars != null ? bars.lastClose() : null;
        if (close != null && close > 0) {
            return new PriceVwap(close, vwap, bars.lastBarOpen(), SOURCE_LAST_COMPLETED_BAR);
        }
        return new PriceVwap(null, vwap, null, SOURCE_NONE);
    }

    static IndicatorDto toDto(IndicatorResult r) {
        if (r == null || !r.isValid() || r.getEma9() == null || r.getEma20() == null || r.getEma50() == null) {
            return null;
        }
        return IndicatorDto.builder()
                .ema9(r.getEma9().doubleValue())
                .ema20(r.getEma20().doubleValue())
                .ema50(r.getEma50().doubleValue())
                .rsi(r.getRsi() != null ? r.getRsi().doubleValue() : 0)
                .macd(r.getMacd() != null ? r.getMacd().doubleValue() : 0)
                .signalLine(r.getSignalLine() != null ? r.getSignalLine().doubleValue() : 0)
                .vwap(r.getVwap() != null ? r.getVwap().doubleValue() : 0)
                .avgVolume(r.getAvgVolume() != null ? r.getAvgVolume() : 0L)
                .relativeVolume(0)
                .timestamp(MarketTime.formatIsoNow())
                .build();
    }
}
