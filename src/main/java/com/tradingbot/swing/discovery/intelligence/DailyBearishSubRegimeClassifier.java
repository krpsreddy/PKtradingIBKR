package com.tradingbot.swing.discovery.intelligence;

import com.tradingbot.swing.daily.trend.DailySwingRegime;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * Phase 225E — re-balance bearish discovery families when base classifier lands on FAILED_TREND.
 */
@Component
public class DailyBearishSubRegimeClassifier {

    public String refineBearishFamily(
            String baseRegime,
            BigDecimal week52,
            BigDecimal rsVsSpy,
            BigDecimal ema50Slope,
            BigDecimal volumeExpansion,
            BigDecimal pullbackDepth,
            BigDecimal atrPct,
            int persistence,
            String maturity
    ) {
        if (baseRegime != null && !DailySwingRegime.FAILED_TREND.name().equals(baseRegime)) {
            return baseRegime;
        }
        double w52 = week52 != null ? week52.doubleValue() : 50;
        double rs = rsVsSpy != null ? rsVsSpy.doubleValue() : 0;
        double slope = ema50Slope != null ? ema50Slope.doubleValue() : 0;
        double vol = volumeExpansion != null ? volumeExpansion.doubleValue() : 1;
        double pull = pullbackDepth != null ? pullbackDepth.doubleValue() : 0;
        double atr = atrPct != null ? atrPct.doubleValue() : 2;
        int distScore = distributionScore(w52, rs, vol);
        int reclaim = reclaimFailureScore(w52, pull, persistence);
        int breakdown = breakdownPersistenceScore(slope, persistence);

        if (w52 >= 92 && atr >= 5 && rs <= -0.05) {
            return DailySwingRegime.CLIMAX_TOP.name();
        }
        if (distScore >= 60 && w52 >= 80) {
            return DailySwingRegime.DISTRIBUTION.name();
        }
        if (w52 >= 82 && persistence < 45 && atr >= 4) {
            return DailySwingRegime.EXHAUSTION.name();
        }
        if ("LATE".equals(maturity) || (w52 >= 70 && w52 < 90 && breakdown >= 52)) {
            return DailySwingRegime.LATE_STAGE_FAILURE.name();
        }
        if (slope < -0.5 && rs <= -0.03 && reclaim >= 58) {
            return DailySwingRegime.ROLL_OVER.name();
        }
        return DailySwingRegime.FAILED_TREND.name();
    }

    public static int distributionScore(double w52, double rs, double vol) {
        int s = 0;
        if (w52 >= 75) s += 25;
        if (w52 >= 85) s += 15;
        if (rs < 0) s += 20;
        if (rs < -0.05) s += 15;
        if (vol >= 1.2) s += 15;
        if (vol >= 1.5) s += 10;
        return Math.min(100, s);
    }

    public static int reclaimFailureScore(double w52, double pullback, int persistence) {
        int s = 40;
        if (w52 >= 60) s += 15;
        if (pullback >= 0.03) s += 15;
        if (persistence < 50) s += 20;
        return Math.min(100, s);
    }

    public static int breakdownPersistenceScore(double ema50Slope, int persistence) {
        int s = 30;
        if (ema50Slope < 0) s += 20;
        if (ema50Slope < -2) s += 15;
        if (persistence < 40) s += 20;
        return Math.min(100, s);
    }
}
