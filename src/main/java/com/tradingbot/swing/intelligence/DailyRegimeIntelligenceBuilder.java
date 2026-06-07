package com.tradingbot.swing.intelligence;

import com.tradingbot.swing.discovery.intelligence.DailyDiscoverySample;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class DailyRegimeIntelligenceBuilder {

    private final DailyExplainabilityGateEngine gateEngine;

    public List<DailyIntelligenceDtos.DailyRegimeIntelligenceCardDto> build(
            List<DailyDiscoverySample> samples,
            boolean bullish
    ) {
        return samples.stream()
                .collect(Collectors.groupingBy(DailyDiscoverySample::regime))
                .entrySet().stream()
                .map(e -> card(e.getKey(), e.getValue(), bullish))
                .sorted(Comparator.comparingInt(DailyIntelligenceDtos.DailyRegimeIntelligenceCardDto::sampleCount).reversed())
                .toList();
    }

    private DailyIntelligenceDtos.DailyRegimeIntelligenceCardDto card(
            String regime,
            List<DailyDiscoverySample> group,
            boolean bullish
    ) {
        int n = group.size();
        long wins = group.stream().filter(DailyDiscoverySample::win).count();
        double wr = n > 0 ? 100.0 * wins / n : 0;
        double hold = group.stream().mapToInt(DailyDiscoverySample::holdDays).average().orElse(18);
        double avgRet = group.stream().mapToDouble(DailyDiscoverySample::forwardReturnPct).average().orElse(0);
        var gates = gateEngine.gatesForCluster(regime, group);

        return new DailyIntelligenceDtos.DailyRegimeIntelligenceCardDto(
                regime,
                structuralSummary(regime, bullish),
                gates,
                confidenceContributors(group),
                lifecyclePath(regime, bullish),
                failureConditions(regime, bullish),
                round1(wr),
                round1(wr),
                round1(hold),
                round1(avgRet),
                n
        );
    }

    private static List<String> confidenceContributors(List<DailyDiscoverySample> group) {
        double avgRs = group.stream().mapToInt(DailyDiscoverySample::rsScore).average().orElse(0);
        double avgPersist = group.stream().mapToInt(DailyDiscoverySample::persistence).average().orElse(0);
        return List.of(
                "RS score cluster avg: " + String.format(Locale.US, "%.0f", avgRs),
                "Persistence cluster avg: " + String.format(Locale.US, "%.0f", avgPersist),
                "Sample depth: n=" + group.size()
        );
    }

    private static List<String> lifecyclePath(String regime, boolean bullish) {
        if (!bullish) {
            return List.of(
                    "Distribution / rollover → breakdown persistence",
                    "Reclaim failure → failed trend confirmation",
                    "Forward hold proxy validates bearish drift"
            );
        }
        return switch (regime) {
            case "EARLY_TREND" -> List.of("Base → EMA20/50 reclaim → RS acceleration", "Pullback hold → continuation");
            case "HEALTHY_CONTINUATION" -> List.of("EMA stack aligned → shallow pullbacks", "RS lead vs SPY sustained");
            case "PULLBACK_CONTINUATION" -> List.of("Uptrend → EMA20 tag → bounce", "Volume stable → second push");
            case "SECOND_LEG" -> List.of("First leg → consolidation → RS re-lead", "Break prior swing high");
            case "PARABOLIC" -> List.of("Acceleration → volume expansion", "Monitor exhaustion handoff");
            case "EXTENDED" -> List.of("Late trend → wider pullbacks", "Tighten risk / partial profits");
            default -> List.of("Trend discovery → hold window validation", "Regime persistence check");
        };
    }

    public DailyIntelligenceDtos.DailyRegimeIntelligenceCardDto cardForRegime(
            String regime,
            List<DailyDiscoverySample> samples,
            boolean bullish
    ) {
        var group = samples.stream().filter(s -> s.regime().equals(regime)).toList();
        if (group.isEmpty()) {
            return null;
        }
        return card(regime, group, bullish);
    }

    private static List<String> failureConditions(String regime, boolean bullish) {
        if (!bullish) {
            return switch (regime) {
                case "ROLL_OVER" -> List.of(
                        "RS reclaim above SPY",
                        "EMA50 slope turns positive",
                        "Distribution score < 50"
                );
                default -> List.of(
                        "RS reclaim above SPY 20d",
                        "Close back above EMA50 with persistence > 60",
                        "Distribution score < 50"
                );
            };
        }
        return switch (regime) {
            case "HEALTHY_CONTINUATION" -> List.of("Close below EMA50", "Persistence < 55", "RS score < 60");
            case "EARLY_TREND" -> List.of("EMA20 loses EMA50", "RS turns negative vs SPY");
            case "EXTENDED", "PARABOLIC" -> List.of("Exhaustion regime handoff", "Volume climax without follow-through");
            default -> List.of("Failed trend regime", "Bearish daily conflict");
        };
    }

    private static String structuralSummary(String regime, boolean bullish) {
        if (!bullish) {
            return switch (regime) {
                case "ROLL_OVER" -> "High-level trend rolling — bear stack with RS decay and distribution pressure.";
                case "DISTRIBUTION" -> "Late-cycle distribution — elevated 52w with weakening RS.";
                case "EXHAUSTION" -> "Momentum fade — persistence collapse at extension.";
                case "CLIMAX_TOP" -> "Climax top — volatility + volume spike with RS failure.";
                case "LATE_STAGE_FAILURE" -> "Mature trend failure — breakdown persistence elevated.";
                default -> "Failed trend structure — price below EMA50 with bearish alignment.";
            };
        }
        return switch (regime) {
            case "HEALTHY_CONTINUATION" -> "Institutional trend — bullish EMA stack, RS lead, shallow pullbacks.";
            case "EARLY_TREND" -> "Early swing base — recent EMA20/50 cross with building RS.";
            case "PULLBACK_CONTINUATION" -> "Constructive pullback to EMA20 within intact uptrend.";
            case "SECOND_LEG" -> "Second leg acceleration after base — RS re-expansion.";
            case "PARABOLIC" -> "Parabolic extension — elevated ATR and volume; manage risk tightly.";
            case "EXTENDED" -> "Extended trend — elevated 52w; continuation with wider swings.";
            default -> "Daily swing continuation cluster — validated on 1Y history.";
        };
    }

    private static double round1(double v) {
        return Math.round(v * 10.0) / 10.0;
    }
}
