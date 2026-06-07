package com.tradingbot.swing.scanner;

import com.tradingbot.swing.daily.trend.DailySwingRegime;
import com.tradingbot.swing.discovery.DailyDiscoveryDirection;
import org.springframework.stereotype.Component;

@Component
public class DailyShortGradeEngine {

    public DailyShortGrade grade(
            DailySwingRegime regime,
            double bearishWinRate,
            int shortRankScore,
            int breakdownStrength,
            int reclaimFailure
    ) {
        if (!DailyDiscoveryDirection.isBearishRegime(regime.name())) {
            return DailyShortGrade.NONE;
        }

        return switch (regime) {
            case ROLL_OVER -> rollOverGrade(bearishWinRate, shortRankScore, breakdownStrength, reclaimFailure);
            case CLIMAX_TOP -> bearishWinRate >= 50 && shortRankScore >= 80
                    ? DailyShortGrade.PUT_A_PLUS
                    : DailyShortGrade.PUT_A;
            case FAILED_TREND -> bearishWinRate >= 45 ? DailyShortGrade.PUT_A : DailyShortGrade.PUT_B;
            case LATE_STAGE_FAILURE -> bearishWinRate >= 42 ? DailyShortGrade.PUT_A : DailyShortGrade.PUT_B;
            case DISTRIBUTION -> DailyShortGrade.PUT_B;
            case EXHAUSTION -> DailyShortGrade.WATCH;
            default -> shortRankScore >= 70 ? DailyShortGrade.PUT_B : DailyShortGrade.WATCH;
        };
    }

    private static DailyShortGrade rollOverGrade(
            double wr, int rank, int breakdown, int reclaim
    ) {
        if (wr >= 50 && rank >= 82 && breakdown >= 60 && reclaim >= 58) {
            return DailyShortGrade.PUT_A_PLUS;
        }
        if (wr >= 42 && rank >= 70) {
            return DailyShortGrade.PUT_A;
        }
        return DailyShortGrade.PUT_B;
    }
}
