package com.tradingbot.runtime;

import com.tradingbot.bearishassist.BearishAssistService;
import com.tradingbot.intelligence.live.BackgroundHydrationOrchestrator;
import com.tradingbot.livetrader.LiveTraderRuntimeState;
import com.tradingbot.paper.PaperExecutionMode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ExplicitExecutionActivationTest {

    @Mock
    private BackgroundHydrationOrchestrator hydration;
    @Mock
    private BearishAssistService bearishAssist;
    @Mock
    private RuntimeProfileService profile;

    private LiveTraderRuntimeState state;

    @BeforeEach
    void setUp() {
        when(profile.isLiveRuntime()).thenReturn(false);
        state = new LiveTraderRuntimeState(hydration, bearishAssist, new RuntimeExecutionSafetyGuard(profile));
    }

    @Test
    void explicitPaperResearchEnablesAutoExecution() {
        state.applyExplicitExecution(PaperExecutionMode.PAPER_RESEARCH);

        assertTrue(state.isAutoExecutionEnabled());
        assertEquals(PaperExecutionMode.PAPER_RESEARCH, state.getExecutionMode());
        assertFalse(state.isScanningEnabled());
        assertFalse(state.isTelegramEnabled());
    }

    @Test
    void explicitOffClearsExecution() {
        state.applyExplicitExecution(PaperExecutionMode.PAPER_RESEARCH);
        state.applyExplicitExecution(PaperExecutionMode.OFF);

        assertFalse(state.isAutoExecutionEnabled());
        assertEquals(PaperExecutionMode.OFF, state.getExecutionMode());
    }

    @Test
    void liveRuntimeRejectsExplicitPaperExecution() {
        when(profile.isLiveRuntime()).thenReturn(true);

        assertThrows(IllegalStateException.class,
                () -> state.applyExplicitExecution(PaperExecutionMode.PAPER_RESEARCH));
        assertEquals(PaperExecutionMode.OFF, state.getExecutionMode());
        assertFalse(state.isAutoExecutionEnabled());
    }

    @Test
    void killSwitchRejectsExplicitEnable() {
        state.activateKillSwitch();

        assertThrows(IllegalStateException.class,
                () -> state.applyExplicitExecution(PaperExecutionMode.PAPER_RESEARCH));
        assertEquals(PaperExecutionMode.OFF, state.getExecutionMode());
    }
}
