package com.tradingbot.strategy.pkj025;

import java.util.Arrays;

/**
 * Indicator math with TradingView Pine v5 semantics, so signals match the PKJ-001 research script.
 * ta4j's RSI seeds its Wilder average differently from Pine's ta.rma, so it is not used here.
 */
public final class Pkj025Indicators {

    private Pkj025Indicators() {
    }

    /** Pine ta.sma: NaN until {@code length} values exist. Summed left to right over the window. */
    public static double[] sma(double[] src, int length) {
        double[] out = new double[src.length];
        Arrays.fill(out, Double.NaN);
        for (int i = length - 1; i < src.length; i++) {
            double sum = 0.0;
            for (int j = i - length + 1; j <= i; j++) {
                sum += src[j];
            }
            out[i] = sum / length;
        }
        return out;
    }

    /** Pine ta.rsi: Wilder smoothing (ta.rma) seeded with the SMA of the first {@code length} changes. */
    public static double[] rsi(double[] src, int length) {
        int n = src.length;
        double[] out = new double[n];
        Arrays.fill(out, Double.NaN);
        if (n <= length) {
            return out;
        }
        double alpha = 1.0 / length;
        double up = 0.0;
        double down = 0.0;
        for (int i = 1; i <= length; i++) {
            double ch = src[i] - src[i - 1];
            up += Math.max(ch, 0.0);
            down += Math.max(-ch, 0.0);
        }
        up = up / length;
        down = down / length;
        out[length] = value(up, down);
        for (int i = length + 1; i < n; i++) {
            double ch = src[i] - src[i - 1];
            up = alpha * Math.max(ch, 0.0) + (1.0 - alpha) * up;
            down = alpha * Math.max(-ch, 0.0) + (1.0 - alpha) * down;
            out[i] = value(up, down);
        }
        return out;
    }

    private static double value(double up, double down) {
        if (down == 0.0) {
            return 100.0;
        }
        if (up == 0.0) {
            return 0.0;
        }
        return 100.0 - 100.0 / (1.0 + up / down);
    }
}