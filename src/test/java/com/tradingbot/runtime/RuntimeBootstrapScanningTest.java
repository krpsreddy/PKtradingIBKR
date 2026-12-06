package com.tradingbot.runtime;

import com.tradingbot.bearishassist.BearishAssistMode;
import com.tradingbot.bearishassist.BearishAssistService;
import com.tradingbot.config.PaperExecutionProperties;
import com.tradingbot.intelligence.live.BackgroundHydrationOrchestrator;
import com.tradingbot.intelligence.live.HydrationControlsDto;
import com.tradingbot.livetrader.LiveTraderRuntimeState;
import com.tradingbot.paper.PaperExecutionMode;
import com.tradingbot.paper.PaperExecutionStateService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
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
        bootstrap = new RuntimeBootstrap(profile, guard, state, paperExecutionState, paperExecutionProperties);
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
        when(profile.isPaperRuntime()).thenReturn(true);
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
    void autoPaperStartupDoesNotTurnScanningOn() {
        when(profile.isPaperRuntime()).thenReturn(true);
        when(profile.allowsAutoPaper()).thenReturn(true);
        when(profile.isAutoPaperEnabled()).thenReturn(true);

        bootstrap.onReady();

        assertFalse(state.isScanningEnabled());
        assertFalse(state.snapshot().scanningEnabled());
        assertFalse(state.isTelegramEnabled());
        assertFalse(state.isKillSwitchActive());
        assertTrue(state.isAutoExecutionEnabled());
        assertEquals(PaperExecutionMode.PAPER_RESEARCH, state.getExecutionMode());
        assertEquals(BearishAssistMode.LONG_ONLY, state.snapshot().bearishAssistMode());
        verify(paperExecutionState).setMode(PaperExecutionMode.PAPER_RESEARCH);
        verify(bearishAssist, never()).setMode(any());
        verify(hydration, never()).setEnabled(true);
    }
}
