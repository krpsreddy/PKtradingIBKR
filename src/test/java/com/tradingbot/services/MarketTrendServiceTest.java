package com.tradingbot.services;

import com.tradingbot.config.TradingProperties;
import com.tradingbot.indicators.IndicatorCalculationService;
import com.tradingbot.indicators.IndicatorResult;
import com.tradingbot.models.Candle;
import com.tradingbot.repository.CandleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Pure Mockito. Candle times are delivered as JPA does (ambient JVM zone); run with -Duser.timezone=... too. */
class MarketTrendServiceTest {

    CandleRepository repo = mock(CandleRepository.class);
    IndicatorCalculationService ind = mock(IndicatorCalculationService.class);
    TradingProperties props = new TradingProperties();

    @BeforeEach
    void setUp() {
        IndicatorResult bullish = IndicatorResult.builder()
                .ema9(BigDecimal.valueOf(103)).ema20(BigDecimal.valueOf(102)).ema50(BigDecimal.valueOf(101))
                .close(BigDecimal.valueOf(104)).vwap(BigDecimal.valueOf(100)).valid(true).build();
        when(ind.calculateIndicators(anyList())).thenReturn(bullish);
    }

    private MarketTrendService at(String etIso) {
        Clock c = Clock.fixed(LocalDateTime.parse(etIso).atZone(ZoneId.of("America/New_York")).toInstant(), ZoneId.of("UTC"));
        return new MarketTrendService(repo, props, ind, new NyseSessionCalendar(), c);
    }

    private void stub(String lastColumnUtc, int n) {
        for (String s : new String[]{"SPY", "QQQ"}) {
            NyseSessionCalendar cal = new NyseSessionCalendar();
            List<Candle> out = new ArrayList<>();
            LocalDateTime cur = LocalDateTime.parse(lastColumnUtc);
            while (out.size() < n) {                                   // regular-session bars only, newest first
                if (cal.isRegularSessionBarOpen(cur.atZone(java.time.ZoneOffset.UTC))) {
                    BigDecimal px = BigDecimal.valueOf(100 + (n - out.size()));
                    out.add(Candle.builder().symbol(s).timeframe("5MIN").openTime(JpaTimeDelivery.fromColumn(cur))
                            .open(px).high(px).low(px).close(px).volume(1000L).build());
                }
                cur = cur.minusMinutes(5);
            }
            when(repo.findTop100BySymbolAndTimeframeOrderByOpenTimeDesc(eq(s), any())).thenReturn(out);
        }
    }

    @Test
    void inSession_freshBars_trendFromData() {
        stub("2026-12-07T15:25", 40);
        assertEquals("bullish", at("2026-12-07T10:35").getMarketTrend().getSpyTrend());
    }

    @Test
    void inSession_staleBars_unavailable() {
        stub("2026-12-07T15:25", 40);
        assertEquals("unavailable", at("2026-12-07T11:05").getMarketTrend().getSpyTrend());
    }

    @Test
    void holiday_fridayBarsStillCurrent() {
        stub("2027-01-15T20:55", 78);
        assertEquals("bullish", at("2027-01-18T10:00").getMarketTrend().getQqqTrend());
    }

    @Test
    void earlyClose_completeVsIncomplete() {
        stub("2026-11-27T17:55", 42);
        assertEquals("bullish", at("2026-11-27T14:00").getMarketTrend().getSpyTrend());
        stub("2026-11-27T17:00", 36);
        assertEquals("unavailable", at("2026-11-27T14:00").getMarketTrend().getSpyTrend());
    }

    @Test
    void differentSessions_areNotCombinedAsNeutral() {
        when(repo.findTop100BySymbolAndTimeframeOrderByOpenTimeDesc(eq("SPY"), any()))
                .thenReturn(oneSeries("SPY", "2026-12-07T14:35", 40));
        when(repo.findTop100BySymbolAndTimeframeOrderByOpenTimeDesc(eq("QQQ"), any()))
                .thenReturn(oneSeries("QQQ", "2026-12-04T20:55", 78));

        var trend = at("2026-12-07T09:38").getMarketTrend();

        assertEquals("unavailable", trend.getSpyTrend());
        assertEquals("unavailable", trend.getQqqTrend());
        assertNotEquals("neutral", trend.getSpyTrend());
        assertFalse(trend.isMarketAligned());
        assertTrue(trend.getRegimeSummary().contains("2026-12-07"), trend.getRegimeSummary());
    }

    private List<Candle> oneSeries(String symbol, String lastColumnUtc, int n) {
        NyseSessionCalendar cal = new NyseSessionCalendar();
        List<Candle> out = new ArrayList<>();
        LocalDateTime cur = LocalDateTime.parse(lastColumnUtc);
        while (out.size() < n) {
            if (cal.isRegularSessionBarOpen(cur.atZone(java.time.ZoneOffset.UTC))) {
                BigDecimal px = BigDecimal.valueOf(100 + (n - out.size()));
                out.add(Candle.builder().symbol(symbol).timeframe("5MIN").openTime(JpaTimeDelivery.fromColumn(cur))
                        .open(px).high(px).low(px).close(px).volume(1000L).build());
            }
            cur = cur.minusMinutes(5);
        }
        return out;
    }
}
