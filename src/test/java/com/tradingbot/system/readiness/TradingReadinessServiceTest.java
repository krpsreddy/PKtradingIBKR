package com.tradingbot.system.readiness;

import com.tradingbot.dataintegrity.DataIntegrityEngine;
import com.tradingbot.dataintegrity.DataIntegritySnapshot;
import com.tradingbot.dataintegrity.ExecutionSafetyIntegrator;
import com.tradingbot.dataintegrity.integrity.RuntimeIntegrityState;
import com.tradingbot.ibkr.stream.DynamicLiveStreamOrchestrator;
import com.tradingbot.livetrader.LiveTraderDtos;
import com.tradingbot.livetrader.LiveTraderOperationalService;
import com.tradingbot.livetrader.LiveTraderRuntimeState;
import com.tradingbot.livetrader.LiveTraderSnapshotService;
import com.tradingbot.livetrader.portfolio.PortfolioDecisionEngine;
import com.tradingbot.paper.PaperExecutionPolicyService;
import com.tradingbot.paper.PaperExecutionResearchService;
import com.tradingbot.paper.PaperExecutionStateService;
import com.tradingbot.runtime.RuntimeProfileService;
import com.tradingbot.scanner.rvol.RvolDataFailureGuard;
import com.tradingbot.scanner.rvol.RvolHealthState;
import com.tradingbot.services.MarketHoursService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TradingReadinessServiceTest {

    @Mock
    private LiveTraderOperationalService operationalService;
    @Mock
    private LiveTraderSnapshotService snapshotService;
    @Mock
    private LiveTraderRuntimeState runtimeState;
    @Mock
    private ExecutionSafetyIntegrator executionSafetyIntegrator;
    @Mock
    private PaperExecutionPolicyService paperExecutionPolicy;
    @Mock
    private PaperExecutionStateService paperExecutionState;
    @Mock
    private PaperExecutionResearchService paperResearchService;
    @Mock
    private PortfolioDecisionEngine portfolioDecisionEngine;
    @Mock
    private RvolDataFailureGuard rvolDataFailureGuard;
    @Mock
    private DynamicLiveStreamOrchestrator streamOrchestrator;
    @Mock
    private MarketHoursService marketHoursService;
    @Mock
    private RuntimeProfileService runtimeProfileService;

    private TradingReadinessService service;

    @BeforeEach
    void setUp() {
        service = new TradingReadinessService(
                operationalService,
                snapshotService,
                runtimeState,
                executionSafetyIntegrator,
                paperExecutionPolicy,
                paperExecutionState,
                paperResearchService,
                portfolioDecisionEngine,
                rvolDataFailureGuard,
                streamOrchestrator,
                marketHoursService,
                runtimeProfileService
        );
        ReflectionTestUtils.setField(service, "maxOpenPositions", 5);
    }

    @Test
    void tradingReady_whenAllGatesPass() {
        stubOps(true, true, 3, true, 1, 5_000L);
        when(executionSafetyIntegrator.snapshot()).thenReturn(
                new DataIntegritySnapshot(
                        RuntimeIntegrityState.LIVE, 100, true, false,
                        1.0, 1.0, 1.0, 0, List.of(), System.currentTimeMillis()));
        when(executionSafetyIntegrator.allowsExecution()).thenReturn(true);
        when(streamOrchestrator.snapshot()).thenReturn(streamState(8, 3));
        when(paperExecutionState.isResearchInfrastructureEnabled()).thenReturn(true);
        when(paperExecutionPolicy.isIbkrPaperOnly()).thenReturn(true);
        when(runtimeState.isAutoExecutionEnabled()).thenReturn(true);
        when(runtimeState.isKillSwitchActive()).thenReturn(false);
        when(rvolDataFailureGuard.getUniverseState()).thenReturn(RvolHealthState.HEALTHY);
        when(rvolDataFailureGuard.isFailsafeActive()).thenReturn(false);
        when(marketHoursService.isMarketOpen()).thenReturn(true);
        when(paperResearchService.activeRecords()).thenReturn(List.of());
        when(snapshotService.tier1FromCache()).thenReturn(
                new LiveTraderDtos.Tier1SnapshotDto(null, List.of(sampleOpp()), List.of(), 0, 0));
        when(portfolioDecisionEngine.passesAutoGates(any())).thenReturn(true);

        var snap = service.evaluate();

        assertThat(snap.tradingReady()).isTrue();
        assertThat(snap.qualifiedOpportunityCount()).isGreaterThan(0);
        assertThat(snap.blockingReasons()).isEmpty();
        assertThat(snap.executionMode()).isEqualTo("IBKR_PAPER");
        assertThat(snap.verifiedStreams()).isEqualTo(3);
        assertThat(snap.maxStreams()).isEqualTo(8);
    }

    @Test
    void blocksOnIntegrityDegraded() {
        stubOps(true, true, 2, true, 2, 2_000L);
        when(executionSafetyIntegrator.snapshot()).thenReturn(
                new DataIntegritySnapshot(
                        RuntimeIntegrityState.DEGRADED, 40, false, true,
                        0.5, 0.5, 0.5, 0, List.of("stale"), System.currentTimeMillis()));
        when(executionSafetyIntegrator.allowsExecution()).thenReturn(false);
        when(streamOrchestrator.snapshot()).thenReturn(streamState(8, 2));
        when(paperExecutionState.isResearchInfrastructureEnabled()).thenReturn(true);
        when(paperExecutionPolicy.isIbkrPaperOnly()).thenReturn(true);
        when(runtimeState.isAutoExecutionEnabled()).thenReturn(true);
        when(runtimeState.isKillSwitchActive()).thenReturn(false);
        when(rvolDataFailureGuard.getUniverseState()).thenReturn(RvolHealthState.HEALTHY);
        when(rvolDataFailureGuard.isFailsafeActive()).thenReturn(false);
        when(marketHoursService.isMarketOpen()).thenReturn(true);
        when(paperResearchService.activeRecords()).thenReturn(List.of());
        when(snapshotService.tier1FromCache()).thenReturn(
                new LiveTraderDtos.Tier1SnapshotDto(null, List.of(sampleOpp()), List.of(), 0, 0));

        var snap = service.evaluate();

        assertThat(snap.tradingReady()).isFalse();
        assertThat(snap.blockingReasons()).contains("INTEGRITY_DEGRADED");
    }

    private static LiveTraderDtos.RankedOpportunityDto sampleOpp() {
        return new LiveTraderDtos.RankedOpportunityDto(
                "AAPL", "MOMENTUM", "BUY", "BULLISH", "HOT", "MATURE",
                80, 5, 120, 70, 60, 75,
                List.of(), "ZONE", "LOW", false, false,
                System.currentTimeMillis(), "HIGH", "ACTIVE", "RISING",
                2.5, "STOP", "TARGET", "2R", "LIVE", 0, true, 0, null, null,
                null, null, null, null,
                com.tradingbot.scanner.contract.ScannerVersions.RANKING_ALGORITHM,
                com.tradingbot.scanner.contract.ScannerVersions.RANKED_CONTRACT);
    }

    private void stubOps(
            boolean connected,
            boolean ready,
            int verified,
            boolean scanningEnabled,
            int generation,
            long scannerAgeMs
    ) {
        when(operationalService.monitorFromCache()).thenReturn(new LiveTraderDtos.OperationalMonitorDto(
                connected,
                ready,
                verified > 0,
                "LIVE",
                scanningEnabled,
                true,
                false,
                generation,
                scannerAgeMs,
                0,
                0,
                "PAPER_RESEARCH",
                10L,
                "LIVE",
                100,
                false,
                List.of(),
                List.of(),
                verified,
                verified,
                0,
                0,
                0,
                100,
                System.currentTimeMillis(),
                90,
                "STREAMING"
        ));
    }

    private static LiveTraderDtos.StreamStateDto streamState(int max, int used) {
        return new LiveTraderDtos.StreamStateDto(
                true,
                used,
                max,
                used,
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                0,
                0,
                List.of(),
                List.of(),
                0,
                0,
                0,
                90,
                "STREAMING"
        );
    }
}
