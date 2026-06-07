package com.tradingbot.swing.intelligence;

import com.tradingbot.swing.discovery.intelligence.DailyDiscoverySample;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Component
public class DailyExplainabilityGateEngine {

    /** Symbol-level gates using live metrics (Phase 226B). */
    public List<DailyIntelligenceDtos.DailyEngineeringGateDto> gatesForSymbol(
            String regime,
            DailyDiscoverySample sample,
            BearishConflictLevel conflict
    ) {
        List<DailyIntelligenceDtos.DailyEngineeringGateDto> gates = gatesForCluster(regime, List.of(sample));
        List<DailyIntelligenceDtos.DailyEngineeringGateDto> out = new ArrayList<>(gates);
        out.add(gate(
                "BearishConflict",
                conflict.name(),
                "==",
                "NONE",
                conflict == BearishConflictLevel.NONE,
                "BEARISH_CONFLICT"
        ));
        return out;
    }

    public List<DailyIntelligenceDtos.DailyEngineeringGateDto> gatesForCluster(
            String regime,
            List<DailyDiscoverySample> group
    ) {
        if (group == null || group.isEmpty()) {
            return List.of();
        }
        double avgPersist = avg(group, DailyDiscoverySample::persistence);
        double avgRs = avg(group, s -> s.rsScore());
        double avgEma50 = avgBd(group, DailyDiscoverySample::ema50SlopePct);
        double avgEma200 = avgBd(group, DailyDiscoverySample::ema200SlopePct);
        double avgPull = avgBd(group, DailyDiscoverySample::pullbackDepthPct);
        double avgVol = avgBd(group, DailyDiscoverySample::volumeExpansion);
        double avgRsSpy = avgDouble(group, s -> s.rsVsSpy().doubleValue() * 100);
        double avgDist = avg(group, DailyDiscoverySample::distributionScore);
        double avgReclaim = avg(group, DailyDiscoverySample::reclaimFailureScore);
        double avgBreak = avg(group, DailyDiscoverySample::breakdownPersistence);
        int persistDecay = (int) Math.max(0, 100 - avgPersist);

        return switch (regime != null ? regime : "") {
            case "HEALTHY_CONTINUATION" -> bullishHealthy(avgPersist, avgRs, avgEma50, avgEma200, avgPull, avgVol, avgRsSpy);
            case "EARLY_TREND" -> earlyTrend(avgPersist, avgRs, avgEma50, avgVol);
            case "PULLBACK_CONTINUATION" -> pullback(avgPersist, avgRs, avgPull, avgEma50);
            case "SECOND_LEG" -> secondLeg(avgPersist, avgRs, avgEma50, avgVol);
            case "PARABOLIC" -> parabolic(avgPersist, avgVol, avgRs);
            case "EXTENDED" -> extended(avgPull, avgRs);
            case "ROLL_OVER" -> rollOver(avgRsSpy, avgEma50, avgDist, avgReclaim, avgBreak, persistDecay);
            case "DISTRIBUTION" -> distribution(avgRsSpy, avgDist, avgEma50);
            case "EXHAUSTION" -> exhaustion(avgPersist, avgRs);
            case "CLIMAX_TOP" -> climax(avgRsSpy, avgVol);
            case "LATE_STAGE_FAILURE" -> lateFailure(avgPersist, avgBreak);
            case "FAILED_TREND" -> failedTrend(avgEma50, avgPersist, avgRs);
            default -> generic(regime, avgPersist, avgRs);
        };
    }

    private static List<DailyIntelligenceDtos.DailyEngineeringGateDto> bullishHealthy(
            double persist, double rs, double ema50, double ema200, double pull, double vol, double rsSpy
    ) {
        List<DailyIntelligenceDtos.DailyEngineeringGateDto> g = new ArrayList<>();
        g.add(gate("Persistence", persist, ">=", 70, persist >= 70, "PERSISTENCE"));
        g.add(gate("RS Strength", rs, ">=", 75, rs >= 75, "RS_SCORE"));
        g.add(gate("EMA50 Slope", ema50, ">=", 5, ema50 >= 5, "EMA50_SLOPE"));
        g.add(gate("EMA200 Slope", ema200, ">=", 2, ema200 >= 2, "EMA200_SLOPE"));
        g.add(gate("Pullback Depth", pull, "<=", 8, pull <= 8, "PULLBACK"));
        g.add(gate("Volume Expansion", vol, ">=", 1.5, vol >= 1.5, "VOLUME_EXP"));
        g.add(gate("Relative Strength Lead", rsSpy, ">=", 5, rsSpy >= 5, "RS_VS_SPY"));
        g.add(gate("Trend Maturity", maturityLabel(persist, rs), "==", "HEALTHY", true, "MATURITY"));
        return g;
    }

    private static List<DailyIntelligenceDtos.DailyEngineeringGateDto> earlyTrend(
            double persist, double rs, double ema50, double vol
    ) {
        return List.of(
                gate("Persistence", persist, ">=", 55, persist >= 55, "PERSISTENCE"),
                gate("RS Strength", rs, ">=", 60, rs >= 60, "RS_SCORE"),
                gate("EMA50 Slope", ema50, ">=", 2, ema50 >= 2, "EMA50_SLOPE"),
                gate("Volume Expansion", vol, ">=", 1.2, vol >= 1.2, "VOLUME_EXP")
        );
    }

    private static List<DailyIntelligenceDtos.DailyEngineeringGateDto> pullback(
            double persist, double rs, double pull, double ema50
    ) {
        return List.of(
                gate("Persistence", persist, ">=", 65, persist >= 65, "PERSISTENCE"),
                gate("RS Strength", rs, ">=", 65, rs >= 65, "RS_SCORE"),
                gate("Pullback Depth", pull, "<=", 4, pull <= 4, "PULLBACK"),
                gate("EMA50 Slope", ema50, ">=", 3, ema50 >= 3, "EMA50_SLOPE")
        );
    }

    private static List<DailyIntelligenceDtos.DailyEngineeringGateDto> secondLeg(
            double persist, double rs, double ema50, double vol
    ) {
        return List.of(
                gate("Persistence", persist, ">=", 68, persist >= 68, "PERSISTENCE"),
                gate("RS Strength", rs, ">=", 72, rs >= 72, "RS_SCORE"),
                gate("EMA50 Slope", ema50, ">=", 4, ema50 >= 4, "EMA50_SLOPE"),
                gate("Volume Expansion", vol, ">=", 1.3, vol >= 1.3, "VOLUME_EXP")
        );
    }

    private static List<DailyIntelligenceDtos.DailyEngineeringGateDto> parabolic(
            double persist, double vol, double rs
    ) {
        return List.of(
                gate("Persistence", persist, ">=", 50, persist >= 50, "PERSISTENCE"),
                gate("Volume Expansion", vol, ">=", 1.8, vol >= 1.8, "VOLUME_EXP"),
                gate("RS Strength", rs, ">=", 70, rs >= 70, "RS_SCORE")
        );
    }

    private static List<DailyIntelligenceDtos.DailyEngineeringGateDto> extended(double pull, double rs) {
        return List.of(
                gate("Pullback Depth", pull, ">", 6, pull > 6, "PULLBACK"),
                gate("RS Strength", rs, ">=", 55, rs >= 55, "RS_SCORE")
        );
    }

    private static List<DailyIntelligenceDtos.DailyEngineeringGateDto> rollOver(
            double rsSpy, double ema50, double dist, double reclaim, double breakdown, int persistDecay
    ) {
        List<DailyIntelligenceDtos.DailyEngineeringGateDto> g = new ArrayList<>();
        g.add(gate("RS Weakness", rsSpy, "<=", -5, rsSpy <= -5, "RS_VS_SPY"));
        g.add(gate(
                "EMA50 Slope",
                ema50 < 0 ? "negative" : fmt(ema50),
                "<",
                "0",
                ema50 < 0,
                "EMA50_SLOPE"
        ));
        g.add(gate("PersistenceDecay", persistDecay, ">=", 50, persistDecay >= 50, "PERSISTENCE_DECAY"));
        g.add(gate("Distribution", dist, ">=", 60, dist >= 60, "DISTRIBUTION"));
        g.add(gate("Reclaim Failure", reclaim, ">=", 58, reclaim >= 58, "RECLAIM_FAIL"));
        g.add(gate("Breakdown Acceleration", breakdown, ">=", 52, breakdown >= 52, "BREAKDOWN"));
        return g;
    }

    private static List<DailyIntelligenceDtos.DailyEngineeringGateDto> distribution(
            double rsSpy, double dist, double ema50
    ) {
        return List.of(
                gate("RS Weakness", rsSpy, "<=", -3, rsSpy <= -3, "RS_VS_SPY"),
                gate("Distribution", dist, ">=", 60, dist >= 60, "DISTRIBUTION"),
                gate("EMA50 Slope", ema50, "<=", 0, ema50 <= 0, "EMA50_SLOPE")
        );
    }

    private static List<DailyIntelligenceDtos.DailyEngineeringGateDto> exhaustion(double persist, double rs) {
        return List.of(
                gate("Persistence", persist, "<=", 50, persist <= 50, "PERSISTENCE"),
                gate("RS Strength", rs, "<=", 55, rs <= 55, "RS_SCORE")
        );
    }

    private static List<DailyIntelligenceDtos.DailyEngineeringGateDto> climax(double rsSpy, double vol) {
        return List.of(
                gate("RS Weakness", rsSpy, "<=", -8, rsSpy <= -8, "RS_VS_SPY"),
                gate("Volume Expansion", vol, ">=", 2.0, vol >= 2.0, "VOLUME_EXP")
        );
    }

    private static List<DailyIntelligenceDtos.DailyEngineeringGateDto> lateFailure(double persist, double breakdown) {
        return List.of(
                gate("Persistence", persist, "<=", 45, persist <= 45, "PERSISTENCE"),
                gate("Breakdown Persistence", breakdown, ">=", 55, breakdown >= 55, "BREAKDOWN")
        );
    }

    private static List<DailyIntelligenceDtos.DailyEngineeringGateDto> failedTrend(
            double ema50, double persist, double rs
    ) {
        return List.of(
                gate("EMA50 Slope", ema50, "<", 0, ema50 < 0, "EMA50_SLOPE"),
                gate("Persistence", persist, "<=", 40, persist <= 40, "PERSISTENCE"),
                gate("RS Strength", rs, "<=", 40, rs <= 40, "RS_SCORE")
        );
    }

    private static List<DailyIntelligenceDtos.DailyEngineeringGateDto> generic(String regime, double persist, double rs) {
        return List.of(
                gate("Persistence", persist, ">=", 50, persist >= 50, "PERSISTENCE"),
                gate("RS Strength", rs, ">=", 50, rs >= 50, "RS_SCORE"),
                gate("Regime", regime != null ? regime : "—", "==", regime, true, "REGIME")
        );
    }

    private static DailyIntelligenceDtos.DailyEngineeringGateDto gate(
            String label,
            double actual,
            String op,
            double threshold,
            boolean passed,
            String key
    ) {
        return new DailyIntelligenceDtos.DailyEngineeringGateDto(
                label,
                fmt(actual),
                op,
                fmt(threshold),
                passed,
                key
        );
    }

    private static DailyIntelligenceDtos.DailyEngineeringGateDto gate(
            String label,
            String actual,
            String op,
            String threshold,
            boolean passed,
            String key
    ) {
        return new DailyIntelligenceDtos.DailyEngineeringGateDto(label, actual, op, threshold, passed, key);
    }

    private static String fmt(double v) {
        return String.format(Locale.US, "%.1f", v);
    }

    private static String maturityLabel(double persist, double rs) {
        if (persist >= 70 && rs >= 75) return "HEALTHY";
        if (persist >= 55) return "MID";
        return "EARLY";
    }

    private static double avg(List<DailyDiscoverySample> g, java.util.function.ToIntFunction<DailyDiscoverySample> f) {
        return g.stream().mapToInt(f).average().orElse(0);
    }

    private static double avgBd(List<DailyDiscoverySample> g, java.util.function.Function<DailyDiscoverySample, java.math.BigDecimal> f) {
        return g.stream().map(s -> f.apply(s).doubleValue()).mapToDouble(d -> d).average().orElse(0);
    }

    private static double avgDouble(List<DailyDiscoverySample> g, java.util.function.ToDoubleFunction<DailyDiscoverySample> f) {
        return g.stream().mapToDouble(f).average().orElse(0);
    }
}
