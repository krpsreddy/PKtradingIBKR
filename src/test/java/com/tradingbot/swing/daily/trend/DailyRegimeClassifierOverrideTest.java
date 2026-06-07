package com.tradingbot.swing.daily.trend;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DailyRegimeClassifierOverrideTest {

    private final DailyRegimeClassifier classifier = new DailyRegimeClassifier();

    @Test
    void earlyTrendWith33PctDistanceBecomesExtended() {
        DailySwingRegime out = classifier.applyExtensionOverrides(
                DailySwingRegime.EARLY_TREND, 33.0, 60, 65);
        assertEquals(DailySwingRegime.EXTENDED, out);
    }

    @Test
    void extremeExtensionBecomesParabolic() {
        DailySwingRegime out = classifier.applyExtensionOverrides(
                DailySwingRegime.EARLY_TREND, 28.0, 75, 85);
        assertEquals(DailySwingRegime.PARABOLIC, out);
    }
}
