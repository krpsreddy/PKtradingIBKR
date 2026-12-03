package com.tradingbot.system.readiness;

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
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Phase 241 — single operational gate for autonomous paper trading. */
@Slf4j
@Service
@RequiredArgsConstructor
public class TradingReadinessService {

    private static final long SCANNER_STALE_MS = 30_000L;

    private final LiveTraderOperationalService operationalService;
    private final LiveTraderSnapshotService snapshotService;
    private final LiveTraderRuntimeState runtimeState;
    private final ExecutionSafetyIntegrator executionSafetyIntegrator;
    private final PaperExecutionPolicyService paperExecutionPolicy;
    private final PaperExecutionStateService paperExecutionState;
    private final PaperExecutionResearchService paperResearchService;
    private final PortfolioDecisionEngine portfolioDecisionEngine;
    private final RvolDataFailureGuard rvolDataFailureGuard;
    private final DynamicLiveStreamOrchestrator streamOrchestrator;
    private final MarketHoursService marketHoursService;
    private final RuntimeProfileService runtimeProfileService;

    @Value("${live-trader.safety.max-open-positions:3}")
    private int maxOpenPositions;

    public TradingReadinessDtos.TradingReadinessSnapshot evaluate() {
        LiveTraderDtos.OperationalMonitorDto ops = operationalService.monitorFromCache();
        DataIntegritySnapshot integrity = executionSafetyIntegrator.snapshot();
        LiveTraderDtos.StreamStateDto streams = streamOrchestrator.snapshot();
        boolean ibkrConnected = ops.ibkrConnected();
        boolean ibkrReady = ops.ibkrReady();
        int verified = ops.verifiedActiveStreams();
        int maxStreams = streams != null ? streams.realtimeMax() : 0;
        boolean ibkrStreaming = verified > 0 || ops.ibkrStreaming();

        boolean scanningEnabled = ops.scannerEnabled();
        long scannerAge = ops.scannerAgeMs();
        boolean scannerRunning = scanningEnabled
                && ops.scannerGeneration() > 0
                && scannerAge < SCANNER_STALE_MS;

        RuntimeIntegrityState integrityState = integrity.state();
        String integrityLabel = integrityState.name();
        boolean allowsExecution = executionSafetyIntegrator.allowsExecution()
                && integrityState.allowsExecution();

        RvolHealthState rvolState = rvolDataFailureGuard.getUniverseState();
        boolean rvolDataFailure = rvolDataFailureGuard.isFailsafeActive();

        boolean paperExecutionEnabled = paperExecutionState.isResearchInfrastructureEnabled()
                && paperExecutionPolicy.isIbkrPaperOnly();
        String executionMode = resolveExecutionModeLabel();

        int qualifiedCount = qualifiedOpportunityCount();
        int activePositions = safeActivePositionCount();

        Set<TradingBlockingReason> blockers = new LinkedHashSet<>();
        List<String> satisfied = new ArrayList<>();

        if (ibkrConnected) {
            satisfied.add("IBKR_CONNECTED");
        } else {
            blockers.add(TradingBlockingReason.IBKR_DISCONNECTED);
        }

        if (ibkrReady) {
            satisfied.add("IBKR_READY");
        } else if (ibkrConnected) {
            blockers.add(TradingBlockingReason.IBKR_NOT_READY);
        }

        if (ibkrStreaming) {
            satisfied.add("IBKR_STREAMING");
        } else if (ibkrConnected && ibkrReady) {
            blockers.add(TradingBlockingReason.NO_VERIFIED_STREAMS);
        }

        if (scanningEnabled) {
            satisfied.add("SCANNING_ENABLED");
        }

        if (scannerRunning) {
            satisfied.add("SCANNER_RUNNING");
        } else {
            blockers.add(TradingBlockingReason.SCANNER_OFF);
        }

        if (integrityState == RuntimeIntegrityState.STALE) {
            blockers.add(TradingBlockingReason.INTEGRITY_STALE);
        } else if (integrityState == RuntimeIntegrityState.LIVE || integrityState == RuntimeIntegrityState.DELAYED) {
            satisfied.add("INTEGRITY_" + integrityLabel);
        } else {
            blockers.add(TradingBlockingReason.INTEGRITY_DEGRADED);
        }

        if (allowsExecution) {
            satisfied.add("ALLOWS_EXECUTION");
        }

        if (rvolDataFailure) {
            if (runtimeProfileService.isDelayedDataTolerant()) {
                satisfied.add("RVOL_DELAYED_DATA_EXPECTED");
            } else {
                blockers.add(TradingBlockingReason.RVOL_DATA_FAILURE);
            }
        } else if (rvolState == RvolHealthState.HEALTHY) {
            satisfied.add("RVOL_HEALTHY");
        }

        if (!runtimeState.isAutoExecutionEnabled() || runtimeState.isKillSwitchActive()) {
            blockers.add(TradingBlockingReason.AUTO_EXECUTION_DISABLED);
        } else {
            satisfied.add("AUTO_EXECUTION_ON");
        }

        if (paperExecutionEnabled) {
            satisfied.add("PAPER_EXECUTION_ENABLED");
        } else {
            blockers.add(TradingBlockingReason.PAPER_EXECUTION_DISABLED);
        }

        if (qualifiedCount > 0) {
            satisfied.add("QUALIFIED_OPPORTUNITIES");
        } else {
            blockers.add(TradingBlockingReason.NO_QUALIFIED_OPPORTUNITIES);
        }

        if (activePositions >= maxOpenPositions) {
            blockers.add(TradingBlockingReason.POSITION_LIMIT_REACHED);
        }

        if (!marketHoursService.isMarketOpen()) {
            blockers.add(TradingBlockingReason.MARKET_CLOSED);
        } else {
            satisfied.add("MARKET_OPEN");
        }

        boolean tradingReady = ibkrConnected
                && ibkrReady
                && ibkrStreaming
                && scannerRunning
                && integrityState == RuntimeIntegrityState.LIVE
                && allowsExecution
                && paperExecutionEnabled
                && qualifiedCount > 0;

        List<String> blockerNames = blockers.stream().map(Enum::name).toList();

        return new TradingReadinessDtos.TradingReadinessSnapshot(
                tradingReady,
                ibkrConnected,
                ibkrReady,
                ibkrStreaming,
                scannerRunning,
                scanningEnabled,
                integrityLabel,
                allowsExecution,
                rvolState.name(),
                rvolDataFailure,
                paperExecutionEnabled,
                executionMode,
                qualifiedCount,
                activePositions,
                maxOpenPositions,
                verified,
                maxStreams,
                blockerNames,
                List.copyOf(satisfied),
                Instant.now().toString()
        );
    }

    private int qualifiedOpportunityCount() {
        LiveTraderDtos.Tier1SnapshotDto tier1 = snapshotService.tier1FromCache();
        List<LiveTraderDtos.RankedOpportunityDto> ranked = tier1.topRanked() != null
                ? tier1.topRanked() : List.of();
        return (int) ranked.stream().filter(portfolioDecisionEngine::passesAutoGates).count();
    }

    private String resolveExecutionModeLabel() {
        if (paperExecutionPolicy.isIbkrPaperOnly()) {
            return "IBKR_PAPER";
        }
        if (paperExecutionPolicy.isSimulatedModeActive()) {
            return "SIMULATION";
        }
        return "OFF";
    }

    private int safeActivePositionCount() {
        try {
            return paperResearchService.activeRecords().size();
        } catch (Exception ex) {
            log.warn("Active position count unavailable: {}", ex.getMessage());
            return 0;
        }
    }
}
