package com.tradingbot.candle;

import com.ib.client.TickType;
import com.tradingbot.config.TradingProperties;
import com.tradingbot.dataintegrity.DataIntegrityEngine;
import com.tradingbot.models.Candle;
import com.tradingbot.signals.OpenScoutSignalService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * Regression tests for the live 5-minute bar builder:
 * bid/ask quotes are never trades, OHLC comes from trade prices only,
 * volume is the change in IBKR cumulative day volume (no double count),
 * and 5-minute boundaries are unchanged.
 */
class LiveBarBuilderTradeOnlyTest {

    private CandleWriteService writeService;
    private DataIntegrityEngine integrity;
    private OpenScoutSignalService openScout;
    private CandleAggregatorService aggregator;
    private final AtomicReference<LocalDateTime> now = new AtomicReference<>();

    @BeforeEach
    void setUp() {
        writeService = mock(CandleWriteService.class);
        integrity = mock(DataIntegrityEngine.class);
        openScout = mock(OpenScoutSignalService.class);
        when(writeService.saveIfAbsent(any())).thenAnswer(inv -> Optional.of(inv.getArgument(0)));
        aggregator = new CandleAggregatorService(writeService, new TradingProperties(), openScout, integrity);
        now.set(LocalDateTime.of(2026, 11, 30, 14, 1, 0));
        aggregator.setClockForTest(now::get);
    }

    private void at(int hour, int minute, int second) {
        now.set(LocalDateTime.of(2026, 11, 30, hour, minute, second));
    }

    private LiveCandleSnapshot live(String symbol) {
        return aggregator.getLiveSnapshot(symbol).orElseThrow();
    }

    private List<Candle> saved() {
        ArgumentCaptor<Candle> captor = ArgumentCaptor.forClass(Candle.class);
        verify(writeService, atLeast(0)).saveIfAbsent(captor.capture());
        return captor.getAllValues();
    }

    @Test
    void onlyLastAndDelayedLastAreTradePrices() {
        assertTrue(LiveBarTradeTicks.isTradePriceField(TickType.LAST.index()));
        assertTrue(LiveBarTradeTicks.isTradePriceField(TickType.DELAYED_LAST.index()));
        assertFalse(LiveBarTradeTicks.isTradePriceField(TickType.BID.index()));
        assertFalse(LiveBarTradeTicks.isTradePriceField(TickType.ASK.index()));
        assertFalse(LiveBarTradeTicks.isTradePriceField(TickType.DELAYED_BID.index()));
        assertFalse(LiveBarTradeTicks.isTradePriceField(TickType.DELAYED_ASK.index()));
        assertFalse(LiveBarTradeTicks.isTradePriceField(TickType.MARK_PRICE.index()));
        assertFalse(LiveBarTradeTicks.isTradePriceField(TickType.CLOSE.index()));
    }

    @Test
    void onlyCumulativeDayVolumeFieldsCountAsBarVolume() {
        assertTrue(LiveBarTradeTicks.isCumulativeVolumeField(TickType.VOLUME.index()));
        assertTrue(LiveBarTradeTicks.isCumulativeVolumeField(TickType.DELAYED_VOLUME.index()));
        assertFalse(LiveBarTradeTicks.isCumulativeVolumeField(TickType.LAST_SIZE.index()));
        assertFalse(LiveBarTradeTicks.isCumulativeVolumeField(TickType.DELAYED_LAST_SIZE.index()));
        assertFalse(LiveBarTradeTicks.isCumulativeVolumeField(TickType.BID_SIZE.index()));
        assertFalse(LiveBarTradeTicks.isCumulativeVolumeField(TickType.ASK_SIZE.index()));
    }

    @Test
    void cumulativeVolumeFirstReadingIsBaselineOnly() {
        LiveBarTradeTicks.CumulativeDayVolume v = new LiveBarTradeTicks.CumulativeDayVolume();
        assertEquals(0L, v.onCumulativeVolume("AAPL", 5_000_000L));
    }

    @Test
    void cumulativeVolumeReturnsOnlyNewVolumeAndRepeatedReadingAddsNothing() {
        LiveBarTradeTicks.CumulativeDayVolume v = new LiveBarTradeTicks.CumulativeDayVolume();
        v.onCumulativeVolume("AAPL", 5_000_000L);
        assertEquals(1_200L, v.onCumulativeVolume("AAPL", 5_001_200L));
        assertEquals(0L, v.onCumulativeVolume("AAPL", 5_001_200L));
        assertEquals(300L, v.onCumulativeVolume("AAPL", 5_001_500L));
    }

    @Test
    void cumulativeVolumeDropIsTreatedAsNewDayReset() {
        LiveBarTradeTicks.CumulativeDayVolume v = new LiveBarTradeTicks.CumulativeDayVolume();
        v.onCumulativeVolume("AAPL", 40_000_000L);
        assertEquals(0L, v.onCumulativeVolume("AAPL", 10_000L));
        assertEquals(500L, v.onCumulativeVolume("AAPL", 10_500L));
    }

    @Test
    void cumulativeVolumeIsTrackedPerSymbol() {
        LiveBarTradeTicks.CumulativeDayVolume v = new LiveBarTradeTicks.CumulativeDayVolume();
        v.onCumulativeVolume("AAPL", 1_000L);
        v.onCumulativeVolume("AMD", 7_000L);
        assertEquals(100L, v.onCumulativeVolume("aapl", 1_100L));
        assertEquals(50L, v.onCumulativeVolume("AMD", 7_050L));
    }

    @Test
    void quoteTicksDoNotCreateOrMoveTheBar() {
        aggregator.onQuoteTick("AAPL", 355.90);   // ask
        aggregator.onQuoteTick("AAPL", 354.10);   // bid
        assertTrue(aggregator.getLiveSnapshot("AAPL").isEmpty());

        aggregator.onTradePrice("AAPL", 355.00);
        aggregator.onQuoteTick("AAPL", 356.50);
        aggregator.onQuoteTick("AAPL", 353.00);
        aggregator.onTradePrice("AAPL", 355.10);

        LiveCandleSnapshot bar = live("AAPL");
        assertEquals(0, bar.open().compareTo(BigDecimal.valueOf(355.00)));
        assertEquals(0, bar.high().compareTo(BigDecimal.valueOf(355.10)));
        assertEquals(0, bar.low().compareTo(BigDecimal.valueOf(355.00)));
        assertEquals(0, bar.close().compareTo(BigDecimal.valueOf(355.10)));
    }

    @Test
    void quoteTicksStillReachTickObservers() {
        aggregator.onQuoteTick("AAPL", 355.90);
        verify(integrity).recordTick(eq("AAPL"), eq(355.90), anyLong());
        verify(openScout).onTick("AAPL", 355.90);
    }

    @Test
    void tradePricesBuildOhlc() {
        aggregator.onTradePrice("AMD", 100.0);
        aggregator.onTradePrice("AMD", 101.5);
        aggregator.onTradePrice("AMD", 99.5);
        aggregator.onTradePrice("AMD", 100.5);
        LiveCandleSnapshot bar = live("AMD");
        assertEquals(0, bar.open().compareTo(BigDecimal.valueOf(100.0)));
        assertEquals(0, bar.high().compareTo(BigDecimal.valueOf(101.5)));
        assertEquals(0, bar.low().compareTo(BigDecimal.valueOf(99.5)));
        assertEquals(0, bar.close().compareTo(BigDecimal.valueOf(100.5)));
    }

    @Test
    void tradeVolumeAddsToBarWithoutChangingOhlc() {
        aggregator.onTradePrice("PLTR", 170.0);
        aggregator.onTradeVolume("PLTR", 1_500L);
        aggregator.onTradeVolume("PLTR", 2_500L);
        LiveCandleSnapshot bar = live("PLTR");
        assertEquals(4_000L, bar.volume());
        assertEquals(0, bar.high().compareTo(BigDecimal.valueOf(170.0)));
        assertEquals(0, bar.low().compareTo(BigDecimal.valueOf(170.0)));
    }

    @Test
    void volumeBeforeFirstTradeOfBarIsHeldThenAdded() {
        aggregator.onTradeVolume("NOW", 800L);
        assertTrue(aggregator.getLiveSnapshot("NOW").isEmpty(), "volume alone must not open a bar");
        aggregator.onTradePrice("NOW", 900.0);
        assertEquals(800L, live("NOW").volume());
    }

    @Test
    void heldVolumeFromAnEarlierBarIsNotCarriedForward() {
        aggregator.onTradeVolume("NOW", 800L);          // 14:00 bar, no trade price
        at(14, 6, 0);
        aggregator.onTradePrice("NOW", 901.0);          // 14:05 bar
        assertEquals(0L, live("NOW").volume());
    }

    @Test
    void noTradeVolumeLeavesVolumeZeroNotInvented() {
        aggregator.onTradePrice("ORCL", 220.0);
        aggregator.onQuoteTick("ORCL", 220.5);
        assertEquals(0L, live("ORCL").volume());
    }

    @Test
    void fiveMinuteBoundariesAreUnchangedAndPreviousBarIsSavedOnce() {
        at(14, 4, 59);
        aggregator.onTradePrice("QCOM", 174.0);
        aggregator.onTradeVolume("QCOM", 1_000L);
        at(14, 5, 0);
        aggregator.onQuoteTick("QCOM", 999.0);          // quote in new window must not roll the bar
        assertEquals(LocalDateTime.of(2026, 11, 30, 14, 0), live("QCOM").openTime());
        aggregator.onTradePrice("QCOM", 174.2);

        List<Candle> savedBars = saved();
        assertEquals(1, savedBars.size());
        Candle first = savedBars.get(0);
        assertEquals(LocalDateTime.of(2026, 11, 30, 14, 0), first.getOpenTime());
        assertEquals(LocalDateTime.of(2026, 11, 30, 14, 5), first.getCloseTime());
        assertEquals(1_000L, first.getVolume());
        assertEquals(LocalDateTime.of(2026, 11, 30, 14, 5), live("QCOM").openTime());
    }
}