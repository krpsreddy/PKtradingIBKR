package com.tradingbot.swing.discovery;

import com.tradingbot.swing.daily.trend.DailyRegime;
import com.tradingbot.swing.discovery.intelligence.DailyDiscoverySample;
import com.tradingbot.swing.discovery.intelligence.DailyDiscoverySampleMiner;
import com.tradingbot.swing.storage.DailyRegimeRepository;
import com.tradingbot.swing.storage.DailyRelativeStrengthRepository;
import com.tradingbot.swing.storage.DailyTrendScoreRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * Phase 224 — mines daily regime structures from 1Y daily candles + trend intelligence tables.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DailyBulkDiscoveryService {

    private static final int DEFAULT_LOOKBACK = 252;

    private final DailyDiscoverySampleMiner sampleMiner;
    private final DailyRegimeRepository regimeRepository;
    private final DailyTrendScoreRepository trendScoreRepository;
    private final DailyRelativeStrengthRepository relativeStrengthRepository;

    private final Map<String, CachedReport> cache = new ConcurrentHashMap<>();

    public DailyBulkDiscoveryDtos.DailyBulkDiscoveryReportDto report(int days, DailyDiscoveryDirection direction) {
        int lookback = normalizeDays(days);
        String key = direction.name() + ":" + lookback;
        CachedReport c = cache.get(key);
        if (c != null && System.currentTimeMillis() - c.atMs < 300_000 && c.report.meta().sampleCount() > 0) {
            return c.report;
        }
        DailyBulkDiscoveryDtos.DailyBulkDiscoveryReportDto built = build(lookback, direction);
        log.info("Daily {} discovery: {} regime-day samples (lookback {}d)",
                direction.name().toLowerCase(), built.meta().sampleCount(), lookback);
        cache.put(key, new CachedReport(built, System.currentTimeMillis()));
        return built;
    }

    public void evictCache() {
        cache.clear();
    }

    private DailyBulkDiscoveryDtos.DailyBulkDiscoveryReportDto build(int lookbackDays, DailyDiscoveryDirection direction) {
        List<Sample> samples = sampleMiner.mine(lookbackDays, direction).stream()
                .map(DailyBulkDiscoveryService::toSample)
                .toList();

        List<DailyBulkDiscoveryDtos.DailyExplainableRegimeDto> explainable = buildExplainable(samples, direction);
        List<DailyBulkDiscoveryDtos.DailyRegimeFamilyDto> families = buildFamilies(samples, direction);
        List<DailyBulkDiscoveryDtos.DailyFailureClusterDto> failures = buildFailures(samples, direction);
        List<DailyBulkDiscoveryDtos.DailyRsLeaderDto> rsLeaders = buildRsLeaders(direction);
        List<DailyBulkDiscoveryDtos.DailySectorDnaDto> sectorDna = buildSectorDna(samples);
        List<DailyBulkDiscoveryDtos.DailyTrendMaturityDto> maturity = buildMaturity(samples);

        var top = explainable.stream()
                .sorted(Comparator.comparingInt(DailyBulkDiscoveryDtos.DailyExplainableRegimeDto::discoveryConfidence).reversed())
                .limit(8)
                .toList();

        String disclaimer = direction == DailyDiscoveryDirection.BULLISH
                ? "Daily swing continuation research — 1Y daily candles, ~18d forward hold proxy."
                : "Daily bearish / breakdown research — failed trends, distribution, exhaustion.";
        var meta = new DailyBulkDiscoveryDtos.DailyMetaDto(
                lookbackDays,
                samples.size(),
                System.currentTimeMillis(),
                disclaimer,
                direction.name(),
                direction == DailyDiscoveryDirection.BULLISH ? "Trend · pullback · second-leg" : "Breakdown · failed trend · PUT context"
        );

        List<String> insights = buildInsights(explainable, samples.size(), direction);

        return new DailyBulkDiscoveryDtos.DailyBulkDiscoveryReportDto(
                meta, insights, explainable, families, failures, rsLeaders, sectorDna, maturity, top
        );
    }

    private List<DailyBulkDiscoveryDtos.DailyExplainableRegimeDto> buildExplainable(
            List<Sample> samples,
            DailyDiscoveryDirection direction
    ) {
        return samples.stream()
                .collect(Collectors.groupingBy(Sample::regime))
                .entrySet().stream()
                .map(e -> toExplainable(e.getKey(), e.getValue(), direction))
                .sorted(Comparator.comparingInt(DailyBulkDiscoveryDtos.DailyExplainableRegimeDto::discoveryConfidence).reversed())
                .toList();
    }

    private DailyBulkDiscoveryDtos.DailyExplainableRegimeDto toExplainable(
            String regime,
            List<Sample> group,
            DailyDiscoveryDirection direction
    ) {
        int n = group.size();
        long wins = group.stream().filter(Sample::win).count();
        double winRate = n > 0 ? 100.0 * wins / n : 0;
        double avgHold = group.stream().mapToInt(Sample::holdDays).average().orElse(18);
        double avgTrend = group.stream().mapToInt(Sample::trendScore).average().orElse(0);
        double avgRs = group.stream().mapToDouble(s -> s.rsVsSpy().doubleValue()).average().orElse(0);
        double avgPersist = group.stream().mapToInt(Sample::persistence).average().orElse(0);
        double avgAtrPct = group.stream().mapToDouble(s -> s.atrPct().doubleValue()).average().orElse(0);
        double avgEmaAlign = group.stream().mapToInt(Sample::emaAlignment).average().orElse(0);

        List<String> conditions = buildConditions(regime, avgEmaAlign, avgRs, avgAtrPct, avgPersist);
        int confidence = confidenceScore(n, winRate);
        String expectancy = winRate >= 65 ? "ELITE" : winRate >= 55 ? "SOLID" : winRate >= 45 ? "MIXED" : "WEAK";
        double contProb = direction == DailyDiscoveryDirection.BULLISH ? winRate : 100 - winRate;

        return new DailyBulkDiscoveryDtos.DailyExplainableRegimeDto(
                regime,
                direction.name(),
                conditions,
                round1(winRate),
                round1(avgHold),
                n,
                confidence,
                round1(avgTrend),
                round2(avgRs * 100),
                round1(contProb),
                expectancy
        );
    }

    private static List<String> buildConditions(String regime, double emaAlign, double rs, double atrPct, double persist) {
        List<String> c = new ArrayList<>();
        if (emaAlign >= 75) {
            c.add("20 EMA > 50 EMA > 200 EMA");
        } else if (emaAlign >= 50) {
            c.add("Partial bullish EMA alignment");
        }
        if (rs >= 0.08) {
            c.add("RS > " + String.format(Locale.US, "%.0f%%", rs * 100));
        } else if (rs >= 0.03) {
            c.add("RS > 3% vs SPY");
        }
        if (atrPct >= 2.5) {
            c.add("ATR% > 2.5%");
        }
        if (persist >= 70) {
            c.add("Persistence > 70");
        }
        if (c.isEmpty()) {
            c.add("Regime cluster: " + regime.replace('_', ' '));
        }
        return c;
    }

    private List<DailyBulkDiscoveryDtos.DailyRegimeFamilyDto> buildFamilies(
            List<Sample> samples,
            DailyDiscoveryDirection direction
    ) {
        return samples.stream()
                .collect(Collectors.groupingBy(s -> familyFor(s.regime(), direction)))
                .entrySet().stream()
                .map(e -> {
                    int n = e.getValue().size();
                    long wins = e.getValue().stream().filter(Sample::win).count();
                    double wr = n > 0 ? 100.0 * wins / n : 0;
                    double hold = e.getValue().stream().mapToInt(Sample::holdDays).average().orElse(18);
                    return new DailyBulkDiscoveryDtos.DailyRegimeFamilyDto(
                            e.getKey(), n, round1(wr), round1(wr), round1(hold));
                })
                .sorted(Comparator.comparingInt(DailyBulkDiscoveryDtos.DailyRegimeFamilyDto::sampleCount).reversed())
                .toList();
    }

    private static String familyFor(String regime, DailyDiscoveryDirection direction) {
        if (direction == DailyDiscoveryDirection.BEARISH) {
            return switch (regime) {
                case "FAILED_TREND" -> "FAILED_TREND";
                case "ROLL_OVER" -> "ROLL_OVER";
                case "DISTRIBUTION" -> "DISTRIBUTION";
                case "EXHAUSTION" -> "EXHAUSTION";
                case "CLIMAX_TOP" -> "CLIMAX_TOP";
                case "LATE_STAGE_FAILURE" -> "LATE_STAGE_FAILURE";
                default -> "BEARISH_CONTINUATION";
            };
        }
        return switch (regime) {
            case "HEALTHY_CONTINUATION", "EARLY_TREND" -> "TREND_CONTINUATION";
            case "PULLBACK_CONTINUATION" -> "PULLBACK_CONTINUATION";
            case "SECOND_LEG" -> "SECOND_LEG";
            case "SWING_BREAKOUT" -> "SWING_BREAKOUT";
            case "PARABOLIC" -> "PARABOLIC";
            case "EXTENDED" -> "EXTENDED";
            default -> "SECOND_LEG_CONTINUATION";
        };
    }

    private static Sample toSample(DailyDiscoverySample s) {
        return new Sample(
                s.symbol(),
                s.date(),
                s.regime(),
                s.sector(),
                s.trendScore(),
                s.persistence(),
                s.emaAlignment(),
                s.atrPct(),
                s.rsVsSpy(),
                s.rsVsQqq(),
                s.forwardReturnPct() / 100.0,
                s.holdDays(),
                s.win(),
                s.maturity()
        );
    }

    private List<DailyBulkDiscoveryDtos.DailyFailureClusterDto> buildFailures(
            List<Sample> samples,
            DailyDiscoveryDirection direction
    ) {
        return samples.stream()
                .filter(s -> !s.win())
                .collect(Collectors.groupingBy(s -> s.regime() + "|" + s.maturity()))
                .entrySet().stream()
                .map(e -> {
                    int freq = e.getValue().size();
                    double failRate = 100.0;
                    String dom = e.getKey().split("\\|")[0];
                    return new DailyBulkDiscoveryDtos.DailyFailureClusterDto(e.getKey(), freq, round1(failRate), dom);
                })
                .sorted(Comparator.comparingInt(DailyBulkDiscoveryDtos.DailyFailureClusterDto::frequency).reversed())
                .limit(12)
                .toList();
    }

    private List<DailyBulkDiscoveryDtos.DailyRsLeaderDto> buildRsLeaders(DailyDiscoveryDirection direction) {
        return trendScoreRepository.findLatestAsOfDate()
                .map(date -> trendScoreRepository.findByAsOfDateOrderByTrendScoreDesc(date).stream()
                        .filter(t -> !"SPY".equals(t.getSymbol()) && !"QQQ".equals(t.getSymbol()))
                        .map(t -> {
                            var regime = regimeRepository.findBySymbolAndAsOfDate(t.getSymbol(), date);
                            var rs = relativeStrengthRepository.findBySymbolAndAsOfDate(t.getSymbol(), date);
                            double rsSpy = rs.map(r -> r.getRsVsSpy().doubleValue()).orElse(0.0);
                            if (direction == DailyDiscoveryDirection.BULLISH && rsSpy < 0) {
                                return null;
                            }
                            if (direction == DailyDiscoveryDirection.BEARISH && rsSpy > 0) {
                                return null;
                            }
                            return new DailyBulkDiscoveryDtos.DailyRsLeaderDto(
                                    t.getSymbol(),
                                    round2(rsSpy * 100),
                                    round2(rs.map(r -> r.getRsVsQqq().doubleValue() * 100).orElse(0.0)),
                                    t.getTrendScore(),
                                    regime.map(DailyRegime::getRegime).orElse("—")
                            );
                        })
                        .filter(Objects::nonNull)
                        .sorted(Comparator.comparingDouble(DailyBulkDiscoveryDtos.DailyRsLeaderDto::rsVsSpy).reversed())
                        .limit(15)
                        .toList())
                .orElse(List.of());
    }

    private List<DailyBulkDiscoveryDtos.DailySectorDnaDto> buildSectorDna(List<Sample> samples) {
        return samples.stream()
                .collect(Collectors.groupingBy(Sample::sector))
                .entrySet().stream()
                .map(e -> {
                    int n = e.getValue().size();
                    long wins = e.getValue().stream().filter(Sample::win).count();
                    double wr = n > 0 ? 100.0 * wins / n : 0;
                    double avgTrend = e.getValue().stream().mapToInt(Sample::trendScore).average().orElse(0);
                    String dom = e.getValue().stream()
                            .collect(Collectors.groupingBy(Sample::regime, Collectors.counting()))
                            .entrySet().stream()
                            .max(Map.Entry.comparingByValue())
                            .map(Map.Entry::getKey)
                            .orElse("—");
                    return new DailyBulkDiscoveryDtos.DailySectorDnaDto(e.getKey(), n, round1(avgTrend), round1(wr), dom);
                })
                .sorted(Comparator.comparingInt(DailyBulkDiscoveryDtos.DailySectorDnaDto::sampleCount).reversed())
                .limit(12)
                .toList();
    }

    private List<DailyBulkDiscoveryDtos.DailyTrendMaturityDto> buildMaturity(List<Sample> samples) {
        return samples.stream()
                .collect(Collectors.groupingBy(Sample::maturity))
                .entrySet().stream()
                .map(e -> {
                    int n = e.getValue().size();
                    long wins = e.getValue().stream().filter(Sample::win).count();
                    double wr = n > 0 ? 100.0 * wins / n : 0;
                    String note = switch (e.getKey()) {
                        case "EARLY" -> "Base-building / early trend";
                        case "MATURE" -> "Established trend leg";
                        case "LATE" -> "Extended / late-stage";
                        default -> "Mid-cycle";
                    };
                    return new DailyBulkDiscoveryDtos.DailyTrendMaturityDto(e.getKey(), n, round1(wr), note);
                })
                .toList();
    }

    private static List<String> buildInsights(
            List<DailyBulkDiscoveryDtos.DailyExplainableRegimeDto> regimes,
            int sampleCount,
            DailyDiscoveryDirection direction
    ) {
        List<String> lines = new ArrayList<>();
        lines.add("Daily discovery mined " + sampleCount + " regime-day samples from 1Y daily candles.");
        regimes.stream().limit(3).forEach(r ->
                lines.add(r.regime() + ": WR " + String.format(Locale.US, "%.0f%%", r.winRate())
                        + ", avg hold " + String.format(Locale.US, "%.0f", r.avgHoldDays()) + "d, n=" + r.sampleCount()));
        if (direction == DailyDiscoveryDirection.BULLISH) {
            lines.add("Relative-strength leaders highlight symbols outperforming SPY/QQQ on 20d returns.");
        } else {
            lines.add("Bearish clusters emphasize failed trends and distribution with negative forward drift.");
        }
        return lines;
    }

    private static int confidenceScore(int n, double winRate) {
        if (n < 5) return Math.min(40, (int) winRate / 2);
        int base = (int) Math.round(winRate * 0.7 + Math.min(n, 50));
        return Math.max(0, Math.min(100, base));
    }

    private static int normalizeDays(int days) {
        if (days <= 7) return 7;
        if (days <= 30) return 30;
        if (days <= 90) return 90;
        return DEFAULT_LOOKBACK;
    }

    private static double round1(double v) {
        return BigDecimal.valueOf(v).setScale(1, RoundingMode.HALF_UP).doubleValue();
    }

    private static double round2(double v) {
        return BigDecimal.valueOf(v).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }

    private record Sample(
            String symbol,
            LocalDate date,
            String regime,
            String sector,
            int trendScore,
            int persistence,
            int emaAlignment,
            BigDecimal atrPct,
            BigDecimal rsVsSpy,
            BigDecimal rsVsQqq,
            double forwardReturn,
            int holdDays,
            boolean win,
            String maturity
    ) {
    }

    private record CachedReport(DailyBulkDiscoveryDtos.DailyBulkDiscoveryReportDto report, long atMs) {
    }
}
