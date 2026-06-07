package com.tradingbot.livetrader.readiness;

import com.tradingbot.config.PaperExecutionProperties;
import com.tradingbot.dataintegrity.DataIntegrityEngine;
import com.tradingbot.dataintegrity.DataIntegritySnapshot;
import com.tradingbot.dataintegrity.ExecutionSafetyIntegrator;
import com.tradingbot.dataintegrity.integrity.RuntimeIntegrityState;
import com.tradingbot.dataintegrity.recovery.GapRecoveryService;
import com.tradingbot.ibkr.IBKRClientService;
import com.tradingbot.intelligence.situational.MarketHeartbeatService;
import com.tradingbot.livetrader.LiveTraderDtos;
import com.tradingbot.livetrader.LiveTraderRuntimeState;
import com.tradingbot.livetrader.LiveTraderSnapshotService;
import com.tradingbot.livetrader.execution.ExecutionSafetyService;
import com.tradingbot.livetrader.portfolio.PortfolioDecisionEngine;
import com.tradingbot.livetrader.portfolio.PortfolioOrchestrationService;
import com.tradingbot.bearish.BearishOperationalService;
import com.tradingbot.executionintelligence.ExecutionIntelligenceCoordinator;
import com.tradingbot.paper.IbkrGatewaySafetyService;
import com.tradingbot.paper.PaperExecutionMode;
import com.tradingbot.paper.PaperExecutionStateService;
import com.tradingbot.bearishassist.BearishAssistMode;
import com.tradingbot.runtime.RuntimeProfileService;
import com.tradingbot.services.MarketHoursService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ExecutionReadinessServiceTest {

    @Mock LiveTraderSnapshotService snapshotService;
    @Mock LiveTraderRuntimeState runtimeState;
    @Mock PaperExecutionStateService paperExecutionState;
    @Mock RuntimeProfileService runtimeProfileService;
    @Mock ExecutionSafetyService safetyService;
    @Mock ExecutionSafetyIntegrator dataIntegrityIntegrator;
    @Mock IbkrGatewaySafetyService gatewaySafetyService;
    @Mock IBKRClientService ibkrClientService;
    @Mock MarketHoursService marketHoursService;
    @Mock MarketHeartbeatService marketHeartbeatService;
    @Mock PortfolioOrchestrationService portfolioOrchestrationService;
    @Mock PortfolioDecisionEngine portfolioDecisionEngine;
    @Mock BearishOperationalService bearishOperationalService;
    @Mock ExecutionIntelligenceCoordinator executionIntelligence;

    private PaperExecutionProperties paperProps;
    private ExecutionReadinessService service;

    @BeforeEach
    void setUp() {
        paperProps = new PaperExecutionProperties();
        paperProps.getResearch().setEnabled(true);
        paperProps.setSimulatedFillsOnly(true);
        paperProps.setIntelligenceEnabled(true);
        service = new ExecutionReadinessService(
                snapshotService,
                runtimeState,
                paperExecutionState,
                paperProps,
                runtimeProfileService,
                safetyService,
                dataIntegrityIntegrator,
                gatewaySafetyService,
                ibkrClientService,
                marketHoursService,
                marketHeartbeatService,
                portfolioOrchestrationService,
                portfolioDecisionEngine,
                bearishOperationalService,
                executionIntelligence
        );
    }

    @Test
    void blockedWhenAutoExecutionDisabled() {
        when(runtimeState.snapshot()).thenReturn(controls(false, true));
        when(paperExecutionState.isResearchInfrastructureEnabled()).thenReturn(true);
        when(runtimeProfileService.allowsAutoPaper()).thenReturn(true);
        when(runtimeProfileService.isLiveExecutionEnabled()).thenReturn(false);
        when(marketHoursService.isMarketOpen()).thenReturn(true);
        when(gatewaySafetyService.validate(PaperExecutionMode.PAPER_RESEARCH))
                .thenReturn(new IbkrGatewaySafetyService.SafetyValidation(
                        true, null, com.tradingbot.paper.IbkrGatewayMode.PAPER));
        when(safetyService.checkAutoEntry())
                .thenReturn(new ExecutionSafetyService.SafetyCheckResult(true, null));
        when(dataIntegrityIntegrator.allowsExecution()).thenReturn(true);
        when(snapshotService.tier1FromCache()).thenReturn(emptyTier1());
        when(marketHeartbeatService.heartbeat()).thenReturn(null);
        when(portfolioOrchestrationService.refresh(any(), any()))
                .thenReturn(new LiveTraderDtos.PortfolioStateDto(
                        null, List.of(), List.of(), List.of(), List.of(), List.of(), List.of(),
                        1, 0, System.currentTimeMillis()));

        var snap = service.evaluate();

        assertFalse(snap.ready());
        assertTrue(snap.blockingReasons().contains(ExecutionBlockingReason.AUTO_EXECUTION_DISABLED.name()));
    }

    private static LiveTraderDtos.RuntimeControlsDto controls(boolean autoExec, boolean scanning) {
        return new LiveTraderDtos.RuntimeControlsDto(
                scanning,
                false,
                autoExec,
                PaperExecutionMode.PAPER_RESEARCH,
                BearishAssistMode.LONG_ONLY,
                false,
                0,
                false
        );
    }

    private static LiveTraderDtos.Tier1SnapshotDto emptyTier1() {
        return new LiveTraderDtos.Tier1SnapshotDto(null, List.of(), List.of(), 0, 0);
    }
}
