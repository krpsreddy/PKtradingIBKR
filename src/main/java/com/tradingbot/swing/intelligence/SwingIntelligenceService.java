package com.tradingbot.swing.intelligence;

import com.tradingbot.swing.daily.trend.DailySwingRegime;
import com.tradingbot.swing.daily.trend.DailyTrendComputationEngine;
import com.tradingbot.swing.daily.trend.DailyTrendMetrics;
import com.tradingbot.swing.discovery.DailyDiscoveryDirection;
import com.tradingbot.swing.discovery.intelligence.DailyDiscoverySample;
import com.tradingbot.swing.discovery.intelligence.DailyDiscoverySampleMiner;
import com.tradingbot.swing.storage.DailyTrendScoreRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class SwingIntelligenceService {

    private final DailyDiscoverySampleMiner sampleMiner;
    private final DailyExplainabilityGateEngine gateEngine;
    private final DailyRegimeIntelligenceBuilder intelligenceBuilder;
    private final DailySymbolIntelligenceService symbolIntelligenceService;
    private final DailyTrendComputationEngine trendComputationEngine;
    private final DailyTrendScoreRepository trendScoreRepository;

    private final Map<String, CachedSamples> sampleCache = new ConcurrentHashMap<>();

    public DailyIntelligenceDtos.DailyExplainableReportDto explainableRegimes(int days, DailyDiscoveryDirection direction) {
        List<DailyDiscoverySample> samples = cachedSamples(days, direction);
        boolean bullish = direction == DailyDiscoveryDirection.BULLISH;
        var intelByRegime = intelligenceBuilder.build(samples, bullish).stream()
                .collect(Collectors.toMap(DailyIntelligenceDtos.DailyRegimeIntelligenceCardDto::regime, c -> c, (a, b) -> a));

        List<DailyIntelligenceDtos.DailyExplainableRegimeCardDto> regimes = samples.stream()
                .collect(Collectors.groupingBy(DailyDiscoverySample::regime))
                .entrySet().stream()
                .map(e -> toExplainableCard(e.getKey(), e.getValue(), direction, intelByRegime.get(e.getKey())))
                .sorted(Comparator.comparingInt(DailyIntelligenceDtos.DailyExplainableRegimeCardDto::sampleCount).reversed())
                .toList();
        return new DailyIntelligenceDtos.DailyExplainableReportDto(
                days,
                samples.size(),
                direction.name(),
                System.currentTimeMillis(),
                regimes
        );
    }

    public DailyIntelligenceDtos.DailyIntelligenceReportDto bullishIntelligence(int days) {
        List<DailyDiscoverySample> samples = cachedSamples(days, DailyDiscoveryDirection.BULLISH);
        return new DailyIntelligenceDtos.DailyIntelligenceReportDto(
                days,
                samples.size(),
                "BULLISH",
                System.currentTimeMillis(),
                intelligenceBuilder.build(samples, true)
        );
    }

    public DailyIntelligenceDtos.DailyIntelligenceReportDto bearishIntelligence(int days) {
        List<DailyDiscoverySample> samples = cachedSamples(days, DailyDiscoveryDirection.BEARISH);
        return new DailyIntelligenceDtos.DailyIntelligenceReportDto(
                days,
                samples.size(),
                "BEARISH",
                System.currentTimeMillis(),
                intelligenceBuilder.build(samples, false)
        );
    }

    public DailyIntelligenceDtos.DailySymbolIntelligenceDto symbolIntelligence(String symbol) {
        return symbolIntelligenceService.symbol(symbol);
    }

    public DailyIntelligenceDtos.SwingTopListDto topBullish(int limit) {
        return topList(DailyDiscoveryDirection.BULLISH, limit);
    }

    public DailyIntelligenceDtos.SwingTopListDto topBearish(int limit) {
        return topList(DailyDiscoveryDirection.BEARISH, limit);
    }

    public DailyIntelligenceDtos.SwingSymbolExplainDto explainSymbol(String symbol) {
        var intel = symbolIntelligenceService.symbol(symbol);
        return new DailyIntelligenceDtos.SwingSymbolExplainDto(
                intel.symbol(),
                intel.regime(),
                intel.regimeSummary(),
                intel.score(),
                intel.persistence(),
                intel.relativeStrength(),
                intel.whyThisGrade(),
                intel.grade(),
                intel.score(),
                intel.avoidFlags()
        );
    }

    public DailyIntelligenceDtos.SwingGradeDto gradeSymbol(String symbol) {
        var intel = symbolIntelligenceService.symbol(symbol);
        return new DailyIntelligenceDtos.SwingGradeDto(
                intel.symbol(),
                intel.grade(),
                intel.score(),
                intel.regime(),
                intel.winRate(),
                intel.whyThisGrade(),
                intel.gradeReasons()
        );
    }

    public void evictCache() {
        sampleCache.clear();
        symbolIntelligenceService.evictCache();
    }

    private DailyIntelligenceDtos.SwingTopListDto topList(DailyDiscoveryDirection direction, int limit) {
        return trendScoreRepository.findLatestAsOfDate()
                .map(date -> trendScoreRepository.findByAsOfDateOrderByTrendScoreDesc(date).stream()
                        .filter(t -> !"SPY".equals(t.getSymbol()) && !"QQQ".equals(t.getSymbol()))
                        .map(t -> toTopCandidate(t.getSymbol(), direction))
                        .filter(java.util.Objects::nonNull)
                        .sorted(Comparator.comparingInt(DailyIntelligenceDtos.SwingTopCandidateDto::score).reversed())
                        .limit(limit)
                        .toList())
                .map(list -> new DailyIntelligenceDtos.SwingTopListDto(direction.name(), list.size(), list))
                .orElse(new DailyIntelligenceDtos.SwingTopListDto(direction.name(), 0, List.of()));
    }

    private DailyIntelligenceDtos.SwingTopCandidateDto toTopCandidate(String symbol, DailyDiscoveryDirection direction) {
        var intel = symbolIntelligenceService.symbol(symbol);
        DailyTrendMetrics m = trendComputationEngine.compute(symbol, null, null);
        if (!m.valid() || !direction.matchesRegime(m.regime().name())) {
            return null;
        }
        if (direction == DailyDiscoveryDirection.BULLISH && "AVOID".equals(intel.gradeLabel())) {
            return null;
        }
        if (direction == DailyDiscoveryDirection.BEARISH && !intel.grade().startsWith("PUT_")) {
            return null;
        }
        return new DailyIntelligenceDtos.SwingTopCandidateDto(
                intel.symbol(),
                intel.regime(),
                intel.grade(),
                intel.gradeLabel(),
                intel.score(),
                m.rsVsSpy() != null ? m.rsVsSpy().doubleValue() * 100 : 0,
                m.trendScore(),
                intel.winRate(),
                intel.avgReturn()
        );
    }

    private DailyIntelligenceDtos.DailyExplainableRegimeCardDto toExplainableCard(
            String regime,
            List<DailyDiscoverySample> group,
            DailyDiscoveryDirection direction,
            DailyIntelligenceDtos.DailyRegimeIntelligenceCardDto intel
    ) {
        int n = group.size();
        long wins = group.stream().filter(DailyDiscoverySample::win).count();
        double wr = n > 0 ? 100.0 * wins / n : 0;
        double hold = group.stream().mapToInt(DailyDiscoverySample::holdDays).average().orElse(18);
        double avgRet = group.stream().mapToDouble(DailyDiscoverySample::forwardReturnPct).average().orElse(0);
        String maturity = group.stream()
                .collect(Collectors.groupingBy(DailyDiscoverySample::maturity, Collectors.counting()))
                .entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse("MID");
        int confidence = confidenceScore(n, wr);
        double cont = direction == DailyDiscoveryDirection.BULLISH ? wr : 100 - wr;

        String parabolicWarning = null;
        if (DailySwingRegime.PARABOLIC.name().equals(regime)) {
            parabolicWarning = String.format(
                    "Historical collapse regime · WR %.0f%% · Avg return %.1f%% · Avoid chasing extension",
                    wr, avgRet
            );
        }

        String historicalOutcome = String.format(
                "Historical WR: %.0f%% · Average hold: %.0f days · Average return: %.1f%%",
                wr, hold, avgRet
        );

        return new DailyIntelligenceDtos.DailyExplainableRegimeCardDto(
                regime + "_CLUSTER_01",
                regime,
                n,
                round1(wr),
                round1(hold),
                round1(avgRet),
                gateEngine.gatesForCluster(regime, group),
                maturity,
                confidence,
                round1(cont),
                intel != null ? intel.structuralSummary() : regime,
                intel != null ? intel.confidenceContributors() : List.of(),
                intel != null ? intel.failureConditions() : List.of(),
                intel != null ? intel.lifecyclePath() : List.of(),
                historicalOutcome,
                parabolicWarning
        );
    }

    private List<DailyDiscoverySample> cachedSamples(int days, DailyDiscoveryDirection direction) {
        String key = direction.name() + ":" + days;
        CachedSamples c = sampleCache.get(key);
        if (c != null && System.currentTimeMillis() - c.atMs < 300_000) {
            return c.samples;
        }
        List<DailyDiscoverySample> mined = sampleMiner.mine(days, direction);
        sampleCache.put(key, new CachedSamples(mined, System.currentTimeMillis()));
        log.info("Daily swing intelligence mined {} {} samples ({}d)",
                mined.size(), direction.name().toLowerCase(), days);
        return mined;
    }

    private static int confidenceScore(int n, double winRate) {
        if (n < 5) return Math.min(40, (int) winRate / 2);
        return Math.max(0, Math.min(100, (int) Math.round(winRate * 0.7 + Math.min(n, 50))));
    }

    private static double round1(double v) {
        return Math.round(v * 10.0) / 10.0;
    }

    private record CachedSamples(List<DailyDiscoverySample> samples, long atMs) {
    }
}
