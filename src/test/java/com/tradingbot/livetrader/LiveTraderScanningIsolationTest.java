package com.tradingbot.livetrader;

import com.tradingbot.bearishassist.BearishAssistMode;
import com.tradingbot.bearishassist.BearishAssistService;
import com.tradingbot.intelligence.live.BackgroundHydrationOrchestrator;
import com.tradingbot.intelligence.live.HydrationControlsDto;
import com.tradingbot.intelligence.situational.MarketHeartbeatService;
import com.tradingbot.ibkr.stream.DynamicLiveStreamOrchestrator;
import com.tradingbot.livetrader.execution.ExecutionSafetyService;
import com.tradingbot.livetrader.portfolio.PortfolioOrchestrationService;
import com.tradingbot.livetrader.readiness.ExecutionReadinessService;
import com.tradingbot.paper.ExecutionControlService;
import com.tradingbot.paper.PaperExecutionMode;
import com.tradingbot.paper.PaperExecutionStateService;
import com.tradingbot.runtime.RuntimeExecutionSafetyGuard;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LiveTraderScanningIsolationTest {

    @Mock
    private BackgroundHydrationOrchestrator hydration;
    @Mock
    private BearishAssistService bearishAssist;
    @Mock
    private RuntimeExecutionSafetyGuard guard;

    @Mock
    private LiveTraderSnapshotService snapshotService;
    @Mock
    private LiveTraderRuntimeState runtimeState;
    @Mock
    private PaperExecutionStateService paperExecutionStateService;
    @Mock
    private LiveTraderOperationalService operationalService;
    @Mock
    private ExecutionSafetyService safetyService;
    @Mock
    private PortfolioOrchestrationService portfolioOrchestrationService;
    @Mock
    private MarketHeartbeatService marketHeartbeatService;
    @Mock
    private DynamicLiveStreamOrchestrator streamOrchestrator;
    @Mock
    private ExecutionReadinessService executionReadinessService;
    @Mock
    private ExecutionControlService executionControl;

    @InjectMocks
    private LiveTraderController controller;

    @Test
    void freshRuntimeStartsWithScanningOff() {
        LiveTraderRuntimeState state = new LiveTraderRuntimeState(hydration, bearishAssist, guard);
        when(hydration.controlsSnapshot()).thenReturn(new HydrationControlsDto(false, 0));
        when(bearishAssist.getMode()).thenReturn(BearishAssistMode.LONG_ONLY);

        assertFalse(state.isScanningEnabled());
        assertFalse(state.snapshot().scanningEnabled());
        assertFalse(state.isTelegramEnabled());
        assertFalse(state.isAutoExecutionEnabled());
        assertFalse(state.isKillSwitchActive());
        assertEquals(PaperExecutionMode.OFF, state.getExecutionMode());
    }

    @Test
    void scanningOnAndOffLeavesExecutionTelegramAndAutoUntouched() {
        LiveTraderRuntimeState state = new LiveTraderRuntimeState(hydration, bearishAssist, guard);
        state.apply(new LiveTraderDtos.SetRuntimeControlsRequest(
                null, false, false, PaperExecutionMode.OFF, null, null));

        state.setScanningEnabled(true);
        assertTrue(state.isScanningEnabled());
        assertFalse(state.isTelegramEnabled());
        assertFalse(state.isAutoExecutionEnabled());
        assertEquals(PaperExecutionMode.OFF, state.getExecutionMode());

        state.setScanningEnabled(false);
        assertFalse(state.isScanningEnabled());
        assertFalse(state.isTelegramEnabled());
        assertFalse(state.isAutoExecutionEnabled());
        assertEquals(PaperExecutionMode.OFF, state.getExecutionMode());
        verify(guard, never()).coerceAutoExecutionEnabled(true);
    }

    @Test
    void dedicatedEndpointDoesNotCallPaperModeOrExecutionGuard() {
        when(runtimeState.snapshot()).thenReturn(new LiveTraderDtos.RuntimeControlsDto(
                true, false, false, PaperExecutionMode.OFF, BearishAssistMode.LONG_ONLY, false, 0, false));

        controller.setScanning(new LiveTraderDtos.SetScanningRequest(true));
        controller.setScanning(new LiveTraderDtos.SetScanningRequest(false));

        verify(runtimeState).setScanningEnabled(true);
        verify(runtimeState).setScanningEnabled(false);
        verifyNoInteractions(
                paperExecutionStateService,
                guard,
                safetyService,
                snapshotService,
                operationalService,
                portfolioOrchestrationService,
                streamOrchestrator,
                executionReadinessService
        );
    }

    @Test
    void killSwitchRejectsScanningOnWithoutTurningOtherControlsBackOn() {
        LiveTraderRuntimeState state = new LiveTraderRuntimeState(hydration, bearishAssist, guard);
        when(hydration.controlsSnapshot()).thenReturn(new HydrationControlsDto(false, 0));
        when(bearishAssist.getMode()).thenReturn(BearishAssistMode.LONG_ONLY);
        state.activateKillSwitch();
        assertFalse(state.isScanningEnabled());
        assertEquals(PaperExecutionMode.OFF, state.getExecutionMode());

        assertThrows(IllegalStateException.class, () -> state.setScanningEnabled(true));
        assertFalse(state.isScanningEnabled());
        assertFalse(state.snapshot().scanningEnabled());
        assertTrue(state.isKillSwitchActive());
        assertFalse(state.isAutoExecutionEnabled());
        assertFalse(state.isTelegramEnabled());
        assertEquals(PaperExecutionMode.OFF, state.getExecutionMode());
        verifyNoInteractions(guard);
    }

    @Test
    void killSwitchStillAllowsScanningOffAndDoesNotClearTheSwitch() {
        LiveTraderRuntimeState state = new LiveTraderRuntimeState(hydration, bearishAssist, guard);
        when(hydration.controlsSnapshot()).thenReturn(new HydrationControlsDto(false, 0));
        when(bearishAssist.getMode()).thenReturn(BearishAssistMode.LONG_ONLY);
        state.apply(new LiveTraderDtos.SetRuntimeControlsRequest(
                false, true, false, PaperExecutionMode.OFF, null, null));
        state.activateKillSwitch();

        state.setScanningEnabled(false);

        assertFalse(state.snapshot().scanningEnabled());
        assertFalse(state.isScanningEnabled());
        assertTrue(state.isKillSwitchActive());
        assertTrue(state.isTelegramEnabled());
        assertFalse(state.isAutoExecutionEnabled());
        assertEquals(PaperExecutionMode.OFF, state.getExecutionMode());
        verify(guard, never()).coerceAutoExecutionEnabled(true);
    }

    @Test
    void killSwitchEnableIsHttpConflict() {
        doThrow(new IllegalStateException("Kill switch is active; scanning stays off"))
                .when(runtimeState).setScanningEnabled(true);

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> controller.setScanning(new LiveTraderDtos.SetScanningRequest(true)));

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        verifyNoInteractions(paperExecutionStateService, guard, safetyService, streamOrchestrator);
    }

    @Test
    void aggregateRuntimeUpdateCannotTurnScanningOn() {
        LiveTraderRuntimeState state = new LiveTraderRuntimeState(hydration, bearishAssist, guard);
        when(hydration.controlsSnapshot()).thenReturn(new HydrationControlsDto(false, 0));
        when(bearishAssist.getMode()).thenReturn(BearishAssistMode.LONG_ONLY);

        state.apply(new LiveTraderDtos.SetRuntimeControlsRequest(
                true, null, null, null, null, true));

        assertFalse(state.isScanningEnabled());
        assertFalse(state.snapshot().scanningEnabled());
        verify(hydration).setEnabled(true);
        verify(bearishAssist, never()).setMode(any());
    }

    @Test
    void explicitPutAssistActivationAndOffDoNotTouchScanning() {
        when(runtimeState.snapshot()).thenReturn(new LiveTraderDtos.RuntimeControlsDto(
                false, false, false, PaperExecutionMode.OFF, BearishAssistMode.LONG_ONLY, false, 0, false));

        controller.setBearishAssistMode("LONG_PLUS_PUT_ASSIST");
        controller.setBearishAssistMode("LONG_ONLY");

        verify(runtimeState).setBearishAssistMode(BearishAssistMode.LONG_PLUS_PUT_ASSIST);
        verify(runtimeState).setBearishAssistMode(BearishAssistMode.LONG_ONLY);
        verify(runtimeState, never()).apply(any());
        verify(runtimeState, never()).setScanningEnabled(true);
    }

    @Test
    void missingPutAssistModeIsRejected() {
        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> controller.setBearishAssistMode(" "));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        verify(runtimeState, never()).apply(any());
        verify(runtimeState, never()).setBearishAssistMode(any());
        verify(runtimeState, never()).setScanningEnabled(true);
    }

    @Test
    void aggregateRuntimeUpdateCannotTurnPutAssistOn() {
        LiveTraderRuntimeState state = new LiveTraderRuntimeState(hydration, bearishAssist, guard);
        when(hydration.controlsSnapshot()).thenReturn(new HydrationControlsDto(false, 0));
        when(bearishAssist.getMode()).thenReturn(BearishAssistMode.LONG_ONLY);

        state.apply(new LiveTraderDtos.SetRuntimeControlsRequest(
                null, null, null, null, BearishAssistMode.LONG_PLUS_PUT_ASSIST, null));

        verify(bearishAssist, never()).setMode(any());
        assertEquals(BearishAssistMode.LONG_ONLY, state.snapshot().bearishAssistMode());
    }

    @Test
    void aggregateRuntimeUpdateCanTurnPutAssistOff() {
        LiveTraderRuntimeState state = new LiveTraderRuntimeState(hydration, bearishAssist, guard);

        state.apply(new LiveTraderDtos.SetRuntimeControlsRequest(
                null, null, null, null, BearishAssistMode.LONG_ONLY, null));

        verify(bearishAssist).setMode(BearishAssistMode.LONG_ONLY);
    }

    @Test
    void dedicatedPutAssistEndpointIsTheEnablePath() {
        LiveTraderRuntimeState state = new LiveTraderRuntimeState(hydration, bearishAssist, guard);
        when(bearishAssist.setMode(BearishAssistMode.LONG_PLUS_PUT_ASSIST))
                .thenReturn(BearishAssistMode.LONG_PLUS_PUT_ASSIST);

        state.setBearishAssistMode(BearishAssistMode.LONG_PLUS_PUT_ASSIST);

        verify(bearishAssist).setMode(BearishAssistMode.LONG_PLUS_PUT_ASSIST);
    }

    @Test
    void aggregateRuntimeUpdateCannotEnableExecution() {
        LiveTraderRuntimeState state = new LiveTraderRuntimeState(hydration, bearishAssist, guard);

        state.apply(new LiveTraderDtos.SetRuntimeControlsRequest(
                null, null, true, PaperExecutionMode.PAPER_RESEARCH, null, null));

        assertFalse(state.isAutoExecutionEnabled());
        assertEquals(PaperExecutionMode.OFF, state.getExecutionMode());
    }

    @Test
    void aggregateRuntimeUpdateCanTurnExecutionOff() {
        LiveTraderRuntimeState state = new LiveTraderRuntimeState(hydration, bearishAssist, guard);

        state.apply(new LiveTraderDtos.SetRuntimeControlsRequest(
                null, null, false, PaperExecutionMode.OFF, null, null));

        assertFalse(state.isAutoExecutionEnabled());
        assertEquals(PaperExecutionMode.OFF, state.getExecutionMode());
    }

    @Test
    void controllerAggregateDoesNotForwardPaperResearch() {
        controller.setRuntime(new LiveTraderDtos.SetRuntimeControlsRequest(
                null, null, true, PaperExecutionMode.PAPER_RESEARCH, null, null));

        verify(executionControl, never()).enablePaperResearch();
        verify(runtimeState).apply(any());
    }

    @Test
    void dedicatedExecutionEndpointEnablesPaperResearch() {
        when(runtimeState.snapshot()).thenReturn(new LiveTraderDtos.RuntimeControlsDto(
                false, false, true, PaperExecutionMode.PAPER_RESEARCH,
                BearishAssistMode.LONG_ONLY, false, 0, false));
        when(executionControl.sharedMode()).thenReturn(PaperExecutionMode.PAPER_RESEARCH);

        controller.setExecution(new LiveTraderDtos.SetExecutionRequest(true));

        verify(executionControl).enablePaperResearch();
        verify(runtimeState, never()).apply(any());
    }

    @Test
    void missingExecutionEnabledIsRejected() {
        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> controller.setExecution(new LiveTraderDtos.SetExecutionRequest(null)));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        verify(executionControl, never()).enablePaperResearch();
        verify(executionControl, never()).disable();
    }

    @Test
    void missingEnabledIsRejected() {
        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> controller.setScanning(new LiveTraderDtos.SetScanningRequest(null)));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        verifyNoInteractions(runtimeState);
        verifyNoInteractions(paperExecutionStateService);
    }
}
