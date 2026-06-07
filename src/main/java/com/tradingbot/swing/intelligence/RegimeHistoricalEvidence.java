package com.tradingbot.swing.intelligence;

/** Historical outcomes for a daily regime cluster (mined 1Y samples). */
public record RegimeHistoricalEvidence(
        String regime,
        double winRate,
        double avgReturnPct,
        double avgHoldDays,
        int sampleCount
) {
    public static RegimeHistoricalEvidence empty(String regime) {
        return new RegimeHistoricalEvidence(regime, 0, 0, 18, 0);
    }
}
