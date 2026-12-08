package com.tradingbot.strategy.daily;

import com.tradingbot.broker.adapter.BrokerAdapter;
import com.tradingbot.config.PaperExecutionProperties;
import com.tradingbot.ibkr.IBKRClientService;
import com.tradingbot.livetrader.LiveTraderRuntimeState;
import com.tradingbot.paper.BrokerOrderGate;
import com.tradingbot.paper.IbkrGatewaySafetyService;
import com.tradingbot.paper.PaperExecutionStateService;
import com.tradingbot.paper.PaperOrderPlacementService;
import com.tradingbot.runtime.RuntimeProfileService;
import com.tradingbot.strategy.StrategyController;
import com.tradingbot.strategy.StrategySelectionService;
import com.tradingbot.strategy.pkj025.Pkj025DailyService;
import com.tradingbot.strategy.pkj025.Pkj025Scheduler;
import com.tradingbot.strategy.pkj025.Pkj025Strategy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/** IBKR order safety for daily strategies: real BrokerOrderGate, simulator-only fills, no broker client. */
class DailyOrderRouterTest {

    LiveTraderRuntimeState runtimeState;
    RuntimeProfileService runtimeProfile;
    IBKRClientService ibkr;
    PaperExecutionProperties props;
    DailyOrderRouter router;

    @BeforeEach
    void setUp() {
        runtimeState = mock(LiveTraderRuntimeState.class);
        runtimeProfile = mock(RuntimeProfileService.class);
        ibkr = mock(IBKRClientService.class);
        props = new PaperExecutionProperties();
        BrokerOrderGate gate = new BrokerOrderGate(runtimeState, mock(PaperExecutionStateService.class), props,
                runtimeProfile, ibkr, mock(IbkrGatewaySafetyService.class));
        router = new DailyOrderRouter(gate, props);
    }

    @Test
    void liveRuntimeIsBlockedByTheExistingGate() {
        props.setSimulatedFillsOnly(true);
        when(runtimeProfile.isLiveRuntime()).thenReturn(true);
        DailyOrderRouter.RouteDecision d = router.decide();
        assertThat(d.simulatedFillAllowed()).isFalse();
        assertThat(d.reason()).contains("BrokerOrderGate").contains("LIVE");
    }

    @Test
    void killSwitchBlocks() {
        props.setSimulatedFillsOnly(true);
        when(runtimeState.isKillSwitchActive()).thenReturn(true);
        assertThat(router.decide().simulatedFillAllowed()).isFalse();
    }

    @Test
    void withoutSimulatorFlagNothingFills_evenIfBrokerEnvironmentWouldAllow() {
        props.setSimulatedFillsOnly(false);
        DailyOrderRouter.RouteDecision d = router.decide();
        assertThat(d.simulatedFillAllowed()).isFalse();
    }

    @Test
    void simulatorFillAllowedOnlyWithSimulatorFlag_andNeverTouchesIbkr() {
        props.setSimulatedFillsOnly(true);
        DailyOrderRouter.RouteDecision d = router.decide();
        assertThat(d.simulatedFillAllowed()).isTrue();
        assertThat(d.reason()).startsWith("SIMULATED");
        verifyNoInteractions(ibkr);
    }

    @Test
    void noStrategyClassHoldsABrokerClient() {
        Set<Class<?>> forbidden = Set.of(IBKRClientService.class, PaperOrderPlacementService.class, BrokerAdapter.class,
                com.ib.client.EClientSocket.class);
        for (Class<?> c : List.of(DailyOrderRouter.class, Pkj025DailyService.class, Pkj025Scheduler.class,
                Pkj025Strategy.class, StrategySelectionService.class, StrategyController.class)) {
            for (Field f : c.getDeclaredFields()) {
                assertThat(forbidden).as(c.getSimpleName() + "." + f.getName()).doesNotContain(f.getType());
            }
        }
    }
}