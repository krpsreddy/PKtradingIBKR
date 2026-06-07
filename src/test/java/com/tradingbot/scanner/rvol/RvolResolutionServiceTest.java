package com.tradingbot.scanner.rvol;

import com.tradingbot.candle.CandleAggregatorService;
import com.tradingbot.candle.LiveCandleSnapshot;
import com.tradingbot.services.TradingSymbolService;
import com.tradingbot.swing.daily.DailyVolumeProfile;
import com.tradingbot.swing.daily.DailyVolumeProfileService;
import com.tradingbot.symbol.SymbolContext;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RvolResolutionServiceTest {

    @Mock
    private DailyVolumeProfileService dailyVolumeProfileService;
    @Mock
    private TradingSymbolService tradingSymbolService;
    @Mock
    private CandleAggregatorService candleAggregatorService;

    @InjectMocks
    private RvolResolutionService resolutionService;

    @Test
    void resolve_usesDailyCandle20d_whenTodayVolumePresent() {
        when(dailyVolumeProfileService.getDailyVolumeProfile("AAPL"))
                .thenReturn(new DailyVolumeProfile("AAPL", 26_848_054L, 22_000_000L, 50, 50, true));
        when(tradingSymbolService.findActive("AAPL")).thenReturn(Optional.empty());
        when(candleAggregatorService.getLiveSnapshot("AAPL")).thenReturn(Optional.of(
                new LiveCandleSnapshot("AAPL", LocalDateTime.now(),
                        BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ONE, 5_000_000L)));

        SymbolContext ctx = new SymbolContext("AAPL");
        RvolResolved r = resolutionService.resolve("AAPL", ctx);

        assertEquals(RvolSource.DAILY_CANDLE_20D, r.source());
        assertEquals(26_848_054L, r.averageVolume20dUsed());
        assertEquals(26_848_054L, r.baselineVolumeUsed());
        assertEquals(5_000_000L, r.todayVolume());
        assertEquals(5_000_000.0 / 26_848_054.0, r.computedRvol(), 0.0001);
    }

    @Test
    void hydrate_setsContextRelativeVolume() {
        when(dailyVolumeProfileService.getDailyVolumeProfile(anyString()))
                .thenReturn(new DailyVolumeProfile("AAPL", 10_000_000L, 9_000_000L, 40, 40, true));
        when(tradingSymbolService.findActive(anyString())).thenReturn(Optional.empty());
        when(candleAggregatorService.getLiveSnapshot(anyString())).thenReturn(Optional.of(
                new LiveCandleSnapshot("AAPL", LocalDateTime.now(),
                        BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ONE, 2_000_000L)));

        SymbolContext ctx = new SymbolContext("AAPL");
        resolutionService.hydrateSymbolContext("AAPL", ctx);

        assertEquals(10_000_000L, ctx.getDailyAvgVolume20d());
        assertEquals("DAILY_CANDLE_20D", ctx.getRvolBaselineSource());
        assertEquals(0.2, ctx.getRelativeVolume(), 0.01);
    }
}
