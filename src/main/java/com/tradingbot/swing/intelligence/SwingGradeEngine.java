package com.tradingbot.swing.intelligence;

import com.tradingbot.swing.daily.trend.DailySwingRegime;
import com.tradingbot.swing.daily.trend.DailyTrendMetrics;
import com.tradingbot.swing.discovery.DailyDiscoveryDirection;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class SwingGradeEngine {

    public record GradeResult(
            String gradeCode,
            String gradeLabel,
            int score,
            List<String> reasons,
            List<String> avoidFlags,
            String parabolicNote
    ) {
    }

    public GradeResult grade(SwingGradeInputs in) {
        List<String> reasons = new ArrayList<>();
        List<String> avoid = new ArrayList<>();

        if (in.regime() == DailySwingRegime.PARABOLIC) {
            avoid.add("Historical collapse regime");
            avoid.add("Avoid chasing extension");
            double wr = in.historicalWinRate() > 0 ? in.historicalWinRate() : 8;
            double ret = in.avgReturnPct() != 0 ? in.avgReturnPct() : -49;
            String note = String.format(
                    "WR %.0f%% · Avg return %.1f%%",
                    wr, ret
            );
            reasons.add("PARABOLIC mapped to AVOID — extension failure cluster");
            return new GradeResult(
                    SwingGrade.AVOID.name(),
                    "AVOID",
                    compositeScore(in),
                    reasons,
                    avoid,
                    note
            );
        }

        if (!in.bullishSide()) {
            return gradeBearishPut(in, reasons, avoid);
        }

        return gradeBullishSwing(in, reasons, avoid);
    }

    public GradeResult grade(DailyTrendMetrics m, RegimeHistoricalEvidence evidence, SwingGradeInputs live) {
        SwingGradeInputs merged = new SwingGradeInputs(
                live.symbol(),
                m.regime(),
                live.regimeFamily(),
                evidence.winRate() > 0 ? evidence.winRate() : live.historicalWinRate(),
                evidence.avgReturnPct() != 0 ? evidence.avgReturnPct() : live.avgReturnPct(),
                evidence.avgHoldDays() > 0 ? evidence.avgHoldDays() : live.avgHoldDays(),
                m.rsScore(),
                m.persistenceScore(),
                live.ema50SlopePct(),
                live.ema200SlopePct(),
                live.volumeExpansion(),
                live.trendMaturity(),
                live.bearishConflict(),
                m.trendScore(),
                true
        );
        return grade(merged);
    }

    private GradeResult gradeBullishSwing(SwingGradeInputs in, List<String> reasons, List<String> avoid) {
        if (shouldAvoidBullish(in, avoid)) {
            reasons.add("AVOID — bearish conflict, weak history, or failure regime");
            return new GradeResult(SwingGrade.AVOID.name(), "AVOID", compositeScore(in), reasons, avoid, null);
        }

        int score = compositeScore(in);

        boolean aPlus = in.historicalWinRate() >= 65
                && in.avgReturnPct() >= 10
                && in.rsScore() >= 80
                && in.persistence() >= 75
                && in.ema50SlopePct() > 0
                && in.ema200SlopePct() > 0
                && in.bearishConflict() == BearishConflictLevel.NONE;
        if (aPlus) {
            reasons.add("WR >= 65%, AvgReturn >= 10%, RS >= 80, Persistence >= 75, EMA50/200 positive, no bearish conflict");
            return new GradeResult(SwingGrade.SWING_A_PLUS.name(), "A+", score, reasons, avoid, null);
        }

        if (in.historicalWinRate() >= 60 && in.avgReturnPct() >= 7 && score >= 80) {
            reasons.add("WR >= 60%, AvgReturn >= 7%, Score >= 80");
            return new GradeResult(SwingGrade.SWING_A.name(), "A", score, reasons, avoid, null);
        }

        if (in.historicalWinRate() >= 50 && in.avgReturnPct() >= 4) {
            reasons.add("WR >= 50%, AvgReturn >= 4%");
            return new GradeResult(SwingGrade.SWING_B.name(), "B", score, reasons, avoid, null);
        }

        avoid.add("WR < 50% or AvgReturn < 4%");
        return new GradeResult(SwingGrade.AVOID.name(), "AVOID", score, reasons, avoid, null);
    }

    private GradeResult gradeBearishPut(SwingGradeInputs in, List<String> reasons, List<String> avoid) {
        int score = bearishPutScore(in);
        double wr = in.historicalWinRate();

        if (wr < 40 && in.bearishConflict() != BearishConflictLevel.HIGH) {
            avoid.add("Weak bearish historical WR");
            return new GradeResult("AVOID", "AVOID", score, reasons, avoid, null);
        }

        if (wr >= 55 && score >= 85 && in.bearishConflict() == BearishConflictLevel.HIGH) {
            reasons.add("Bearish WR >= 55%, breakdown score >= 85");
            return new GradeResult("PUT_A_PLUS", "PUT A+", score, reasons, avoid, null);
        }
        if (wr >= 48 && score >= 75) {
            reasons.add("Bearish WR >= 48%, PUT score >= 75");
            return new GradeResult("PUT_A", "PUT A", score, reasons, avoid, null);
        }
        if (wr >= 40 && score >= 65) {
            return new GradeResult("PUT_B", "PUT B", score, reasons, avoid, null);
        }
        avoid.add("Below PUT B thresholds");
        return new GradeResult("AVOID", "AVOID", score, reasons, avoid, null);
    }

    private static boolean shouldAvoidBullish(SwingGradeInputs in, List<String> avoid) {
        if (in.historicalWinRate() < 50) {
            avoid.add("Historical WR < 50%");
        }
        if (in.bearishConflict() == BearishConflictLevel.HIGH) {
            avoid.add("Bearish conflict HIGH");
        }
        String regime = in.regime().name();
        if (DailyDiscoveryDirection.isBearishRegime(regime)) {
            avoid.add("Bearish regime family: " + regime);
        }
        if (DailySwingRegime.DISTRIBUTION.name().equals(regime)
                || DailySwingRegime.EXHAUSTION.name().equals(regime)
                || DailySwingRegime.FAILED_TREND.name().equals(regime)) {
            avoid.add("Distribution / exhaustion / failed trend");
        }
        if (in.historicalWinRate() < 50 || in.bearishConflict() == BearishConflictLevel.HIGH) {
            return true;
        }
        return DailyDiscoveryDirection.isBearishRegime(regime)
                || DailySwingRegime.DISTRIBUTION == in.regime()
                || DailySwingRegime.EXHAUSTION == in.regime();
    }

    private static int compositeScore(SwingGradeInputs in) {
        return (int) Math.round(
                in.trendScore() * 0.30
                        + in.rsScore() * 0.25
                        + in.persistence() * 0.15
                        + Math.min(100, in.historicalWinRate()) * 0.15
                        + Math.min(30, Math.max(0, in.avgReturnPct())) * 0.15
        );
    }

    private static int bearishPutScore(SwingGradeInputs in) {
        int conflict = in.bearishConflict() == BearishConflictLevel.HIGH ? 25
                : in.bearishConflict() == BearishConflictLevel.LOW ? 10 : 0;
        return (int) Math.round(
                Math.min(100, in.historicalWinRate()) * 0.45
                        + in.persistence() * 0.15
                        + (100 - in.rsScore()) * 0.20
                        + conflict
                        + Math.min(20, Math.abs(Math.min(0, in.avgReturnPct())))
        );
    }

    public static BearishConflictLevel bearishConflict(DailySwingRegime regime, int rsScore, int persistence) {
        if (DailyDiscoveryDirection.isBearishRegime(regime.name())) {
            return BearishConflictLevel.HIGH;
        }
        if (regime == DailySwingRegime.EXHAUSTION || regime == DailySwingRegime.DISTRIBUTION) {
            return BearishConflictLevel.HIGH;
        }
        if (regime == DailySwingRegime.EXTENDED && (rsScore < 55 || persistence < 55)) {
            return BearishConflictLevel.LOW;
        }
        if (regime == DailySwingRegime.PARABOLIC) {
            return BearishConflictLevel.HIGH;
        }
        return BearishConflictLevel.NONE;
    }

    public static String regimeFamily(DailySwingRegime regime) {
        return switch (regime) {
            case HEALTHY_CONTINUATION, EARLY_TREND -> "TREND_CONTINUATION";
            case PULLBACK_CONTINUATION -> "PULLBACK_CONTINUATION";
            case SECOND_LEG -> "SECOND_LEG";
            case SWING_BREAKOUT -> "SWING_BREAKOUT";
            case PARABOLIC -> "PARABOLIC";
            case EXTENDED -> "EXTENDED";
            case ROLL_OVER -> "ROLL_OVER";
            case FAILED_TREND -> "FAILED_TREND";
            case DISTRIBUTION -> "DISTRIBUTION";
            case EXHAUSTION -> "EXHAUSTION";
            case CLIMAX_TOP -> "CLIMAX_TOP";
            case LATE_STAGE_FAILURE -> "LATE_STAGE_FAILURE";
        };
    }
}
