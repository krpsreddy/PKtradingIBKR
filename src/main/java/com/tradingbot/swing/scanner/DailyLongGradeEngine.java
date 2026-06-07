package com.tradingbot.swing.scanner;

import com.tradingbot.swing.daily.trend.DailySwingRegime;
import com.tradingbot.swing.discovery.DailyDiscoveryDirection;
import com.tradingbot.swing.intelligence.RegimeHistoricalEvidence;
import org.springframework.stereotype.Component;

@Component
public class DailyLongGradeEngine {

    public DailyLongGrade grade(
            DailySwingRegime regime,
            RegimeHistoricalEvidence history,
            int rsScore,
            int persistence,
            int trendScore,
            int longRankScore
    ) {
        if (regime == DailySwingRegime.PARABOLIC) {
            return DailyLongGrade.AVOID;
        }
        if (DailyDiscoveryDirection.isBearishRegime(regime.name())) {
            return DailyLongGrade.AVOID;
        }

        double wr = history.winRate();
        double ret = history.avgReturnPct();

        return switch (regime) {
            case HEALTHY_CONTINUATION, EXTENDED -> gradeTrendLeader(wr, ret, rsScore, persistence, longRankScore);
            case SECOND_LEG -> gradeSecondLeg(wr, ret, rsScore, persistence, longRankScore);
            case SWING_BREAKOUT -> gradeBreakout(wr, ret, longRankScore);
            case EARLY_TREND, PULLBACK_CONTINUATION -> gradeEarlyPullback(wr, longRankScore);
            default -> gradeByScore(longRankScore, wr);
        };
    }

    private static DailyLongGrade gradeTrendLeader(
            double wr, double ret, int rs, int persist, int rank
    ) {
        if (wr >= 65 && ret >= 8 && rs >= 75 && persist >= 70) {
            return DailyLongGrade.A_PLUS;
        }
        if (wr >= 60 && ret >= 5 && rank >= 75) {
            return DailyLongGrade.A;
        }
        if (wr >= 50 && rank >= 58) {
            return DailyLongGrade.B;
        }
        return wr >= 45 ? DailyLongGrade.C : DailyLongGrade.AVOID;
    }

    private static DailyLongGrade gradeSecondLeg(double wr, double ret, int rs, int persist, int rank) {
        if (wr >= 67 && rs >= 65 && persist >= 65) {
            return DailyLongGrade.A;
        }
        if (wr >= 55 && rank >= 58) {
            return DailyLongGrade.B;
        }
        return wr >= 48 ? DailyLongGrade.C : DailyLongGrade.AVOID;
    }

    private static DailyLongGrade gradeBreakout(double wr, double ret, int rank) {
        if (wr >= 54 && ret >= 4 && rank >= 55) {
            return DailyLongGrade.B;
        }
        return wr >= 45 ? DailyLongGrade.C : DailyLongGrade.AVOID;
    }

    private static DailyLongGrade gradeEarlyPullback(double wr, int rank) {
        if (wr >= 49 && rank >= 50) {
            return DailyLongGrade.C;
        }
        return wr >= 40 ? DailyLongGrade.C : DailyLongGrade.AVOID;
    }

    private static DailyLongGrade gradeByScore(int rank, double wr) {
        if (rank >= 85 && wr >= 65) {
            return DailyLongGrade.A_PLUS;
        }
        if (rank >= 72 && wr >= 58) {
            return DailyLongGrade.A;
        }
        if (rank >= 58 && wr >= 50) {
            return DailyLongGrade.B;
        }
        if (rank >= 45 && wr >= 45) {
            return DailyLongGrade.C;
        }
        return DailyLongGrade.AVOID;
    }
}
