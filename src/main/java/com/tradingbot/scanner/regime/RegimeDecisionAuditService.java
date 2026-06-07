package com.tradingbot.scanner.regime;

import com.tradingbot.intelligence.live.LiveSymbolScanState;
import com.tradingbot.intelligence.live.RealtimeRegimeEngine;
import com.tradingbot.intelligence.snapshot.dto.IntelligenceSnapshotDtos.ScannerOpportunityDto;
import com.tradingbot.scanner.validation.FalseNegativeValidationService;
import com.tradingbot.sessionintelligence.PremarketIntelligenceService;
import com.tradingbot.symbol.SymbolContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/** Phase 237 — records and serves regime decision forensics. */
@Service
@RequiredArgsConstructor
public class RegimeDecisionAuditService {

    private static final int CONFLICT_THRESHOLD = 70;
    private static final int FALSE_NEGATIVE_RAW_MIN = 90;
    private static final int FALSE_NEGATIVE_EFFECTIVE_MAX = 60;
    private static final ZoneId ET = ZoneId.of("America/New_York");

    private final RegimeDecisionAuditEngine engine;
    private final RegimeDecisionAuditStore store;
    private final PremarketIntelligenceService premarketIntelligenceService;
    private final FalseNegativeValidationService falseNegativeValidationService;

    public void record(
            String symbol,
            SymbolContext ctx,
            RealtimeRegimeEngine.LiveRegimeEvaluation eval,
            ScannerOpportunityDto enriched,
            LiveSymbolScanState state,
            int scannerRank,
            int scanGeneration
    ) {
        RegimeDecisionSnapshot row = engine.analyze(
                symbol, ctx, eval, enriched, state, scannerRank, scanGeneration, premarketIntelligenceService);
        store.append(row);
        falseNegativeValidationService.onRegimeScan(row, ctx);
    }

    public Optional<RegimeDecisionAuditDtos.DecisionAuditResponse> decisionAudit(String symbol) {
        if (symbol == null || symbol.isBlank()) {
            return Optional.empty();
        }
        RegimeDecisionSnapshot latest = store.latest(symbol);
        if (latest == null) {
            return Optional.empty();
        }
        List<RegimeDecisionAuditDtos.RegimeTimelineEntry> timeline = store.timeline(symbol).stream()
                .map(this::toTimeline)
                .toList();
        return Optional.of(new RegimeDecisionAuditDtos.DecisionAuditResponse(
                symbol.toUpperCase(),
                toDetail(latest),
                timeline
        ));
    }

    public List<RegimeDecisionAuditDtos.RegimeConflictRow> regimeConflicts() {
        List<RegimeDecisionAuditDtos.RegimeConflictRow> out = new ArrayList<>();
        for (RegimeDecisionSnapshot snap : store.latestPerSymbol()) {
            int topBull = snap.getTopBullishScore();
            int topBear = snap.getTopBearishScore();
            if (topBull > CONFLICT_THRESHOLD && topBear > CONFLICT_THRESHOLD) {
                out.add(new RegimeDecisionAuditDtos.RegimeConflictRow(
                        snap.getSymbol(),
                        snap.getTimestampMs(),
                        snap.getFinalRegime(),
                        snap.getBullishLeader(),
                        topBull,
                        snap.getBearishLeader(),
                        topBear,
                        topBear - snap.getEffectiveBullishScore(),
                        snap.getSummaryReason()
                ));
            }
        }
        out.sort(Comparator.comparingInt(RegimeDecisionAuditDtos.RegimeConflictRow::margin).reversed());
        return out;
    }

    /** Phase 237.1 — latest per-symbol penalty impact + session aggregates. */
    public RegimeDecisionAuditDtos.PenaltyImpactReport penaltyImpact() {
        List<RegimeDecisionAuditDtos.PenaltyImpactRow> symbols = store.latestPerSymbol().stream()
                .map(this::toPenaltyImpactRow)
                .sorted(Comparator.comparingInt(RegimeDecisionAuditDtos.PenaltyImpactRow::totalPenalty).reversed())
                .toList();
        List<RegimeDecisionSnapshot> today = snapshotsToday();
        List<RegimeDecisionAuditDtos.PenaltyStat> topPenalties = aggregatePenalties(today);
        int falseNegativeCount = (int) today.stream().filter(this::isFalseNegative).count();
        return new RegimeDecisionAuditDtos.PenaltyImpactReport(symbols, topPenalties, falseNegativeCount);
    }

    /** Phase 237.2 — per-symbol penalty legitimacy + pattern frequency + regime-wide flags. */
    public RegimeDecisionAuditDtos.PenaltyLegitimacyReport penaltyLegitimacy() {
        List<RegimeDecisionSnapshot> latest = store.latestPerSymbol();
        int universe = latest.size();
        List<RegimeDecisionAuditDtos.PenaltyLegitimacyRow> symbols = latest.stream()
                .map(this::toLegitimacyRow)
                .sorted(Comparator.comparingInt(RegimeDecisionAuditDtos.PenaltyLegitimacyRow::totalPenalty).reversed())
                .toList();
        List<RegimeDecisionAuditDtos.PenaltyPatternFrequency> patterns = buildPatternFrequency(latest, universe);
        List<RegimeDecisionAuditDtos.RegimeWideSuppressionFlag> flags = buildSuppressionFlags(patterns, universe);
        return new RegimeDecisionAuditDtos.PenaltyLegitimacyReport(universe, symbols, patterns, flags);
    }

    /** Phase 237.1 — raw bullish >= 90 but effective <= 60 (latest tick per symbol). */
    public List<RegimeDecisionAuditDtos.FalseNegativeRow> falseNegatives() {
        return store.latestPerSymbol().stream()
                .filter(this::isFalseNegative)
                .map(this::toFalseNegativeRow)
                .sorted(Comparator.comparingInt(RegimeDecisionAuditDtos.FalseNegativeRow::totalPenalty).reversed())
                .toList();
    }

    private List<RegimeDecisionSnapshot> snapshotsToday() {
        long dayStart = ZonedDateTime.now(ET).toLocalDate().atStartOfDay(ET).toInstant().toEpochMilli();
        return store.allEntries().stream()
                .filter(s -> s.getTimestampMs() >= dayStart)
                .toList();
    }

    private List<RegimeDecisionAuditDtos.PenaltyStat> aggregatePenalties(List<RegimeDecisionSnapshot> today) {
        List<RegimeDecisionAuditDtos.PenaltyStat> stats = new ArrayList<>();
        stats.add(aggregateNamed(today, "PM_WEAK_DRIFT", "PM Weak Drift",
                s -> s.getPmPenalty() > 0, RegimeDecisionSnapshot::getPmPenalty));
        stats.add(aggregateNamed(today, "RVOL", "RVOL",
                s -> s.getRvolPenalty() > 0, RegimeDecisionSnapshot::getRvolPenalty));
        stats.add(aggregateNamed(today, "SUPPORT", "Support Warning",
                s -> s.getSupportPenalty() > 0, RegimeDecisionSnapshot::getSupportPenalty));
        stats.add(aggregateNamed(today, "INTEGRITY", "Integrity",
                s -> s.getIntegrityPenalty() > 0, RegimeDecisionSnapshot::getIntegrityPenalty));
        stats.add(aggregateNamed(today, "OTHER", "Other",
                s -> s.getOtherPenalty() > 0, RegimeDecisionSnapshot::getOtherPenalty));
        stats.sort(Comparator.comparingInt(RegimeDecisionAuditDtos.PenaltyStat::count).reversed());
        return stats;
    }

    private static RegimeDecisionAuditDtos.PenaltyStat aggregateNamed(
            List<RegimeDecisionSnapshot> today,
            String penaltyName,
            String label,
            java.util.function.Predicate<RegimeDecisionSnapshot> filter,
            java.util.function.ToIntFunction<RegimeDecisionSnapshot> amount
    ) {
        List<RegimeDecisionSnapshot> hits = today.stream().filter(filter).toList();
        int count = hits.size();
        double avg = count == 0 ? 0.0
                : hits.stream().mapToInt(amount).average().orElse(0.0);
        return new RegimeDecisionAuditDtos.PenaltyStat(penaltyName, label, count, round1(avg));
    }

    private static double round1(double v) {
        return Math.round(v * 10.0) / 10.0;
    }

    private boolean isFalseNegative(RegimeDecisionSnapshot s) {
        int raw = s.getRawBullishScore() > 0 ? s.getRawBullishScore() : s.getTopBullishScore();
        int effective = s.getEffectiveBullishScore();
        return raw >= FALSE_NEGATIVE_RAW_MIN && effective <= FALSE_NEGATIVE_EFFECTIVE_MAX;
    }

    private RegimeDecisionAuditDtos.PenaltyImpactRow toPenaltyImpactRow(RegimeDecisionSnapshot s) {
        int raw = s.getRawBullishScore() > 0 ? s.getRawBullishScore() : s.getTopBullishScore();
        return new RegimeDecisionAuditDtos.PenaltyImpactRow(
                s.getSymbol(),
                raw,
                s.getEffectiveBullishScore(),
                s.getTopBearishScore(),
                s.getTotalPenalty(),
                toBreakdown(s),
                s.getBullishLeader(),
                s.getFinalRegime(),
                s.getTimestampMs()
        );
    }

    private RegimeDecisionAuditDtos.FalseNegativeRow toFalseNegativeRow(RegimeDecisionSnapshot s) {
        int raw = s.getRawBullishScore() > 0 ? s.getRawBullishScore() : s.getTopBullishScore();
        return new RegimeDecisionAuditDtos.FalseNegativeRow(
                s.getSymbol(),
                raw,
                s.getEffectiveBullishScore(),
                s.getTopBearishScore(),
                s.getTotalPenalty(),
                toBreakdown(s),
                s.getFinalRegime(),
                s.getBullishLeader(),
                s.getTimestampMs()
        );
    }

    private RegimeDecisionAuditDtos.PenaltyLegitimacyRow toLegitimacyRow(RegimeDecisionSnapshot s) {
        String pattern = s.getPenaltyPattern() != null ? s.getPenaltyPattern()
                : PenaltyLegitimacyRules.patternKey(
                s.getPmPenalty(), s.getRvolPenalty(), s.getSupportPenalty(),
                s.getIntegrityPenalty(), s.getOtherPenalty());
        String pmReason = s.getPmReason() != null ? s.getPmReason()
                : PenaltyLegitimacyRules.formatPmReason(
                s.getPmState(), s.getPmScore(), s.getGapPct(), s.getPmPenalty());
        String supportReason = s.getSupportReason() != null ? s.getSupportReason()
                : PenaltyLegitimacyRules.formatSupportReason(
                s.getSuppressionLevel() != null ? s.getSuppressionLevel() : "NONE",
                s.getSupportPenalty());
        List<RegimeDecisionAuditDtos.PenaltyLegitimacyDetail> details = s.getPenaltyLegitimacy() != null
                && !s.getPenaltyLegitimacy().isEmpty()
                ? s.getPenaltyLegitimacy()
                : List.of();
        return new RegimeDecisionAuditDtos.PenaltyLegitimacyRow(
                s.getSymbol(),
                s.getPmPenalty(),
                pmReason,
                s.getRvolPenalty(),
                s.getRvol(),
                PenaltyLegitimacyRules.RVOL_THRESHOLD,
                s.getSupportPenalty(),
                supportReason,
                s.getIntegrityPenalty(),
                s.getIntegrityReason() != null ? s.getIntegrityReason() : "",
                s.getOtherPenalty(),
                s.getOtherReason() != null ? s.getOtherReason() : "",
                s.getTotalPenalty(),
                pattern,
                details,
                s.getRvolHealthState() != null ? s.getRvolHealthState() : "UNKNOWN",
                s.isBypassRvolPenalty(),
                s.getTimestampMs()
        );
    }

    private static List<RegimeDecisionAuditDtos.PenaltyPatternFrequency> buildPatternFrequency(
            List<RegimeDecisionSnapshot> latest,
            int universe
    ) {
        Map<String, Integer> counts = new HashMap<>();
        for (RegimeDecisionSnapshot s : latest) {
            String key = s.getPenaltyPattern() != null ? s.getPenaltyPattern()
                    : PenaltyLegitimacyRules.patternKey(
                    s.getPmPenalty(), s.getRvolPenalty(), s.getSupportPenalty(),
                    s.getIntegrityPenalty(), s.getOtherPenalty());
            counts.merge(key, 1, Integer::sum);
        }
        return counts.entrySet().stream()
                .map(e -> new RegimeDecisionAuditDtos.PenaltyPatternFrequency(
                        e.getKey(),
                        e.getValue(),
                        universe == 0 ? 0.0 : round1(100.0 * e.getValue() / universe)
                ))
                .sorted(Comparator.comparingDouble(RegimeDecisionAuditDtos.PenaltyPatternFrequency::percent)
                        .reversed())
                .toList();
    }

    private static List<RegimeDecisionAuditDtos.RegimeWideSuppressionFlag> buildSuppressionFlags(
            List<RegimeDecisionAuditDtos.PenaltyPatternFrequency> patterns,
            int universe
    ) {
        List<RegimeDecisionAuditDtos.RegimeWideSuppressionFlag> flags = new ArrayList<>();
        for (RegimeDecisionAuditDtos.PenaltyPatternFrequency p : patterns) {
            double pct = p.percent() / 100.0;
            if (universe > 0 && pct > PenaltyLegitimacyRules.UNIVERSE_SUPPRESSION_THRESHOLD) {
                flags.add(new RegimeDecisionAuditDtos.RegimeWideSuppressionFlag(
                        p.pattern(),
                        p.count(),
                        p.percent(),
                        String.format(Locale.US,
                                "FLAG: pattern %s applied to %.0f%% of universe (%d/%d) — possible regime-wide suppression",
                                p.pattern(), p.percent(), p.count(), universe)
                ));
            }
        }
        return flags;
    }

    private static RegimeDecisionAuditDtos.PenaltyBreakdown toBreakdown(RegimeDecisionSnapshot s) {
        return new RegimeDecisionAuditDtos.PenaltyBreakdown(
                s.getPmPenalty(),
                s.getRvolPenalty(),
                s.getSupportPenalty(),
                s.getIntegrityPenalty(),
                s.getOtherPenalty()
        );
    }

    private RegimeDecisionAuditDtos.RegimeDecisionDetail toDetail(RegimeDecisionSnapshot s) {
        return new RegimeDecisionAuditDtos.RegimeDecisionDetail(
                s.getTimestampMs(),
                s.getScanGeneration(),
                s.getScannerRank(),
                s.getFinalRegime(),
                s.getBullishDisplayRegime(),
                s.getBearishLifecycle(),
                s.getWinningEngine(),
                s.getWinningScore(),
                new RegimeDecisionAuditDtos.BullishCandidates(
                        s.getCompressionBreakoutScore(),
                        s.getEarlyExpansionScore(),
                        s.getContinuationScore(),
                        s.getSecondLegScore()
                ),
                new RegimeDecisionAuditDtos.BearishCandidates(
                        s.getEarlyWeaknessScore(),
                        s.getFailedTrendScore(),
                        s.getDistributionScore(),
                        s.getRolloverScore()
                ),
                new RegimeDecisionAuditDtos.PremarketInfluence(
                        s.getPmState(),
                        s.getPmScore(),
                        s.getPmPenalty(),
                        s.getGapPct()
                ),
                new RegimeDecisionAuditDtos.RankingInputs(
                        s.getConviction(),
                        s.getDominance(),
                        s.getPersistence(),
                        s.getRvol(),
                        s.getIntegrity()
                ),
                new RegimeDecisionAuditDtos.DecisionTrace(
                        s.getSelectedRegime(),
                        s.getRejectedRegimes() != null ? s.getRejectedRegimes() : List.of(),
                        s.getPenaltyReasons() != null ? s.getPenaltyReasons() : List.of(),
                        s.getSummaryReason()
                )
        );
    }

    private RegimeDecisionAuditDtos.RegimeTimelineEntry toTimeline(RegimeDecisionSnapshot s) {
        return new RegimeDecisionAuditDtos.RegimeTimelineEntry(
                s.getTimestampMs(),
                RegimeDecisionAuditEngine.formatTimeEt(s.getTimestampMs()),
                s.getFinalRegime(),
                s.getWinningEngine(),
                s.getWinningScore(),
                s.getTopBullishScore(),
                s.getTopBearishScore(),
                s.getBullishLeader(),
                s.getBearishLeader()
        );
    }

}
