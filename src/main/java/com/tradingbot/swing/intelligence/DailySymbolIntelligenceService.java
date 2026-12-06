package com.tradingbot.swing.intelligence;

import com.tradingbot.swing.daily.DailyCandle;
import com.tradingbot.swing.daily.trend.DailyBarMath;
import com.tradingbot.swing.daily.trend.DailySwingRegime;
import com.tradingbot.swing.daily.trend.DailyTrendComputationEngine;
import com.tradingbot.swing.daily.trend.DailyTrendMetrics;
import com.tradingbot.swing.discovery.DailyDiscoveryDirection;
import com.tradingbot.swing.discovery.intelligence.DailyDiscoverySample;
import com.tradingbot.swing.discovery.intelligence.DailyDiscoverySampleMiner;
import com.tradingbot.swing.storage.DailyCandleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.ta4j.core.BarSeries;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/** Phase 226B — per-symbol daily swing intelligence and grading. */
@Service
@RequiredArgsConstructor
public class DailySymbolIntelligenceService {

    private final DailyTrendComputationEngine trendComputationEngine;
    private final DailyCandleRepository candleRepository;
    private final DailyDiscoverySampleMiner sampleMiner;
    private final DailyExplainabilityGateEngine gateEngine;
    private final SwingGradeEngine gradeEngine;

    private final Map<String, Map<String, RegimeHistoricalEvidence>> evidenceCache = new ConcurrentHashMap<>();

    public DailyIntelligenceDtos.DailySymbolIntelligenceDto symbol(String symbol) {
        String sym = symbol.toUpperCase();
        DailyTrendMetrics m = trendComputationEngine.compute(sym, null, null);
        if (!m.valid()) {
            return DailyIntelligenceDtos.DailySymbolIntelligenceDto.invalid(sym, m.regimeSummary());
        }

        List<DailyCandle> candles = candleRepository.findBySymbolOrderByDateAsc(sym);
        BarSeries series = DailyBarMath.toSeries(candles);
        double ema50Slope = DailyBarMath.emaSlopePct(series, 50, 10).doubleValue();
        double ema200Slope = DailyBarMath.emaSlopePct(series, 200, 20).doubleValue();
        double volExp = DailyBarMath.volumeExpansionRatio(series).doubleValue();
        double pullback = DailyBarMath.pullbackToEma20Pct(m.close(), m.ema20())
                .multiply(BigDecimal.valueOf(100))
                .setScale(2, RoundingMode.HALF_UP)
                .doubleValue();
        String maturity = DailyDiscoverySampleMiner.maturityBucket(m.week52Position());
        BearishConflictLevel conflict = SwingGradeEngine.bearishConflict(
                m.regime(), m.rsScore(), m.persistenceScore()
        );

        boolean bullishSide = !DailyDiscoveryDirection.isBearishRegime(m.regime().name());
        DailyDiscoveryDirection evidenceDir = bullishSide
                ? DailyDiscoveryDirection.BULLISH
                : DailyDiscoveryDirection.BEARISH;
        RegimeHistoricalEvidence evidence = evidenceFor(m.regime().name(), evidenceDir);

        SwingGradeInputs inputs = new SwingGradeInputs(
                sym,
                m.regime(),
                SwingGradeEngine.regimeFamily(m.regime()),
                evidence.winRate(),
                evidence.avgReturnPct(),
                evidence.avgHoldDays(),
                m.rsScore(),
                m.persistenceScore(),
                ema50Slope,
                ema200Slope,
                volExp,
                maturity,
                conflict,
                m.trendScore(),
                bullishSide
        );
        SwingGradeEngine.GradeResult grade = gradeEngine.grade(inputs);

        DailyDiscoverySample pseudo = pseudoSample(m, ema50Slope, ema200Slope, volExp, pullback, maturity);
        List<DailyIntelligenceDtos.DailyEngineeringGateDto> whyGates =
                gateEngine.gatesForSymbol(m.regime().name(), pseudo, conflict);

        return new DailyIntelligenceDtos.DailySymbolIntelligenceDto(
                sym,
                m.regime().name(),
                grade.gradeCode(),
                grade.gradeLabel(),
                grade.score(),
                round1(evidence.winRate() > 0 ? evidence.winRate() : grade.score()),
                round1(evidence.avgHoldDays()),
                round1(evidence.avgReturnPct()),
                m.persistenceScore(),
                m.rsScore(),
                round1(ema50Slope),
                round1(ema200Slope),
                round1(volExp),
                conflict.name(),
                m.regimeSummary(),
                whyGates,
                grade.reasons(),
                grade.avoidFlags(),
                grade.parabolicNote()
        );
    }

    public RegimeHistoricalEvidence evidenceFor(String regime, DailyDiscoveryDirection direction) {
        return evidenceCache
                .computeIfAbsent(direction.name(), d -> buildEvidenceMap(direction))
                .getOrDefault(regime, RegimeHistoricalEvidence.empty(regime));
    }

    public void evictCache() {
        evidenceCache.clear();
    }

    private Map<String, RegimeHistoricalEvidence> buildEvidenceMap(DailyDiscoveryDirection direction) {
        return sampleMiner.mine(252, direction).stream()
                .collect(Collectors.groupingBy(DailyDiscoverySample::regime))
                .entrySet().stream()
                .collect(Collectors.toMap(
                        Map.Entry::getKey,
                        e -> {
                            var g = e.getValue();
                            int n = g.size();
                            long wins = g.stream().filter(DailyDiscoverySample::win).count();
                            double wr = n > 0 ? 100.0 * wins / n : 0;
                            double avgRet = g.stream().mapToDouble(DailyDiscoverySample::forwardReturnPct).average().orElse(0);
                            double hold = g.stream().mapToInt(DailyDiscoverySample::holdDays).average().orElse(18);
                            return new RegimeHistoricalEvidence(e.getKey(), round1(wr), round1(avgRet), round1(hold), n);
                        }
                ));
    }

    private static DailyDiscoverySample pseudoSample(
            DailyTrendMetrics m,
            double ema50Slope,
            double ema200Slope,
            double volExp,
            double pullback,
            String maturity
    ) {
        return new DailyDiscoverySample(
                m.symbol(),
                m.asOfDate(),
                m.regime().name(),
                m.regime().name() + "_CLUSTER_01",
                "—",
                maturity,
                m.trendScore(),
                m.persistenceScore(),
                m.rsScore(),
                m.emaAlignmentScore(),
                m.atrPct(),
                m.rsVsSpy(),
                m.rsVsQqq(),
                m.week52Position(),
                BigDecimal.valueOf(pullback),
                BigDecimal.valueOf(ema50Slope),
                BigDecimal.valueOf(ema200Slope),
                BigDecimal.valueOf(volExp),
                0,
                0,
                0,
                0,
                18,
                true
        );
    }

    private static double round1(double v) {
        return Math.round(v * 10.0) / 10.0;
    }
}
