package com.tradingbot.swing.scanner;

import org.springframework.stereotype.Component;

@Component
public class DailySwingRankingEngine {

    public int longRankScore(double winRate, double avgReturn, int rsScore, int persistence) {
        double s = 0.35 * norm(winRate, 0, 100)
                + 0.30 * norm(avgReturn, -20, 25)
                + 0.20 * norm(rsScore, 0, 100)
                + 0.15 * norm(persistence, 0, 100);
        return clamp((int) Math.round(s * 100));
    }

    public int shortRankScore(int breakdownStrength, int reclaimFailure, int distributionScore, int persistenceDecay) {
        double s = 0.40 * norm(breakdownStrength, 0, 100)
                + 0.30 * norm(reclaimFailure, 0, 100)
                + 0.20 * norm(distributionScore, 0, 100)
                + 0.10 * norm(persistenceDecay, 0, 100);
        return clamp((int) Math.round(s * 100));
    }

    private static double norm(double value, double min, double max) {
        if (max <= min) {
            return 0;
        }
        double v = (value - min) / (max - min);
        return Math.max(0, Math.min(1, v));
    }

    private static int clamp(int v) {
        return Math.max(0, Math.min(100, v));
    }
}
