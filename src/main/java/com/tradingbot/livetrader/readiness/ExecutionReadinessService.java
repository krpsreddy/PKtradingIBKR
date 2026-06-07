package com.tradingbot.livetrader.readiness;

import com.tradingbot.config.PaperExecutionProperties;
import com.tradingbot.dataintegrity.ExecutionSafetyIntegrator;
import com.tradingbot.ibkr.IBKRClientService;
import com.tradingbot.intelligence.situational.MarketHeartbeatService;
import com.tradingbot.livetrader.LiveTraderDtos;
import com.tradingbot.livetrader.LiveTraderRuntimeState;
import com.tradingbot.livetrader.LiveTraderSnapshotService;
import com.tradingbot.livetrader.execution.ExecutionSafetyService;
import com.tradingbot.livetrader.portfolio.PortfolioDecision;
import com.tradingbot.livetrader.portfolio.PortfolioDecisionEngine;
import com.tradingbot.livetrader.portfolio.PortfolioExposureModel;
import com.tradingbot.livetrader.portfolio.PortfolioOrchestrationService;
import com.tradingbot.bearish.BearishOperationalService;
import com.tradingbot.executionintelligence.ExecutionIntelligenceCoordinator;
import com.tradingbot.paper.IbkrGatewaySafetyService;
import com.tradingbot.paper.PaperExecutionMode;
import com.tradingbot.paper.PaperExecutionStateService;
import com.tradingbot.runtime.RuntimeProfileService;
import com.tradingbot.services.MarketHoursService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/** Phase 232 — explains why auto paper did or did not execute. */
@Service
@RequiredArgsConstructor
public class ExecutionReadinessService {

    private static final long EVAL_INTERVAL_MS = 5_000L;

    private final LiveTraderSnapshotService snapshotService;
    private final LiveTraderRuntimeState runtimeState;
    private final PaperExecutionStateService paperExecutionState;
    private final PaperExecutionProperties paperExecutionProperties;
    private final RuntimeProfileService runtimeProfileService;
    private final ExecutionSafetyService safetyService;
    private final ExecutionSafetyIntegrator dataIntegrityIntegrator;
    private final IbkrGatewaySafetyService gatewaySafetyService;
    private final IBKRClientService ibkrClientService;
    private final MarketHoursService marketHoursService;
    private final MarketHeartbeatService marketHeartbeatService;
    private final PortfolioOrchestrationService portfolioOrchestrationService;
    private final PortfolioDecisionEngine portfolioDecisionEngine;
    private final BearishOperationalService bearishOperationalService;
    private final ExecutionIntelligenceCoordinator executionIntelligence;

    public LiveTraderDtos.ExecutionReadinessSnapshot evaluate() {
        long now = System.currentTimeMillis();
        Set<ExecutionBlockingReason> blockers = new LinkedHashSet<>();
        List<String> passed = new ArrayList<>();

        LiveTraderDtos.RuntimeControlsDto controls = runtimeState.snapshot();
        PaperExecutionMode mode = controls.executionMode();
        boolean researchOn = paperExecutionState.isResearchInfrastructureEnabled();
        boolean allowsAutoPaper = runtimeProfileService.allowsAutoPaper();
        boolean paperEnabled = researchOn
                && allowsAutoPaper
                && mode == PaperExecutionMode.PAPER_RESEARCH;
        boolean liveEnabled = runtimeProfileService.isLiveExecutionEnabled()
                && mode != null
                && mode.isLiveFamily();

        if (researchOn) passed.add("RESEARCH_INFRASTRUCTURE");
        if (allowsAutoPaper) passed.add("AUTO_PAPER_PROFILE");
        if (mode == PaperExecutionMode.PAPER_RESEARCH) passed.add("RUNTIME_PAPER_RESEARCH");

        if (!paperEnabled) {
            blockers.add(ExecutionBlockingReason.PAPER_MODE_DISABLED);
        }

        if (controls.killSwitchActive() || !controls.autoExecutionEnabled()) {
            blockers.add(ExecutionBlockingReason.AUTO_EXECUTION_DISABLED);
        } else {
            passed.add("AUTO_EXECUTION_ON");
        }

        if (!controls.scanningEnabled()) {
            blockers.add(ExecutionBlockingReason.SCANNER_OFF);
        } else {
            passed.add("SCANNER_ENABLED");
        }

        if (!marketHoursService.isMarketOpen()) {
            blockers.add(ExecutionBlockingReason.MARKET_CLOSED);
        } else {
            passed.add("MARKET_OPEN");
        }

        boolean simulatedOnly = paperExecutionProperties.isSimulatedFillsOnly()
                && paperExecutionProperties.isResearchEnabled();

        if (!simulatedOnly) {
            if (!ibkrClientService.isConnected()) {
                blockers.add(ExecutionBlockingReason.IBKR_DISCONNECTED);
            } else {
                passed.add("IBKR_CONNECTED");
            }
        } else {
            passed.add("SIMULATED_FILLS_MODE");
        }

        if (!dataIntegrityIntegrator.allowsExecution() && !simulatedOnly) {
            blockers.add(ExecutionBlockingReason.DATA_INTEGRITY_DEGRADED);
        } else if (dataIntegrityIntegrator.allowsExecution() || simulatedOnly) {
            passed.add("DATA_INTEGRITY_OK");
        }

        var gateway = gatewaySafetyService.validate(mode);
        if (!gateway.allowed()) {
            blockers.add(ExecutionBlockingReason.EXECUTION_GUARD_BLOCKED);
        } else {
            passed.add("GATEWAY_SAFETY_OK");
        }

        ExecutionSafetyService.SafetyCheckResult safety = safetyService.checkAutoEntry();
        if (!safety.allowed()) {
            mapSafetyBlock(safety.reason(), blockers);
        } else {
            passed.add("SAFETY_GATES_OK");
        }

        LiveTraderDtos.Tier1SnapshotDto tier1 = snapshotService.tier1FromCache();
        var market = marketHeartbeatService.heartbeat();
        var portfolioState = portfolioOrchestrationService.refresh(tier1, market);
        PortfolioExposureModel exposure = exposureFrom(portfolioState);

        List<LiveTraderDtos.QualifiedOpportunityReadinessDto> qualifiedRows = new ArrayList<>();
        List<LiveTraderDtos.RankedOpportunityDto> ranked = tier1.topRanked() != null
                ? tier1.topRanked() : List.of();

        if (ranked.isEmpty() && blockers.isEmpty()) {
            blockers.add(ExecutionBlockingReason.NO_QUALIFIED_OPPORTUNITY);
        }

        int rank = 0;
        for (LiveTraderDtos.RankedOpportunityDto opp : ranked) {
            rank++;
            if (!portfolioDecisionEngine.passesAutoGates(opp)) {
                continue;
            }
            String executionState = resolveExecutionState(
                    opp, tier1, market, exposure, blockers, simulatedOnly, rank == 1);
            qualifiedRows.add(new LiveTraderDtos.QualifiedOpportunityReadinessDto(
                    opp.symbol(),
                    rank,
                    opp.conviction(),
                    opp.persistenceSeconds(),
                    opp.action() != null ? opp.action() : "—",
                    executionState
            ));
            if (qualifiedRows.size() >= 8) {
                break;
            }
        }

        int qualifiedCount = (int) ranked.stream()
                .filter(portfolioDecisionEngine::passesAutoGates)
                .count();

        if (qualifiedCount == 0 && blockers.stream().noneMatch(b ->
                b == ExecutionBlockingReason.PAPER_MODE_DISABLED
                        || b == ExecutionBlockingReason.AUTO_EXECUTION_DISABLED
                        || b == ExecutionBlockingReason.SCANNER_OFF
                        || b == ExecutionBlockingReason.MARKET_CLOSED)) {
            blockers.add(ExecutionBlockingReason.NO_QUALIFIED_OPPORTUNITY);
        }

        if (blockers.isEmpty()) {
            var selected = portfolioOrchestrationService.selectForExecution(tier1, market);
            if (selected.isEmpty()) {
                blockers.add(ExecutionBlockingReason.EXECUTION_GUARD_BLOCKED);
                if (!ranked.isEmpty()) {
                    LiveTraderDtos.RankedOpportunityDto top = ranked.get(0);
                    String detail = orchestrationBlockDetail(top, market, exposure, simulatedOnly);
                    if (detail != null) {
                        qualifiedRows.add(0, new LiveTraderDtos.QualifiedOpportunityReadinessDto(
                                top.symbol(),
                                1,
                                top.conviction(),
                                top.persistenceSeconds(),
                                top.action() != null ? top.action() : "—",
                                detail
                        ));
                    }
                }
            }
        }

        boolean ready = blockers.isEmpty()
                && qualifiedCount > 0
                && qualifiedRows.stream().anyMatch(q ->
                "READY_TO_EXECUTE".equals(q.executionState()));

        List<String> blockerNames = blockers.stream().map(Enum::name).toList();

        return new LiveTraderDtos.ExecutionReadinessSnapshot(
                ready,
                paperEnabled,
                liveEnabled,
                qualifiedCount,
                blockerNames,
                List.copyOf(passed),
                List.copyOf(qualifiedRows),
                now,
                now + EVAL_INTERVAL_MS,
                paperExecutionProperties.isSimulatedFillsOnly()
        );
    }

    private String resolveExecutionState(
            LiveTraderDtos.RankedOpportunityDto opp,
            LiveTraderDtos.Tier1SnapshotDto tier1,
            com.tradingbot.api.dto.probabilistic.ProbabilisticExecutionDtos.MarketHeartbeatDto market,
            PortfolioExposureModel exposure,
            Set<ExecutionBlockingReason> blockers,
            boolean simulatedOnly,
            boolean isTopRank
    ) {
        if (!blockers.isEmpty()) {
            return "BLOCKED_SYSTEM";
        }
        if (bearishOperationalService.blocksAutoExecution(opp)) {
            return "BLOCKED_BEARISH";
        }
        if (!simulatedOnly && !executionIntelligence.allowsAutoEntry(opp)) {
            String r = executionIntelligence.autoEntryBlockReason(opp);
            return r != null ? "BLOCKED: " + r : "BLOCKED_INTELLIGENCE";
        }
        PortfolioDecision decision = portfolioDecisionEngine.evaluate(opp, exposure, market, !exposure.hasActive());
        if (decision.eligibleForExecution()) {
            var selected = portfolioOrchestrationService.selectForExecution(tier1, market);
            if (selected.isPresent() && selected.get().symbol().equalsIgnoreCase(opp.symbol())) {
                return "READY_TO_EXECUTE";
            }
            return isTopRank ? "ELIGIBLE_AWAITING_SLOT" : "ELIGIBLE";
        }
        return "ORCHESTRATION_" + decision.state().name() + ": " + decision.reason();
    }

    private String orchestrationBlockDetail(
            LiveTraderDtos.RankedOpportunityDto top,
            com.tradingbot.api.dto.probabilistic.ProbabilisticExecutionDtos.MarketHeartbeatDto market,
            PortfolioExposureModel exposure,
            boolean simulatedOnly
    ) {
        if (bearishOperationalService.blocksAutoExecution(top)) {
            return "BLOCKED_BEARISH";
        }
        if (!portfolioDecisionEngine.passesAutoGates(top)) {
            String gate = portfolioDecisionEngine.autoGateBlockReason(top);
            return gate != null ? "GATE: " + gate : "GATES_NOT_MET";
        }
        if (!simulatedOnly && !executionIntelligence.allowsAutoEntry(top)) {
            String r = executionIntelligence.autoEntryBlockReason(top);
            return r != null ? "BLOCKED: " + r : "BLOCKED_INTELLIGENCE";
        }
        PortfolioDecision d = portfolioDecisionEngine.evaluate(top, exposure, market, !exposure.hasActive());
        return "ORCHESTRATION_" + d.state().name();
    }

    private static PortfolioExposureModel exposureFrom(LiveTraderDtos.PortfolioStateDto state) {
        if (state.activePosition() == null) {
            return PortfolioExposureModel.empty();
        }
        var a = state.activePosition();
        return new PortfolioExposureModel(
                true,
                a.symbol(),
                a.regime(),
                a.sectorCluster(),
                a.dominance(),
                a.conviction(),
                a.lifecycle(),
                a.velocityTrend(),
                a.unrealizedR(),
                a.mfeR(),
                a.maeR(),
                a.holdDurationSec(),
                null,
                null
        );
    }

    private static void mapSafetyBlock(String reason, Set<ExecutionBlockingReason> blockers) {
        if (reason == null) {
            blockers.add(ExecutionBlockingReason.EXECUTION_GUARD_BLOCKED);
            return;
        }
        String r = reason.toLowerCase();
        if (r.contains("kill switch") || r.contains("auto execution")) {
            blockers.add(ExecutionBlockingReason.AUTO_EXECUTION_DISABLED);
        } else if (r.contains("ibkr")) {
            blockers.add(ExecutionBlockingReason.IBKR_DISCONNECTED);
        } else if (r.contains("position")) {
            blockers.add(ExecutionBlockingReason.POSITION_LIMIT_REACHED);
        } else if (r.contains("loss") || r.contains("consecutive") || r.contains("probe rate")) {
            blockers.add(ExecutionBlockingReason.RISK_LIMIT_REACHED);
        } else if (r.contains("integrity") || r.contains("recovery")) {
            blockers.add(ExecutionBlockingReason.DATA_INTEGRITY_DEGRADED);
        } else {
            blockers.add(ExecutionBlockingReason.EXECUTION_GUARD_BLOCKED);
        }
    }
}
