package com.tradingbot.dataintegrity.recovery;

import com.tradingbot.candle.CandleWriteService;
import com.tradingbot.config.TradingProperties;
import com.tradingbot.dataintegrity.continuity.CandleContinuityValidator;
import com.tradingbot.dataintegrity.integrity.IntegrityStateManager;
import com.tradingbot.dataintegrity.rebuild.RollingStateRebuildEngine;
import com.tradingbot.dataintegrity.telemetry.DataIntegrityTelemetryService;
import com.tradingbot.historical.CandleHistoryService;
import com.tradingbot.ibkr.HistoricalDataService;
import com.tradingbot.ibkr.IBKRClientService;
import com.tradingbot.models.Candle;
import com.tradingbot.recovery.RecoveryFixtures;
import com.tradingbot.replay.ReplayRuntimeMode;
import com.tradingbot.repository.CandleRepository;
import com.tradingbot.services.TradingPipelineService;
import com.tradingbot.services.TradingSymbolService;
import com.tradingbot.symbol.SymbolContextRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Broker, database, timeout, empty, and restart failures. Fakes only.
 */
class RecoveryFailureAndRetryTest {

    @Test
    void ibkrUnavailable_returnsZero_withoutStartingARequest() {
        HistoricalDataService historical = mock(HistoricalDataService.class);
        IBKRClientService ibkr = mock(IBKRClientService.class);
        when(ibkr.isConnected()).thenReturn(false);
        HistoricalGapBackfillService service = new HistoricalGapBackfillService(historical, ibkr);
        assertEquals(0, service.backfillSymbol("AAPL", 30));
        assertEquals(0, service.backfillSymbols(List.of("AAPL", "MSFT"), 30));
        verify(historical, never()).startRecovery(anyString(), anyInt(), any());
        verify(ibkr, never()).fireRecoveryHistoricalRequest(any(), anyInt());
    }

    @Test
    void timeout_returnsZero_andALaterCallbackDoesNotThrow() {
        HistoricalDataService historical = mock(HistoricalDataService.class);
        IBKRClientService ibkr = mock(IBKRClientService.class);
        when(ibkr.isConnected()).thenReturn(true);
        AtomicReference<Consumer<Integer>> callback = new AtomicReference<>();
        when(historical.startRecovery(eq("AAPL"), eq(30), any())).thenAnswer(inv -> {
            callback.set(inv.getArgument(2));
            return java.util.Optional.of(new HistoricalDataService.HistoricalPreloadJob(9001, "AAPL", null));
        });
        HistoricalGapBackfillService service = new HistoricalGapBackfillService(historical, ibkr);
        service.awaitTimeoutSeconds = 0;
        assertEquals(0, service.backfillSymbol("AAPL", 30));
        assertDoesNotThrow(() -> callback.get().accept(4));
        verify(ibkr).fireRecoveryHistoricalRequest(any(), eq(30));
    }

    @Test
    void retryAfterTimeout_completesOnce() {
        HistoricalDataService historical = mock(HistoricalDataService.class);
        IBKRClientService ibkr = mock(IBKRClientService.class);
        when(ibkr.isConnected()).thenReturn(true);
        when(historical.startRecovery(eq("AAPL"), eq(30), any())).thenAnswer(inv -> {
            Consumer<Integer> callback = inv.getArgument(2);
            callback.accept(2);
            return java.util.Optional.of(new HistoricalDataService.HistoricalPreloadJob(9002, "AAPL", null));
        });
        HistoricalGapBackfillService service = new HistoricalGapBackfillService(historical, ibkr);
        service.awaitTimeoutSeconds = 0;
        assertEquals(2, service.backfillSymbol("AAPL", 30));
        assertEquals(2, service.backfillSymbol("AAPL", 30));
    }

    @Test
    void emptyCompletion_isReportedAsZeroBars() {
        HistoricalDataService historical = mock(HistoricalDataService.class);
        IBKRClientService ibkr = mock(IBKRClientService.class);
        when(ibkr.isConnected()).thenReturn(true);
        when(historical.startRecovery(anyString(), anyInt(), any())).thenAnswer(inv -> {
            Consumer<Integer> callback = inv.getArgument(2);
            callback.accept(0);
            return java.util.Optional.of(new HistoricalDataService.HistoricalPreloadJob(9003, "AAPL", null));
        });
        HistoricalGapBackfillService service = new HistoricalGapBackfillService(historical, ibkr);
        assertEquals(0, service.backfillSymbol("AAPL", 30));
    }

    @Test
    void recoveryRefusedWhileBatchPreloadIsActive() {
        HistoricalDataService historical = new HistoricalDataService(
                new CandleWriteService(mock(CandleRepository.class)),
                new TradingProperties(),
                mock(TradingPipelineService.class),
                new SymbolContextRegistry());
        assertTrue(historical.startBatch(List.of("AAPL"), () -> { }));
        IBKRClientService ibkr = mock(IBKRClientService.class);
        when(ibkr.isConnected()).thenReturn(true);
        HistoricalGapBackfillService service = new HistoricalGapBackfillService(historical, ibkr);
        assertEquals(0, service.backfillSymbol("MSFT", 30));
        verify(ibkr, never()).fireRecoveryHistoricalRequest(any(), anyInt());
    }

    @Test
    void gapRecovery_whenIbkrBackfillSavesNothing_rebuildsFromCandlesAlreadyStored() {
        Fixture f = new Fixture();
        Candle kept = candle();
        when(f.history.recentSessionCandles("AAPL", 120)).thenReturn(List.of(kept));
        when(f.backfill.backfillSymbols(any(), eq(30))).thenReturn(0);
        f.service.backfillAndRebuild(() -> { });
        verify(f.rebuild).rebuildSymbol(eq("AAPL"), any(), eq(List.of(kept)), anyInt());
        verify(f.rebuild, never()).resetLifecycle(anyString());
        assertFalse(f.service.recoveryInProgress());
    }

    @Test
    void gapRecovery_whenTheDatabaseReadFails_doesNotRebuild_andReleasesTheGuard() {
        Fixture f = new Fixture();
        when(f.backfill.backfillSymbols(any(), anyInt())).thenReturn(1);
        when(f.history.recentSessionCandles(anyString(), anyInt()))
                .thenThrow(new DataAccessResourceFailureException("database unavailable"));
        AtomicBoolean finished = new AtomicBoolean();
        f.service.backfillAndRebuild(() -> finished.set(true));
        verify(f.rebuild, never()).rebuildSymbol(anyString(), any(), any(), anyInt());
        assertTrue(finished.get());
        assertFalse(f.service.recoveryInProgress());
        verify(f.telemetry).recordInline(eq("GAP_RECOVERY_FAILED"), any());
    }

    @Test
    void gapRecovery_retryAfterFailure_runsTheBackfillAgain() {
        Fixture f = new Fixture();
        when(f.backfill.backfillSymbols(any(), anyInt()))
                .thenThrow(new IllegalStateException("timeout"))
                .thenReturn(3);
        when(f.history.recentSessionCandles(anyString(), anyInt())).thenReturn(List.of(candle()));
        f.service.backfillAndRebuild(() -> { });
        f.service.backfillAndRebuild(() -> { });
        verify(f.backfill, times(2)).backfillSymbols(any(), eq(30));
        verify(f.rebuild, times(1)).rebuildSymbol(anyString(), any(), any(), anyInt());
        assertFalse(f.service.recoveryInProgress());
    }

    @Test
    void secondRecoveryWhileOneIsRunning_doesNotStartAnotherBackfill() throws Exception {
        Fixture f = new Fixture();
        CountDownLatch entered = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        when(f.backfill.backfillSymbols(any(), anyInt())).thenAnswer(inv -> {
            entered.countDown();
            assertTrue(release.await(5, TimeUnit.SECONDS));
            return 0;
        });
        when(f.history.recentSessionCandles(anyString(), anyInt())).thenReturn(List.of());
        AtomicBoolean secondFinished = new AtomicBoolean();
        Thread worker = new Thread(() -> f.service.backfillAndRebuild(() -> { }));
        worker.start();
        assertTrue(entered.await(5, TimeUnit.SECONDS));
        f.service.backfillAndRebuild(() -> secondFinished.set(true));
        assertFalse(secondFinished.get());
        verify(f.backfill, times(1)).backfillSymbols(any(), anyInt());
        release.countDown();
        worker.join(5_000);
        assertFalse(worker.isAlive());
        assertFalse(f.service.recoveryInProgress());
    }

    @Test
    void freshSession_doesNotRequestHistoricalBars() {
        Fixture f = new Fixture();
        when(f.state.isNewSessionSinceDisconnect()).thenReturn(true);
        when(f.history.recentSessionCandles(anyString(), anyInt())).thenReturn(List.of(candle()));
        f.service.backfillAndRebuild(() -> { });
        verify(f.backfill, never()).backfillSymbols(any(), anyInt());
        verify(f.rebuild).resetLifecycle("AAPL");
        verify(f.rebuild).rebuildSymbol(eq("AAPL"), any(), any(), anyInt());
    }

    @Test
    void replayMode_skipsRecovery() {
        Fixture f = new Fixture();
        when(f.replay.isReplayActive()).thenReturn(true);
        AtomicBoolean finished = new AtomicBoolean();
        f.service.backfillAndRebuild(() -> finished.set(true));
        assertTrue(finished.get());
        verify(f.backfill, never()).backfillSymbols(any(), anyInt());
        verify(f.history, never()).recentSessionCandles(anyString(), anyInt());
        assertFalse(f.service.recoveryInProgress());
    }

    private static Candle candle() {
        LocalDateTime open = LocalDateTime.of(RecoveryFixtures.NORMAL, LocalTime.of(15, 55));
        return Candle.builder()
                .symbol("AAPL").timeframe("5MIN")
                .open(BigDecimal.ONE).high(BigDecimal.TEN).low(BigDecimal.ONE).close(BigDecimal.TEN)
                .volume(5L).openTime(open).closeTime(open.plusMinutes(5))
                .build();
    }

    private static void setInt(Object target, String name, int value) throws Exception {
        var field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.setInt(target, value);
    }

    private static final class Fixture {
        final CandleHistoryService history = mock(CandleHistoryService.class);
        final TradingSymbolService symbols = mock(TradingSymbolService.class);
        final ReplayRuntimeMode replay = mock(ReplayRuntimeMode.class);
        final DataIntegrityTelemetryService telemetry = mock(DataIntegrityTelemetryService.class);
        final RollingStateRebuildEngine rebuild = mock(RollingStateRebuildEngine.class);
        final HistoricalGapBackfillService backfill = mock(HistoricalGapBackfillService.class);
        final IntegrityStateManager state = mock(IntegrityStateManager.class);
        final GapRecoveryService service;

        Fixture() {
            RecoveryDowntimePolicy policy = new RecoveryDowntimePolicy();
            try {
                setInt(policy, "backfillMinutes", 30);
                setInt(policy, "partialRebuildMinutes", 60);
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
            when(symbols.getEnabledSymbolSet()).thenReturn(Set.of("AAPL"));
            when(state.disconnectMinutes()).thenReturn(10L);
            when(state.isNewSessionSinceDisconnect()).thenReturn(false);
            when(replay.isReplayActive()).thenReturn(false);
            service = new GapRecoveryService(
                    history,
                    new CandleContinuityValidator(),
                    new SymbolContextRegistry(),
                    symbols,
                    replay,
                    telemetry,
                    rebuild,
                    backfill,
                    policy,
                    state);
        }
    }
}
