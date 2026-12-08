package com.tradingbot.livetrader;

import com.tradingbot.bearish.BearishOperationalService;
import com.tradingbot.config.PaperExecutionProperties;
import com.tradingbot.decisiontrace.DecisionTraceService;
import com.tradingbot.executionintelligence.ExecutionIntelligenceCoordinator;
import com.tradingbot.intelligence.situational.MarketHeartbeatService;
import com.tradingbot.livetrader.execution.ExecutionSafetyService;
import com.tradingbot.livetrader.execution.ExecutionTelemetryService;
import com.tradingbot.livetrader.portfolio.PortfolioOrchestrationService;
import com.tradingbot.paper.BrokerOrderGate;
import com.tradingbot.paper.ManualExitCooldownService;
import com.tradingbot.paper.PaperExecutionPolicyService;
import com.tradingbot.paper.PaperExecutionResearchService;
import com.tradingbot.paper.PaperExecutionStateService;
import com.tradingbot.runtime.RuntimeProfileService;
import com.tradingbot.strategy.StrategySelectionService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/** Intraday regression: the auto-paper hook behaves as before while the intraday engine is active. */
@ExtendWith(MockitoExtension.class)
class LiveTraderAutoExecutionHookStrategyGuardTest {

    @Mock PaperExecutionResearchService researchService;
    @Mock PaperExecutionStateService paperStateService;
    @Mock LiveTraderRuntimeState runtimeState;
    @Mock ExecutionSafetyService safetyService;
    @Mock ExecutionTelemetryService telemetryService;
    @Mock PortfolioOrchestrationService portfolioOrchestrationService;
    @Mock MarketHeartbeatService marketHeartbeatService;
    @Mock ExecutionIntelligenceCoordinator executionIntelligence;
    @Mock DecisionTraceService decisionTraceService;
    @Mock BearishOperationalService bearishOperationalService;
    @Mock RuntimeProfileService runtimeProfileService;
    @Mock PaperExecutionProperties paperExecutionProperties;
    @Mock PaperExecutionPolicyService policyService;
    @Mock ManualExitCooldownService manualExitCooldownService;
    @Mock BrokerOrderGate brokerOrderGate;
    @Mock StrategySelectionService strategySelectionService;
    @InjectMocks LiveTraderAutoExecutionHook hook;

    @Test
    void intradayActive_hookProceedsToItsExistingChecks() {
        when(strategySelectionService.isIntradayActive()).thenReturn(true);
        when(runtimeState.isAutoExecutionEnabled()).thenReturn(false);
        hook.maybeExecute(null);
        verify(runtimeState).isAutoExecutionEnabled();
        verifyNoInteractions(researchService);
    }

    @Test
    void dailyStrategyActive_intradayOpensNoNewEntries() {
        when(strategySelectionService.isIntradayActive()).thenReturn(false);
        hook.maybeExecute(null);
        verify(runtimeState, never()).isAutoExecutionEnabled();
        verifyNoInteractions(researchService, portfolioOrchestrationService, brokerOrderGate);
    }

    @Test
    void liveRuntimeStillReturnsFirst() {
        when(runtimeProfileService.isLiveRuntime()).thenReturn(true);
        hook.maybeExecute(null);
        verifyNoInteractions(strategySelectionService, researchService);
    }
}