package com.tradingbot.scanner.validation;

/** Phase 238 — classifies forward move after bullish rejection. */
public final class FalseNegativeOutcomeClassifier {

    public static final double CORRECT_REJECTION_MAX_PCT = 2.0;
    public static final double FALSE_NEGATIVE_MIN_PCT = 5.0;
    public static final double SEVERE_FALSE_NEGATIVE_MIN_PCT = 10.0;

    private FalseNegativeOutcomeClassifier() {
    }

    public static FalseNegativeOutcomeClassification classify(double maxMovePct) {
        if (maxMovePct >= SEVERE_FALSE_NEGATIVE_MIN_PCT) {
            return FalseNegativeOutcomeClassification.SEVERE_FALSE_NEGATIVE;
        }
        if (maxMovePct > FALSE_NEGATIVE_MIN_PCT) {
            return FalseNegativeOutcomeClassification.FALSE_NEGATIVE;
        }
        if (maxMovePct < CORRECT_REJECTION_MAX_PCT) {
            return FalseNegativeOutcomeClassification.CORRECT_REJECTION;
        }
        return FalseNegativeOutcomeClassification.NEUTRAL;
    }

    public static double maxMovePct(double capturePrice, double highWaterMark) {
        if (capturePrice <= 0) {
            return 0;
        }
        return ((highWaterMark - capturePrice) / capturePrice) * 100.0;
    }

    public static double forwardReturnPct(double capturePrice, double price) {
        if (capturePrice <= 0) {
            return 0;
        }
        return ((price - capturePrice) / capturePrice) * 100.0;
    }
}
