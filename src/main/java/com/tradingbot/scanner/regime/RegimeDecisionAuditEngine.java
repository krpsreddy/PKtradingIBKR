package com.tradingbot.scanner.regime;

import com.tradingbot.bearishassist.BearishBiasState;
import com.tradingbot.bearishassist.BearishLifecycleEngine;
import com.tradingbot.intelligence.execution.realtime.NanoAnomalyDetector;
import com.tradingbot.intelligence.execution.realtime.SymbolTickState;
import com.tradingbot.intelligence.live.RealtimeRegimeEngine;
import com.tradingbot.intelligence.snapshot.IntelligenceScoringEngine;
import com.tradingbot.intelligence.snapshot.IntelligenceSignalContext;
import com.tradingbot.intelligence.snapshot.dto.IntelligenceSnapshotDtos.ScannerOpportunityDto;
import com.tradingbot.intelligence.live.LiveSymbolScanState;
import com.tradingbot.sessionintelligence.PremarketIntelligenceService;
import com.tradingbot.sessionintelligence.premarket.PremarketSnapshotDto;
import com.tradingbot.sessionintelligence.premarket.PremarketTrendState;
import com.tradingbot.scanner.rvol.RvolDataFailureGuard;
import com.tradingbot.scanner.rvol.RvolHealthService;
import com.tradingbot.scanner.rvol.RvolHealthState;
import com.tradingbot.scanner.rvol.RvolResolutionService;
import com.tradingbot.symbol.SymbolContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/** Phase 237 — scores bullish vs bearish regime candidates per scan tick. */
@Component
@RequiredArgsConstructor
public class RegimeDecisionAuditEngine {

    private static final ZoneId ET = ZoneId.of("America/New_York");
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final IntelligenceScoringEngine scoringEngine;
    private final BearishLifecycleEngine bearishLifecycleEngine;
    private final RvolDataFailureGuard rvolDataFailureGuard;
    private final RvolResolutionService rvolResolutionService;

    public RegimeDecisionSnapshot analyze(
            String symbol,
            SymbolContext ctx,
            RealtimeRegimeEngine.LiveRegimeEvaluation eval,
            ScannerOpportunityDto enriched,
            LiveSymbolScanState state,
            int scannerRank,
            int scanGeneration,
            PremarketIntelligenceService premarketService
    ) {
        IntelligenceScoringEngine.Scores s = eval.scores();
        IntelligenceScoringEngine.TriggerResult t = eval.trigger();
        Double rvol = rvolResolutionService.resolveFromLabel(enriched.rvolLabel(), ctx);
        int dominance = state != null ? state.dominanceScore() : 0;
        int velocity = state != null ? state.convictionVelocity() : 0;
        int persistence = enriched.continuationPersistence();
        boolean degrading = enriched.deteriorationLevel() != null
                && !"HEALTHY".equalsIgnoreCase(enriched.deteriorationLevel());
        boolean vwapRejected = ctx != null && ctx.getLiveVwap() != null && ctx.getLastPrice() != null
                && ctx.getLastPrice() < ctx.getLiveVwap().doubleValue() * 0.998;
        boolean failedReclaim = ctx != null && ctx.getLiveVwap() != null && ctx.getLastPrice() != null
                && ctx.getLastPrice() < ctx.getLiveVwap().doubleValue() * 0.995;

        int compressionBreakout = clamp(s.compressionEnergy()
                + (t.active() && t.triggerType() != null && t.triggerType().contains("COMPRESSION") ? 18 : 0)
                + mapOpportunityBoost(enriched.opportunityType(), "COMPRESSION"));
        int earlyExpansion = clamp(s.expansionProbability()
                + nanoBoost(ctx, "EARLY_EXPANSION")
                + mapOpportunityBoost(enriched.opportunityType(), "EXPANSION"));
        int continuation = clamp(
                (int) (s.continuationIntegrity() * 0.35 + s.continuationVelocity() * 0.35 + s.extensionHealth() * 0.2)
                        + (t.active() && t.triggerType() != null && t.triggerType().contains("CONTINUATION") ? 12 : 0));
        int secondLeg = clamp(
                (int) (s.pullbackEfficiency() * 0.4 + s.institutionalPressure() * 0.35)
                        + (t.active() && t.triggerType() != null && t.triggerType().contains("ORB") ? 14 : 0));

        int earlyWeakness = scoreBearishState(
                BearishBiasState.EARLY_WEAKNESS, enriched, dominance, velocity, persistence,
                enriched.exhaustionProbability(), vwapRejected, failedReclaim, degrading, enriched.opportunityType());
        int failedTrend = scoreBearishState(
                BearishBiasState.FAILED_RECLAIM, enriched, dominance, velocity, persistence,
                enriched.exhaustionProbability(), vwapRejected, failedReclaim, degrading, enriched.opportunityType());
        int distribution = scoreBearishState(
                BearishBiasState.DISTRIBUTION, enriched, dominance, velocity, persistence,
                enriched.exhaustionProbability(), vwapRejected, failedReclaim, degrading, enriched.opportunityType());
        int rollover = scoreBearishState(
                BearishBiasState.PANIC_EXPANSION, enriched, dominance, velocity, persistence,
                enriched.exhaustionProbability(), vwapRejected, failedReclaim, degrading, enriched.opportunityType());

        PremarketSnapshotDto pm = premarketService != null && premarketService.enabled()
                ? premarketService.get(symbol).orElse(PremarketSnapshotDto.empty(symbol))
                : PremarketSnapshotDto.empty(symbol);
        int pmScore = pm.premarketQualityScore();
        int pmPenalty = PenaltyLegitimacyRules.pmPenalty(pm.trendState());
        double gapPct = pm.premarketGapPct();
        String suppressionLevel = enriched.suppressionLevel() != null
                ? enriched.suppressionLevel()
                : "NONE";

        boolean bypassRvolPenalty = false;
        int rvolPenalty = 0;
        if (rvol != null && rvol < PenaltyLegitimacyRules.RVOL_THRESHOLD) {
            if (rvolDataFailureGuard.isFailsafeActive()) {
                bypassRvolPenalty = true;
            } else {
                rvolPenalty = PenaltyLegitimacyRules.RVOL_PENALTY;
            }
        }
        RvolHealthState rvolHealthState = RvolHealthService.symbolState(
                rvol,
                ctx != null && ctx.getLastUpdate() != null,
                (ctx != null && ctx.getAvgDailyVolume() != null && ctx.getAvgDailyVolume() > 0)
                        || (enriched.rvolLabel() != null && !enriched.rvolLabel().contains("0.0")));
        int supportPenalty = PenaltyLegitimacyRules.SUPPORT_TRIGGER.equalsIgnoreCase(suppressionLevel)
                ? PenaltyLegitimacyRules.SUPPORT_PENALTY
                : 0;
        int integrity = enriched.triggerIntegrity();
        int integrityPenalty = integrity < 50 ? 10 : (integrity < 60 ? 5 : 0);
        int otherPenalty = degrading ? 5 : 0;

        String bullishDisplay = mapBullishDisplay(enriched.opportunityType(), t.classification());
        String bearishLifecycle = enriched.bearishLifecycle() != null
                ? enriched.bearishLifecycle()
                : BearishBiasState.EARLY_WEAKNESS.name();

        Map<String, Integer> bullish = new LinkedHashMap<>();
        bullish.put("COMPRESSION_BREAKOUT", compressionBreakout);
        bullish.put("EARLY_EXPANSION", earlyExpansion);
        bullish.put("CONTINUATION", continuation);
        bullish.put("SECOND_LEG", secondLeg);

        Map<String, Integer> bearish = new LinkedHashMap<>();
        bearish.put("EARLY_WEAKNESS", earlyWeakness);
        bearish.put("FAILED_TREND", failedTrend);
        bearish.put("DISTRIBUTION", distribution);
        bearish.put("ROLLOVER", rollover);

        var topBull = maxEntry(bullish);
        var topBear = maxEntry(bearish);

        int rawBullish = topBull.getValue();
        int totalPenalty = pmPenalty + rvolPenalty + supportPenalty + integrityPenalty + otherPenalty;
        int effectiveBullish = Math.max(0, rawBullish - totalPenalty);

        List<String> penalties = new ArrayList<>();
        if (pmPenalty > 0) {
            penalties.add("Premarket " + formatPmState(pm.trendState()) + " penalty -" + pmPenalty);
        }
        if (rvolPenalty > 0 && rvol != null) {
            penalties.add("RVOL penalty -" + rvolPenalty + " (" + String.format(Locale.US, "%.2f", rvol) + " < 1.5)");
        } else if (bypassRvolPenalty) {
            penalties.add("RVOL penalty bypassed due to market-wide RVOL data failure");
        }
        if (supportPenalty > 0) {
            penalties.add("Long support warning -" + supportPenalty);
        }
        if (integrityPenalty > 0) {
            penalties.add("Integrity penalty -" + integrityPenalty + " (integrity " + integrity + ")");
        }
        if (otherPenalty > 0) {
            penalties.add("Deterioration penalty -" + otherPenalty);
        }

        String winningEngine;
        String finalRegime;
        int winningScore;
        if (topBear.getValue() >= effectiveBullish) {
            winningEngine = "BEARISH_LIFECYCLE";
            finalRegime = resolveBearishLabel(topBear.getKey(), bearishLifecycle);
            winningScore = topBear.getValue();
        } else {
            winningEngine = "BULLISH_SCANNER";
            finalRegime = mapBullishLabel(topBull.getKey(), bullishDisplay);
            winningScore = effectiveBullish;
        }

        List<RegimeDecisionAuditDtos.RejectedRegime> rejected = buildRejected(
                bullish, bearish, finalRegime, effectiveBullish, topBear.getValue());

        String summary = buildSummary(
                topBull, topBear, effectiveBullish, finalRegime, winningEngine, penalties, bullishDisplay, bearishLifecycle);

        RegimeDecisionSnapshot row = new RegimeDecisionSnapshot();
        row.setSymbol(symbol.toUpperCase());
        row.setTimestampMs(System.currentTimeMillis());
        row.setScanGeneration(scanGeneration);
        row.setScannerRank(scannerRank);
        row.setFinalRegime(finalRegime);
        row.setBullishDisplayRegime(bullishDisplay);
        row.setBearishLifecycle(bearishLifecycle);
        row.setWinningEngine(winningEngine);
        row.setWinningScore(winningScore);
        row.setCompressionBreakoutScore(compressionBreakout);
        row.setEarlyExpansionScore(earlyExpansion);
        row.setContinuationScore(continuation);
        row.setSecondLegScore(secondLeg);
        row.setEarlyWeaknessScore(earlyWeakness);
        row.setFailedTrendScore(failedTrend);
        row.setDistributionScore(distribution);
        row.setRolloverScore(rollover);
        row.setPmState(pm.trendState() != null ? pm.trendState().name() : "UNKNOWN");
        row.setPmScore(pmScore);
        row.setPmPenalty(pmPenalty);
        row.setGapPct(gapPct);
        row.setConviction(enriched.convictionScore());
        row.setDominance(dominance);
        row.setPersistence(persistence);
        row.setRvol(rvol);
        row.setIntegrity(integrity);
        row.setSelectedRegime(finalRegime);
        row.setPenaltyReasons(penalties);
        row.setRejectedRegimes(rejected);
        row.setSummaryReason(summary);
        row.setBullishLeader(topBull.getKey());
        row.setBearishLeader(topBear.getKey());
        row.setTopBullishScore(rawBullish);
        row.setTopBearishScore(topBear.getValue());
        row.setRawBullishScore(rawBullish);
        row.setEffectiveBullishScore(effectiveBullish);
        row.setTotalPenalty(totalPenalty);
        row.setRvolPenalty(rvolPenalty);
        row.setSupportPenalty(supportPenalty);
        row.setIntegrityPenalty(integrityPenalty);
        row.setOtherPenalty(otherPenalty);
        row.setRvolHealthState(rvolHealthState.name());
        row.setBypassRvolPenalty(bypassRvolPenalty);
        PenaltyLegitimacyBuilder.applyToSnapshot(
                row,
                row.getPmState(),
                pmScore,
                gapPct,
                pmPenalty,
                rvol,
                rvolPenalty,
                bypassRvolPenalty,
                suppressionLevel,
                supportPenalty,
                integrity,
                integrityPenalty,
                degrading,
                otherPenalty
        );
        return row;
    }

    public static String formatTimeEt(long timestampMs) {
        return Instant.ofEpochMilli(timestampMs).atZone(ET).format(TIME_FMT);
    }

    private int scoreBearishState(
            BearishBiasState target,
            ScannerOpportunityDto dto,
            int dominance,
            int velocity,
            int persistence,
            int exhaustion,
            boolean vwapRejected,
            boolean failedReclaim,
            boolean degrading,
            String opportunityType
    ) {
        BearishBiasState actual = bearishLifecycleEngine.evaluate(
                dto.convictionScore(), dominance, persistence, velocity, exhaustion,
                vwapRejected, failedReclaim, degrading, opportunityType);
        int base = switch (target) {
            case EARLY_WEAKNESS -> 55 + (dominance < 80 ? 18 : 0) + (velocity < 0 ? 12 : 0)
                    + dto.exhaustionProbability() / 5;
            case FAILED_RECLAIM, VWAP_REJECTION, BREAKDOWN_CONFIRMATION -> 40
                    + (failedReclaim ? 28 : 0) + (vwapRejected ? 22 : 0);
            case DISTRIBUTION -> 38 + (degrading ? 25 : 0) + (persistence < 45 ? 18 : 0);
            case PANIC_EXPANSION, EXHAUSTION_BOUNCE, ACCELERATED_SELLING -> 35
                    + (exhaustion >= 70 ? 30 : 0) + (velocity <= -10 ? 20 : 0);
            default -> 30;
        };
        if (actual == target) {
            base += 15;
        }
        return clamp(base + dto.bearishBias() / 4);
    }

    private static List<RegimeDecisionAuditDtos.RejectedRegime> buildRejected(
            Map<String, Integer> bullish,
            Map<String, Integer> bearish,
            String selected,
            int effectiveBullish,
            int topBearish
    ) {
        List<RegimeDecisionAuditDtos.RejectedRegime> out = new ArrayList<>();
        for (var e : bullish.entrySet()) {
            if (!selected.equals(mapBullishLabel(e.getKey(), e.getKey()))) {
                out.add(new RegimeDecisionAuditDtos.RejectedRegime(
                        e.getKey(), "BULLISH_SCANNER", e.getValue(),
                        "Lost to bearish lifecycle by " + Math.max(0, topBearish - effectiveBullish) + " effective points"));
            }
        }
        for (var e : bearish.entrySet()) {
            String label = resolveBearishLabel(e.getKey(), e.getKey());
            if (!selected.equals(label)) {
                out.add(new RegimeDecisionAuditDtos.RejectedRegime(
                        label, "BEARISH_LIFECYCLE", e.getValue(), "Lower bearish candidate score"));
            }
        }
        out.sort(Comparator.comparingInt(RegimeDecisionAuditDtos.RejectedRegime::score).reversed());
        return out;
    }

    private static String buildSummary(
            Map.Entry<String, Integer> topBull,
            Map.Entry<String, Integer> topBear,
            int effectiveBullish,
            String finalRegime,
            String winningEngine,
            List<String> penalties,
            String bullishDisplay,
            String bearishLifecycle
    ) {
        StringBuilder sb = new StringBuilder();
        sb.append("Selected ").append(finalRegime).append(" via ").append(winningEngine);
        sb.append(". Bullish leader ").append(topBull.getKey()).append("=").append(topBull.getValue());
        sb.append(" (effective ").append(effectiveBullish).append(")");
        sb.append(" vs bearish ").append(topBear.getKey()).append("=").append(topBear.getValue());
        sb.append(". Display ").append(bullishDisplay).append(" / bearish overlay ").append(bearishLifecycle);
        if (!penalties.isEmpty()) {
            sb.append(". ").append(String.join("; ", penalties));
        }
        int gap = topBear.getValue() - effectiveBullish;
        if ("BEARISH_LIFECYCLE".equals(winningEngine) && topBull.getKey().contains("COMPRESSION")) {
            sb.append(". Compression breakout lost by ").append(Math.max(1, gap)).append(" points");
        }
        return sb.toString();
    }

    private static Map.Entry<String, Integer> maxEntry(Map<String, Integer> map) {
        return map.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .orElse(Map.entry("NONE", 0));
    }

    private static int mapOpportunityBoost(String opportunityType, String keyword) {
        if (opportunityType == null) {
            return 0;
        }
        String o = opportunityType.toUpperCase(Locale.US);
        if (o.contains(keyword)) {
            return 12;
        }
        return 0;
    }

    private static int nanoBoost(SymbolContext ctx, String typeHint) {
        if (ctx == null) {
            return 0;
        }
        var nano = NanoAnomalyDetector.detect(ctx, SymbolTickState.initial(ctx.getSymbol()));
        if (nano.opportunityType() != null && nano.opportunityType().contains(typeHint.split("_")[0])) {
            return Math.min(14, nano.anomalyScore() / 5);
        }
        return Math.min(8, nano.anomalyScore() / 6);
    }

    private static String formatPmState(PremarketTrendState state) {
        if (state == null) {
            return "Unknown";
        }
        return state.name().replace('_', ' ');
    }

    private static String mapBullishDisplay(String opportunityType, String classification) {
        if (classification != null && !classification.isBlank()) {
            return classification;
        }
        if (opportunityType == null) {
            return "UNKNOWN";
        }
        String o = opportunityType.toUpperCase(Locale.US);
        if (o.contains("COMPRESSION")) {
            return "COMPRESSION_BREAKOUT";
        }
        if (o.contains("EXPANSION") || o.contains("CONTINUATION")) {
            return "EARLY_EXPANSION";
        }
        return opportunityType;
    }

    private static String mapBullishLabel(String key, String fallback) {
        return switch (key) {
            case "COMPRESSION_BREAKOUT" -> "COMPRESSION_BREAKOUT";
            case "EARLY_EXPANSION" -> "EARLY_EXPANSION";
            case "CONTINUATION" -> "CONFIRMING";
            case "SECOND_LEG" -> "PERSISTING";
            default -> fallback;
        };
    }

    private static String resolveBearishLabel(String key, String fallback) {
        return switch (key) {
            case "EARLY_WEAKNESS" -> "EARLY_WEAKNESS";
            case "FAILED_TREND" -> "FAILED_RECLAIM";
            case "DISTRIBUTION" -> "DISTRIBUTION";
            case "ROLLOVER" -> "ROLLOVER";
            default -> fallback;
        };
    }

    private static int clamp(int v) {
        return Math.max(0, Math.min(100, v));
    }

}
