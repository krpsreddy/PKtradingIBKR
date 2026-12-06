package com.tradingbot.intelligence.live;

import com.tradingbot.api.dto.IndicatorDto;
import com.tradingbot.intelligence.snapshot.IntelligenceSignalContext;
import com.tradingbot.services.MarketHoursService;
import com.tradingbot.symbol.SymbolContext;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LiveSignalContextFactoryTest {

    @Mock
    MarketHoursService marketHoursService;

    @Test
    void fromSymbolContext_usesDailyVolumeBaseline_withoutNpe() {
        when(marketHoursService.isMarketOpen(org.mockito.ArgumentMatchers.any())).thenReturn(false);
        when(marketHoursService.lastTradingDay(org.mockito.ArgumentMatchers.any()))
                .thenReturn(java.time.LocalDate.of(2026, 6, 1));
        LiveSignalContextFactory factory = new LiveSignalContextFactory(new MarketSessionClock(marketHoursService));

        SymbolContext ctx = new SymbolContext("MRVL");
        ctx.setDailyAvgVolume20d(2_500_000L);
        ctx.setLastPrice(85.0);

        IntelligenceSignalContext signal = factory.fromSymbolContext(ctx);

        assertNotNull(signal);
        assertEquals(2_500_000.0, signal.volatility());
        assertEquals("MRVL", signal.symbol());
    }

    @Test
    void fromSymbolContext_nullVolumeFields_ok() {
        when(marketHoursService.isMarketOpen(org.mockito.ArgumentMatchers.any())).thenReturn(false);
        when(marketHoursService.lastTradingDay(org.mockito.ArgumentMatchers.any()))
                .thenReturn(java.time.LocalDate.of(2026, 6, 1));
        LiveSignalContextFactory factory = new LiveSignalContextFactory(new MarketSessionClock(marketHoursService));
        SymbolContext ctx = new SymbolContext("AAPL");
        ctx.setLastPrice(200.0);

        IntelligenceSignalContext signal = factory.fromSymbolContext(ctx);

        assertNull(signal.volatility());
    }

    @Test
    void fromSymbolContext_fallsBackToIndicatorAvgVolume() {
        when(marketHoursService.isMarketOpen(org.mockito.ArgumentMatchers.any())).thenReturn(false);
        when(marketHoursService.lastTradingDay(org.mockito.ArgumentMatchers.any()))
                .thenReturn(java.time.LocalDate.of(2026, 6, 1));
        LiveSignalContextFactory factory = new LiveSignalContextFactory(new MarketSessionClock(marketHoursService));
        SymbolContext ctx = new SymbolContext("NVDA");
        ctx.setLatestIndicators(IndicatorDto.builder()
                .ema9(1).ema20(1).ema50(1).rsi(50).macd(0).signalLine(0)
                .vwap(100).avgVolume(1_800_000L).relativeVolume(1.2)
                .timestamp("2026-06-01T10:00:00Z")
                .build());

        IntelligenceSignalContext signal = factory.fromSymbolContext(ctx);
        assertEquals(1_800_000.0, signal.volatility());
        assertNull(signal.rvol());
        assertNull(signal.marketRegime());
    }
}
