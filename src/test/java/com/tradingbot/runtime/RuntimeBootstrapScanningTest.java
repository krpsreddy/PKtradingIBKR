package com.tradingbot.runtime;

import com.tradingbot.bearishassist.BearishAssistMode;
import com.tradingbot.bearishassist.BearishAssistService;
import com.tradingbot.config.PaperExecutionProperties;
import com.tradingbot.intelligence.live.BackgroundHydrationOrchestrator;
import com.tradingbot.intelligence.live.HydrationControlsDto;
import com.tradingbot.livetrader.LiveTraderRuntimeState;
import com.tradingbot.paper.BrokerOrderGate;
import com.tradingbot.paper.ExecutionControlService;
import com.tradingbot.paper.PaperExecutionMode;
import com.tradingbot.paper.PaperExecutionStateService;
import com.tradingbot.paper.PaperOrderPlacementService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RuntimeBootstrapScanningTest {

    @Mock
    private RuntimeProfileService profile;
    @Mock
    private PaperExecutionStateService paperExecutionState;
    @Mock
    private PaperExecutionProperties paperExecutionProperties;
    @Mock
    private BackgroundHydrationOrchestrator hydration;
    @Mock
    private BearishAssistService bearishAssist;

    private LiveTraderRuntimeState state;
    private RuntimeBootstrap bootstrap;

    @BeforeEach
    void setUp() {
        RuntimeExecutionSafetyGuard guard = new RuntimeExecutionSafetyGuard(profile);
        state = new LiveTraderRuntimeState(hydration, bearishAssist, guard);
        BrokerOrderGate gate = mock(BrokerOrderGate.class);
        when(gate.closeBoundary(any())).thenAnswer(invocation -> {
            invocation.getArgument(0, Runnable.class).run();
            return java.util.Set.of();
        });
        ExecutionControlService executionControl = new ExecutionControlService(
                state, paperExecutionState, bearishAssist, guard, gate, mock(PaperOrderPlacementService.class));
        bootstrap = new RuntimeBootstrap(profile, guard, state, paperExecutionProperties, executionControl);
        when(hydration.controlsSnapshot()).thenReturn(new HydrationControlsDto(false, 0));
        when(bearishAssist.getMode()).thenReturn(BearishAssistMode.LONG_ONLY);
        when(profile.snapshot()).thenReturn(new RuntimeProfileDto(
                "PAPER", "MANUAL_ASSIST", 8180, 1, "STRICT", "PAPER_GATEWAY", false, false));
        when(profile.isLiveRuntime()).thenReturn(false);
        when(paperExecutionProperties.isResearchEnabled()).thenReturn(false);
        when(paperExecutionProperties.isSimulatedFillsOnly()).thenReturn(false);
    }

    @Test
    void manualAssistStartupLeavesScanningOff() {
        when(profile.allowsAutoPaper()).thenReturn(false);
        when(profile.isAutoPaperEnabled()).thenReturn(false);

        bootstrap.onReady();

        assertFalse(state.isScanningEnabled());
        assertFalse(state.snapshot().scanningEnabled());
        assertFalse(state.isTelegramEnabled());
        assertFalse(state.isAutoExecutionEnabled());
        assertFalse(state.isKillSwitchActive());
        assertEquals(PaperExecutionMode.OFF, state.getExecutionMode());
        assertEquals(BearishAssistMode.LONG_ONLY, state.snapshot().bearishAssistMode());
        verify(paperExecutionState).setMode(PaperExecutionMode.OFF);
        verify(bearishAssist, never()).setMode(any());
        verify(hydration, never()).setEnabled(true);
    }

    @Test
    void autoPaperConfigurationDoesNotArmExecution() {
        when(profile.allowsAutoPaper()).thenReturn(true);
        when(profile.isAutoPaperEnabled()).thenReturn(true);

        bootstrap.onReady();

        assertFalse(state.isScanningEnabled());
        assertFalse(state.isTelegramEnabled());
        assertFalse(state.isAutoExecutionEnabled());
        assertFalse(state.isKillSwitchActive());
        assertEquals(PaperExecutionMode.OFF, state.getExecutionMode());
        assertEquals(BearishAssistMode.LONG_ONLY, state.snapshot().bearishAssistMode());
        verify(paperExecutionState).setMode(PaperExecutionMode.OFF);
        verify(paperExecutionState, never()).setMode(PaperExecutionMode.PAPER_RESEARCH);
        verify(bearishAssist, never()).setMode(any());
        verify(hydration, never()).setEnabled(true);
    }

    @Test
    void scanningOnStartupSurvivesReadyEventAndExecutionStaysOff() {
        when(profile.allowsAutoPaper()).thenReturn(true);
        when(profile.isAutoPaperEnabled()).thenReturn(true);
        org.springframework.test.util.ReflectionTestUtils.setField(state, "scanningOnStartup", true);
        org.springframework.test.util.ReflectionTestUtils.invokeMethod(state, "applyScanningStartupDefault");

        bootstrap.onReady();

        org.junit.jupiter.api.Assertions.assertTrue(state.isScanningEnabled());
        org.junit.jupiter.api.Assertions.assertTrue(state.snapshot().scanningEnabled());
        assertFalse(state.isTelegramEnabled());
        assertFalse(state.isAutoExecutionEnabled());
        assertFalse(state.isKillSwitchActive());
        assertEquals(PaperExecutionMode.OFF, state.getExecutionMode());
        verify(paperExecutionState).setMode(PaperExecutionMode.OFF);
        verify(paperExecutionState, never()).setMode(PaperExecutionMode.PAPER_RESEARCH);
    }
}
