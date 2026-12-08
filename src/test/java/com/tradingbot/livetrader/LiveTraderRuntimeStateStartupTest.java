package com.tradingbot.livetrader;

import com.tradingbot.bearishassist.BearishAssistService;
import com.tradingbot.intelligence.live.BackgroundHydrationOrchestrator;
import com.tradingbot.paper.PaperExecutionMode;
import com.tradingbot.runtime.RuntimeExecutionSafetyGuard;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class LiveTraderRuntimeStateStartupTest {

    private LiveTraderRuntimeState state() {
        return new LiveTraderRuntimeState(mock(BackgroundHydrationOrchestrator.class), mock(BearishAssistService.class),
                mock(RuntimeExecutionSafetyGuard.class));
    }

    @Test
    void defaultStartsWithScanningOff() {
        LiveTraderRuntimeState s = state();
        s.applyScanningStartupDefault();
        assertThat(s.isScanningEnabled()).isFalse();
    }

    @Test
    void startupPropertyTurnsOnScanningOnlyAndNeverExecution() {
        LiveTraderRuntimeState s = state();
        ReflectionTestUtils.setField(s, "scanningOnStartup", true);
        s.applyScanningStartupDefault();
        assertThat(s.isScanningEnabled()).isTrue();
        assertThat(s.isAutoExecutionEnabled()).isFalse();
        assertThat(s.getExecutionMode()).isEqualTo(PaperExecutionMode.OFF);
        assertThat(s.isTelegramEnabled()).isFalse();
        assertThat(s.isKillSwitchActive()).isFalse();
    }
}