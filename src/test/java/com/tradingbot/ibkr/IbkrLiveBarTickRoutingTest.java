package com.tradingbot.ibkr;

import com.ib.client.TickType;
import com.tradingbot.candle.CandleAggregatorService;
import com.tradingbot.config.IBKRProperties;
import com.tradingbot.config.TradingProperties;
import com.tradingbot.ibkr.connection.IbkrReadinessGate;
import com.tradingbot.ibkr.connection.VerifiedStreamRegistry;
import com.tradingbot.ibkr.diagnostics.StreamPipelineDiagnostics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

import java.lang.reflect.Field;
import java.util.Map;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Regression tests for the IBKR tick handler feeding the live 5-minute bar builder.
 * No IBKR connection is opened: ticks are delivered directly to the handler.
 */
@SuppressWarnings("unchecked")
class IbkrLiveBarTickRoutingTest {

    private CandleAggregatorService aggregator;
    private IBKRClientService client;

    @BeforeEach
    void setUp() throws Exception {
        aggregator = mock(CandleAggregatorService.class);
        client = new IBKRClientService(
                mock(IBKRProperties.class),
                mock(TradingProperties.class),
                aggregator,
                mock(HistoricalDataService.class),
                mock(ObjectProvider.class),
                mock(ObjectProvider.class),
                mock(ObjectProvider.class),
                mock(ObjectProvider.class),
                mock(ObjectProvider.class),
                mock(ObjectProvider.class),
                mock(IbkrReadinessGate.class),
                mock(VerifiedStreamRegistry.class),
                mock(StreamPipelineDiagnostics.class));
        Field f = IBKRClientService.class.getDeclaredField("tickerSymbols");
        f.setAccessible(true);
        ((Map<Integer, String>) f.get(client)).put(7, "AAPL");
    }

    @Test
    void bidAskAndMarkPriceNeverReachTheBar() {
        client.onTickPrice(7, TickType.BID.index(), 354.10);
        client.onTickPrice(7, TickType.ASK.index(), 355.90);
        client.onTickPrice(7, TickType.DELAYED_BID.index(), 354.00);
        client.onTickPrice(7, TickType.DELAYED_ASK.index(), 356.00);
        client.onTickPrice(7, TickType.MARK_PRICE.index(), 355.00);

        verify(aggregator, never()).onTradePrice(anyString(), anyDouble());
        verify(aggregator, never()).onTick(anyString(), anyDouble(), anyLong());
        verify(aggregator, times(5)).onQuoteTick(eq("AAPL"), anyDouble());
    }

    @Test
    void lastAndDelayedLastAreTradePricesWithNoVolumeAttached() {
        client.onTickSize(7, TickType.LAST_SIZE.index(), 400);
        client.onTickPrice(7, TickType.LAST.index(), 355.05);
        client.onTickPrice(7, TickType.DELAYED_LAST.index(), 355.07);

        verify(aggregator).onTradePrice("AAPL", 355.05);
        verify(aggregator).onTradePrice("AAPL", 355.07);
        verify(aggregator, never()).onTradeVolume(anyString(), anyLong());
        verify(aggregator, never()).onTick(anyString(), anyDouble(), anyLong());
    }

    @Test
    void lastSizeIsNotCountedAsBarVolume() {
        client.onTickPrice(7, TickType.LAST.index(), 355.05);
        client.onTickSize(7, TickType.LAST_SIZE.index(), 400);
        client.onTickSize(7, TickType.DELAYED_LAST_SIZE.index(), 300);

        verify(aggregator, never()).onTradeVolume(anyString(), anyLong());
    }

    @Test
    void cumulativeDayVolumeAddsOnlyTheIncrease() {
        client.onTickSize(7, TickType.VOLUME.index(), 1_000_000);   // baseline
        client.onTickSize(7, TickType.VOLUME.index(), 1_002_500);
        client.onTickSize(7, TickType.VOLUME.index(), 1_002_500);   // repeated
        client.onTickSize(7, TickType.DELAYED_VOLUME.index(), 1_003_000);

        verify(aggregator).onTradeVolume("AAPL", 2_500L);
        verify(aggregator).onTradeVolume("AAPL", 500L);
        verify(aggregator, times(2)).onTradeVolume(eq("AAPL"), anyLong());
    }

    @Test
    void sizeTickAfterQuoteDoesNotPutQuotePriceIntoTheBar() {
        client.onTickPrice(7, TickType.BID.index(), 354.10);
        client.onTickSize(7, TickType.LAST_SIZE.index(), 400);
        client.onTickSize(7, TickType.VOLUME.index(), 1_000_000);

        verify(aggregator, never()).onTradePrice(anyString(), anyDouble());
        verify(aggregator, never()).onTick(anyString(), anyDouble(), anyLong());
    }
}