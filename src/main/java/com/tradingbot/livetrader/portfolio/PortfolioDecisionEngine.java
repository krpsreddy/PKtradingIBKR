package com.tradingbot.livetrader.portfolio;

import com.tradingbot.api.dto.probabilistic.ProbabilisticExecutionDtos.MarketHeartbeatDto;
import com.tradingbot.config.PaperExecutionProperties;
import com.tradingbot.ibkr.IBKRClientService;
import com.tradingbot.livetrader.LiveTraderDtos;
import com.tradingbot.bearish.BearishOperationalService;
import com.tradingbot.executionintelligence.ExecutionIntelligenceCoordinator;
import com.tradingbot.livetrader.execution.ExecutionQuality;
import com.tradingbot.livetrader.execution.TradeLifecyclePhase;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Locale;

/**
 * Phase 189 — deterministic orchestration rules (advisory + execution gate).
 */
@Component
public class PortfolioDecisionEngine {

    private static final int MIN_CONVICTION = 75;
    private static final int MIN_DOMINANCE = 120;
    private static final int MIN_PERSISTENCE = 60;
    private static final double MIN_RVOL = 1.5;

    private final CorrelationSuppressionEngine correlationEngine;
    private final IBKRClientService ibkrClientService;
    private final ExecutionIntelligenceCoordinator executionIntelligence;
    private final BearishOperationalService bearishOperationalService;
    private final PaperExecutionProperties paperExecutionProperties;

    @Value("${live-trader.portfolio.queue-min-dominance:100}")
    private int queueMinDominance;

    @Value("${live-trader.portfolio.offline-research-min-dominance:100}")
    private int offlineMinDominance;

    @Value("${live-trader.portfolio.offline-research-min-conviction:35}")
    private int offlineMinConviction;

    public PortfolioDecisionEngine(
            CorrelationSuppressionEngine correlationEngine,
            IBKRClientService ibkrClientService,
            ExecutionIntelligenceCoordinator executionIntelligence,
            BearishOperationalService bearishOperationalService,
            PaperExecutionProperties paperExecutionProperties
    ) {
        this.correlationEngine = correlationEngine;
        this.ibkrClientService = ibkrClientService;
        this.executionIntelligence = executionIntelligence;
        this.bearishOperationalService = bearishOperationalService;
        this.paperExecutionProperties = paperExecutionProperties;
    }

    public PortfolioDecision evaluate(
            LiveTraderDtos.RankedOpportunityDto opp,
            PortfolioExposureModel exposure,
            MarketHeartbeatDto market,
            boolean slotAvailable
    ) {
        if (bearishOperationalService.blocksAutoExecution(opp)) {
            var ops = opp.bearishOps();
            String reason = ops != null && ops.longSuppression() != null
                    ? "Bearish suppression " + ops.longSuppression()
                    : "Bearish structural conflict blocks long execution";
            return PortfolioDecision.suppress(OrchestrationState.SUPPRESSED, reason);
        }
        String marketReject = marketRejectReason(opp, market);
        if (marketReject != null) {
            return PortfolioDecision.suppress(OrchestrationState.REJECTED_MARKET, marketReject);
        }

        String qualityReject = qualityRejectReason(opp);
        if (qualityReject != null) {
            return PortfolioDecision.suppress(OrchestrationState.REJECTED_QUALITY, qualityReject);
        }

        if (exposure.hasActive()) {
            if (opp.symbol().equalsIgnoreCase(exposure.symbol())) {
                return PortfolioDecision.execute("Active position");
            }

            var corr = correlationEngine.suppressionReason(exposure.symbol(), opp.symbol());
            if (corr.isPresent()) {
                return PortfolioDecision.suppress(OrchestrationState.REJECTED_CORRELATION, corr.get());
            }

            if (replacementAdvisory(exposure, opp)) {
                return PortfolioDecision.replacement(
                        "Higher quality continuation detected vs " + exposure.symbol());
            }

            if (opp.dominanceScore() >= queueMinDominance) {
                return PortfolioDecision.queue("Active slot occupied — ranked for next entry");
            }
            return PortfolioDecision.suppress(OrchestrationState.SUPPRESSED, "Below queue threshold");
        }

        if (slotAvailable && passesAutoGates(opp)) {
            return PortfolioDecision.execute("No active position — passes execution gates");
        }

        if (opp.dominanceScore() >= queueMinDominance && passesAutoGates(opp)) {
            return PortfolioDecision.queue("Awaiting slot");
        }

        return PortfolioDecision.suppress(OrchestrationState.SUPPRESSED, "Not eligible for slot");
    }

    public boolean passesOfflineResearchGates(LiveTraderDtos.RankedOpportunityDto opp) {
        if (!offlineResearchMode()) return false;
        if (opp.degrading()) return false;
        if (opp.dominanceScore() < offlineMinDominance) return false;
        if (opp.conviction() < offlineMinConviction) return false;
        String regime = opp.regime() != null ? opp.regime().toUpperCase(Locale.US) : "";
        return !regime.contains("EXHAUSTION") && !regime.contains("FAILED") && !regime.contains("CHOP");
    }

    /** Phase 232 — first failing auto-gate label for diagnostics (null if passes). */
    public String autoGateBlockReason(LiveTraderDtos.RankedOpportunityDto opp) {
        if (passesAutoGates(opp)) {
            return null;
        }
        if (passesOfflineResearchGates(opp)) {
            return null;
        }
        var intel = executionIntelligence.assess(opp);
        if (!intel.autoEntryAllowed()) {
            return intel.blockReason() != null ? intel.blockReason() : "Intelligence gate";
        }
        if (intel.adjustedDominance() < MIN_DOMINANCE) {
            return "Dominance " + intel.adjustedDominance() + " < " + MIN_DOMINANCE;
        }
        if (intel.adjustedConviction() < MIN_CONVICTION) {
            return "Conviction " + intel.adjustedConviction() + " < " + MIN_CONVICTION;
        }
        if (opp.degrading()) return "Setup degrading";
        if (opp.conviction() < MIN_CONVICTION) {
            return "Conviction " + opp.conviction() + " < " + MIN_CONVICTION;
        }
        if (opp.dominanceScore() < MIN_DOMINANCE) {
            return "Dominance " + opp.dominanceScore() + " < " + MIN_DOMINANCE;
        }
        if (opp.persistenceSeconds() < MIN_PERSISTENCE) {
            return "Persistence " + opp.persistenceSeconds() + "s < " + MIN_PERSISTENCE + "s";
        }
        if (opp.rvol() == null || opp.rvol() < MIN_RVOL) {
            return "RVOL " + opp.rvol() + " < " + MIN_RVOL;
        }
        if (!opp.marketAligned()) return "Weak market alignment";
        if (Boolean.TRUE.equals(opp.marketClosed())) {
            return "Market closed";
        }
        if ("STALE".equals(opp.dataFreshness()) || "DELAYED".equals(opp.dataFreshness())) {
            return "Data freshness " + opp.dataFreshness();
        }
        String lifecycle = opp.tradeLifecycle() != null ? opp.tradeLifecycle().toUpperCase(Locale.US) : "";
        if (!lifecycle.equals(TradeLifecyclePhase.CONFIRMED.name())
                && !lifecycle.equals(TradeLifecyclePhase.PERSISTING.name())) {
            return "Lifecycle " + (opp.tradeLifecycle() != null ? opp.tradeLifecycle() : "unknown");
        }
        if (ExecutionQuality.LOW.name().equals(opp.executionQuality())) {
            return "Execution quality LOW";
        }
        String regime = opp.regime() != null ? opp.regime().toUpperCase(Locale.US) : "";
        if (regime.contains("EXHAUSTION") || regime.contains("FAILED") || regime.contains("CHOP")) {
            return "Regime blocked: " + opp.regime();
        }
        return "Auto gates not met";
    }

    public boolean passesAutoGates(LiveTraderDtos.RankedOpportunityDto opp) {
        if (passesOfflineResearchGates(opp)) return true;
        var intel = executionIntelligence.assess(opp);
        if (!intel.autoEntryAllowed()) return false;
        if (intel.adjustedDominance() < MIN_DOMINANCE) return false;
        if (intel.adjustedConviction() < MIN_CONVICTION) return false;
        if (opp.degrading()) return false;
        if (opp.conviction() < MIN_CONVICTION) return false;
        if (opp.dominanceScore() < MIN_DOMINANCE) return false;
        if (opp.persistenceSeconds() < MIN_PERSISTENCE) return false;
        if (opp.rvol() == null || opp.rvol() < MIN_RVOL) return false;
        if (!opp.marketAligned()) return false;
        if (Boolean.TRUE.equals(opp.marketClosed())) return false;
        if ("STALE".equals(opp.dataFreshness()) || "DELAYED".equals(opp.dataFreshness())) return false;

        String lifecycle = opp.tradeLifecycle() != null ? opp.tradeLifecycle().toUpperCase(Locale.US) : "";
        if (!lifecycle.equals(TradeLifecyclePhase.CONFIRMED.name())
                && !lifecycle.equals(TradeLifecyclePhase.PERSISTING.name())) {
            return false;
        }

        if (ExecutionQuality.LOW.name().equals(opp.executionQuality())) return false;

        String regime = opp.regime() != null ? opp.regime().toUpperCase(Locale.US) : "";
        return !regime.contains("EXHAUSTION") && !regime.contains("FAILED") && !regime.contains("CHOP");
    }

    private String marketRejectReason(LiveTraderDtos.RankedOpportunityDto opp, MarketHeartbeatDto market) {
        if (!executionIntelligence.macroAllowsRegime(opp.regime())) {
            return "Macro structure blocks " + opp.regime();
        }
        if (offlineResearchMode()) {
            return null;
        }
        String intelBlock = executionIntelligence.autoEntryBlockReason(opp);
        if (intelBlock != null) return intelBlock;
        if (!ibkrClientService.isConnected()) return "IBKR disconnected";
        if (!ibkrClientService.isReadyForOrders()) return "IBKR not ready";
        if (Boolean.TRUE.equals(opp.marketClosed())) return "Market closed";
        if ("STALE".equals(opp.dataFreshness())) return "Stale quote";
        if ("DELAYED".equals(opp.dataFreshness())) return "Delayed data";
        if (opp.rvol() == null || opp.rvol() < MIN_RVOL) return "RVOL too low";
        if (!opp.marketAligned()) return "Weak market alignment";
        if (market != null && market.getMarketEmotion() != null) {
            String label = market.getMarketEmotion().getLabel();
            if (label != null && (label.toUpperCase(Locale.US).contains("CHOP")
                    || label.toUpperCase(Locale.US).contains("DEFENSIVE"))) {
                return "Market regime choppy";
            }
        }
        String regime = opp.regime() != null ? opp.regime().toUpperCase(Locale.US) : "";
        if (regime.contains("CHOP")) return "Opportunity regime choppy";
        return null;
    }

    private String qualityRejectReason(LiveTraderDtos.RankedOpportunityDto opp) {
        if (offlineResearchMode()) return null;
        if (ExecutionQuality.LOW.name().equals(opp.executionQuality())) return "Execution quality LOW";
        if (opp.degrading()) return "Setup degrading";
        String lifecycle = opp.tradeLifecycle() != null ? opp.tradeLifecycle() : "";
        if (lifecycle.equals(TradeLifecyclePhase.FAILED.name())) return "Lifecycle FAILED";
        if (lifecycle.equals(TradeLifecyclePhase.EXHAUSTING.name())) return "Lifecycle exhausting";
        return null;
    }

    private boolean replacementAdvisory(PortfolioExposureModel active, LiveTraderDtos.RankedOpportunityDto incoming) {
        boolean dominanceDelta = incoming.dominanceScore() >= active.dominance() + 30;
        boolean convictionDelta = incoming.conviction() >= active.conviction() + 15;
        boolean incomingStrong = passesLifecycle(incoming.tradeLifecycle(), TradeLifecyclePhase.CONFIRMED, TradeLifecyclePhase.PERSISTING)
                && "ACCELERATING".equalsIgnoreCase(incoming.velocityTrend());
        boolean activeWeak = activeWeakLifecycle(active.lifecycle());
        return dominanceDelta && convictionDelta && incomingStrong && activeWeak;
    }

    private static boolean activeWeakLifecycle(String lifecycle) {
        if (lifecycle == null) return false;
        String l = lifecycle.toUpperCase(Locale.US);
        return l.contains("EXHAUST") || l.contains("FAILED") || l.contains("WEAK")
                || l.contains("REDUCE") || l.contains("DEVELOPING");
    }

    private boolean offlineResearchMode() {
        return paperExecutionProperties.isSimulatedFillsOnly()
                && paperExecutionProperties.isResearchEnabled();
    }

    private static boolean passesLifecycle(String lifecycle, TradeLifecyclePhase... allowed) {
        if (lifecycle == null) return false;
        for (TradeLifecyclePhase p : allowed) {
            if (p.name().equalsIgnoreCase(lifecycle)) return true;
        }
        return false;
    }
}
