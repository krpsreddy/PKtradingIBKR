package com.tradingbot.swing.portfolio;

import com.tradingbot.swing.scanner.DailySwingOpportunity;
import com.tradingbot.swing.scanner.EntryState;
import com.tradingbot.swing.scanner.PutEntryState;
import com.tradingbot.swing.scanner.SwingTradePlan;
import com.tradingbot.swing.validation.SwingValidationAggregationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class SwingPortfolioBuilder {

    private final SwingPortfolioProperties properties;
    private final PositionQualityScorer positionScorer;
    private final SectorExposureEngine sectorEngine;
    private final PortfolioRiskEngine riskEngine;
    private final SwingValidationAggregationService validationAggregation;

    public SwingPortfolioDtos.SwingPortfolioResponseDto build(
            List<DailySwingOpportunity> longs,
            List<DailySwingOpportunity> shorts,
            double capital
    ) {
        Map<String, Double> gradeWinRates = PositionQualityScorer.winRatesByEntryGrade(
                validationAggregation.byEntryGrade(90));

        List<ScoredCandidate> candidates = new ArrayList<>();
        for (DailySwingOpportunity o : longs) {
            if (o.longEntryState() == EntryState.AVOID || o.longEntryState() == null) {
                continue;
            }
            candidates.add(score(o, true, gradeWinRates));
        }
        for (DailySwingOpportunity o : shorts) {
            if (o.putEntryState() == null || !o.putEntryState().actionable()) {
                continue;
            }
            candidates.add(score(o, false, gradeWinRates));
        }

        candidates.sort(Comparator.comparingInt(ScoredCandidate::positionScore).reversed());

        double cashTarget = cashTargetPct(candidates);
        double deployable = 100.0 - cashTarget;

        Map<String, Integer> sectorCounts = new HashMap<>();
        List<SwingPortfolioPosition> selected = new ArrayList<>();
        List<SwingPortfolioPosition> watchlist = new ArrayList<>();

        for (ScoredCandidate c : candidates) {
            if (c.positionScore() < properties.getMinAllocationScore()) {
                watchlist.add(toPosition(c, 0, capital, true));
                continue;
            }
            String sector = c.sector();
            if (!sectorEngine.canAdd(sector, sectorCounts, properties.getMaxPositionsPerSector())) {
                watchlist.add(toPosition(c, 0, capital, true));
                continue;
            }
            if (selected.size() >= properties.getMaxPositions()) {
                watchlist.add(toPosition(c, 0, capital, true));
                continue;
            }
            double rawAlloc = allocationForScore(c.positionScore());
            selected.add(toPosition(c, rawAlloc, capital, false));
            sectorEngine.recordAdd(sector, sectorCounts);
        }

        normalizeAllocations(selected, deployable, capital);

        Map<String, Double> sectorWeights = new LinkedHashMap<>();
        for (SwingPortfolioPosition p : selected) {
            sectorWeights.merge(p.sector(), p.allocationPct(), Double::sum);
        }
        Map<String, Double> sectorExposure = sectorEngine.exposurePct(sectorWeights);

        double invested = selected.stream().mapToDouble(SwingPortfolioPosition::allocationPct).sum();
        double cashPct = round1(Math.max(0, 100.0 - invested));

        PortfolioRiskEngine.PortfolioRiskResult risk = riskEngine.assess(selected, cashPct);
        int confidence = portfolioConfidence(selected, cashPct);

        PortfolioValidationInsights insights = validationInsights(candidates, selected);

        return new SwingPortfolioDtos.SwingPortfolioResponseDto(
                java.time.LocalDateTime.now(),
                capital,
                cashPct,
                round1(invested),
                confidence,
                risk.riskScore(),
                risk.riskLevel(),
                selected,
                watchlist.stream().limit(15).toList(),
                sectorExposure,
                insights.toDto(),
                risk.contributors()
        );
    }

    private ScoredCandidate score(
            DailySwingOpportunity o,
            boolean longSide,
            Map<String, Double> gradeWinRates
    ) {
        PositionQualityScorer.PositionScoreBreakdown b = positionScorer.breakdown(o, longSide, gradeWinRates);
        String action = longSide ? o.longEntryState().name() : o.putEntryState().name();
        String trend = longSide ? o.dailyLongGrade().label() : o.dailyShortGrade().label();
        String entry = longSide
                ? (o.longEntryGrade() != null ? o.longEntryGrade().label() : "—")
                : (o.putEntryGrade() != null ? o.putEntryGrade().label() : "—");
        return new ScoredCandidate(
                o,
                longSide,
                sectorEngine.resolveSector(o),
                b,
                action,
                trend,
                entry
        );
    }

    private static double cashTargetPct(List<ScoredCandidate> candidates) {
        long strong = candidates.stream().filter(c -> c.positionScore() >= 80).count();
        double avgTop5 = candidates.stream()
                .limit(5)
                .mapToInt(ScoredCandidate::positionScore)
                .average()
                .orElse(0);

        if (strong >= 6 && avgTop5 >= 78) {
            return 20;
        }
        if (strong >= 3 && avgTop5 >= 75) {
            return 45;
        }
        if (avgTop5 < 68 || strong < 2) {
            return 90;
        }
        return 70;
    }

    private static double allocationForScore(int score) {
        if (score > 90) {
            return 12.5;
        }
        if (score >= 80) {
            return 8.5;
        }
        if (score >= 70) {
            return 5.5;
        }
        return 0;
    }

    private static void normalizeAllocations(
            List<SwingPortfolioPosition> selected,
            double deployablePct,
            double capital
    ) {
        double sum = selected.stream().mapToDouble(SwingPortfolioPosition::allocationPct).sum();
        if (sum <= 0 || selected.isEmpty()) {
            return;
        }
        double scale = deployablePct / sum;
        for (int i = 0; i < selected.size(); i++) {
            SwingPortfolioPosition p = selected.get(i);
            double pct = round1(p.allocationPct() * scale);
            selected.set(i, new SwingPortfolioPosition(
                    p.symbol(), p.side(), p.sector(), p.trendGrade(), p.entryGrade(),
                    p.operationalAction(), p.positionScore(), p.trendQuality(), p.entryQuality(),
                    p.validationConfidence(), p.expectedMoveScore(), p.riskQuality(),
                    pct, round1(pct / 100.0 * capital), p.expectedMove(), p.expectedHold(),
                    p.distanceEma20Pct(), false
            ));
        }
    }

    private SwingPortfolioPosition toPosition(
            ScoredCandidate c,
            double allocPct,
            double capital,
            boolean watchlist
    ) {
        DailySwingOpportunity o = c.opp();
        SwingTradePlan plan = c.longSide() ? o.longTradePlan() : o.putTradePlan();
        String move = plan != null ? plan.expectedMove() : "—";
        String hold = plan != null ? plan.expectedHold() : "—";
        double capAlloc = round1(allocPct / 100.0 * capital);
        return new SwingPortfolioPosition(
                o.symbol(),
                c.longSide() ? "LONG" : "SHORT",
                c.sector(),
                c.trendGrade(),
                c.entryGrade(),
                c.action(),
                c.positionScore(),
                c.breakdown().trendQuality(),
                c.breakdown().entryQuality(),
                c.breakdown().validationConfidence(),
                c.breakdown().expectedMoveScore(),
                c.breakdown().riskQuality(),
                watchlist ? 0 : round1(allocPct),
                watchlist ? 0 : capAlloc,
                move,
                hold,
                o.distanceFromEma20Pct(),
                watchlist
        );
    }

    private static int portfolioConfidence(List<SwingPortfolioPosition> selected, double cashPct) {
        if (selected.isEmpty()) {
            return 0;
        }
        double avg = selected.stream().mapToInt(SwingPortfolioPosition::positionScore).average().orElse(0);
        int base = (int) Math.round(avg * 0.85 + (100 - cashPct) * 0.15);
        return Math.max(0, Math.min(100, base));
    }

    private static PortfolioValidationInsights validationInsights(
            List<ScoredCandidate> universe,
            List<SwingPortfolioPosition> selected
    ) {
        double avgAll = universe.stream().mapToInt(ScoredCandidate::positionScore).average().orElse(0);
        double avgSel = selected.stream().mapToInt(SwingPortfolioPosition::positionScore).average().orElse(0);
        double lift = avgSel - avgAll;
        String note = lift > 3
                ? "Portfolio selects higher-quality subset than scanner universe average."
                : "Portfolio aligned with broad scanner quality.";
        return new PortfolioValidationInsights(
                universe.size(),
                selected.size(),
                round1(avgAll),
                round1(avgSel),
                round1(lift),
                note
        );
    }

    private static double round1(double v) {
        return Math.round(v * 10.0) / 10.0;
    }

    private record ScoredCandidate(
            DailySwingOpportunity opp,
            boolean longSide,
            String sector,
            PositionQualityScorer.PositionScoreBreakdown breakdown,
            String action,
            String trendGrade,
            String entryGrade
    ) {
        int positionScore() {
            return breakdown.positionScore();
        }
    }

    private record PortfolioValidationInsights(
            int universeSize,
            int selectedSize,
            double avgUniverseScore,
            double avgPortfolioScore,
            double scoreLift,
            String note
    ) {
        SwingPortfolioDtos.PortfolioValidationInsightsDto toDto() {
            return new SwingPortfolioDtos.PortfolioValidationInsightsDto(
                    universeSize, selectedSize, avgUniverseScore, avgPortfolioScore, scoreLift, note);
        }
    }
}
