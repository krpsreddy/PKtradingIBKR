package com.tradingbot.swing.scanner;

import com.tradingbot.swing.daily.trend.DailySwingRegime;
import org.springframework.stereotype.Component;

@Component
public class ExpectedMoveEngine {

    public ExpectedMoveResult compute(
            DailySwingRegime regime,
            double historicalAvgReturnPct,
            double historicalWinRate,
            double atrPct,
            double historicalHoldDays
    ) {
        double atr = atrPct > 0 ? atrPct : 2.5;
        double volAdj = Math.min(1.35, 1.0 + atr / 12.0);
        RegimeMoveProfile profile = profileFor(regime, historicalAvgReturnPct);

        double low = roundPct(profile.lowFactor() * Math.abs(historicalAvgReturnPct) * volAdj);
        double high = roundPct(profile.highFactor() * Math.abs(historicalAvgReturnPct) * volAdj);
        if (high < low + 1) {
            high = low + Math.max(2, atr);
        }

        String move = formatMove(low, high, historicalAvgReturnPct);
        String hold = formatHold(historicalHoldDays, regime);
        return new ExpectedMoveResult(move, hold, low, high);
    }

    private static RegimeMoveProfile profileFor(DailySwingRegime regime, double histReturn) {
        if (histReturn < 0) {
            return new RegimeMoveProfile(0.5, 0.9, false);
        }
        return switch (regime) {
            case HEALTHY_CONTINUATION, PULLBACK_CONTINUATION ->
                    new RegimeMoveProfile(0.65, 1.15, true);
            case SECOND_LEG, SWING_BREAKOUT ->
                    new RegimeMoveProfile(0.70, 1.25, true);
            case EARLY_TREND ->
                    new RegimeMoveProfile(0.55, 1.05, true);
            case EXTENDED, PARABOLIC, CLIMAX_TOP ->
                    new RegimeMoveProfile(0.35, 0.75, true);
            default -> new RegimeMoveProfile(0.60, 1.10, true);
        };
    }

    private static String formatMove(double low, double high, double histReturn) {
        if (histReturn < 0) {
            return String.format("%.0f%% to %.0f%%", -high, -low);
        }
        return String.format("+%.0f%% to +%.0f%%", low, high);
    }

    private static String formatHold(double holdDays, DailySwingRegime regime) {
        if (holdDays >= 18) {
            return Math.round(holdDays) + "d";
        }
        int low = switch (regime) {
            case SECOND_LEG -> 20;
            case HEALTHY_CONTINUATION, PULLBACK_CONTINUATION -> 22;
            default -> 18;
        };
        int high = low + 5;
        return low + "-" + high + "d";
    }

    private static double roundPct(double v) {
        return Math.round(v * 10.0) / 10.0;
    }

    public record ExpectedMoveResult(String expectedMove, String expectedHold, double moveLowPct, double moveHighPct) {
    }

    private record RegimeMoveProfile(double lowFactor, double highFactor, boolean bullish) {
    }
}
