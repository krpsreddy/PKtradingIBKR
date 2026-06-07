package com.tradingbot.swing.scanner;

import com.tradingbot.swing.daily.trend.DailySwingRegime;
import com.tradingbot.swing.intelligence.BearishConflictLevel;
import com.tradingbot.swing.validation.SwingValidationFeedbackService;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class EntryIntelligenceEngineTest {

    private final EntryIntelligenceEngine engine = new EntryIntelligenceEngine(mockFeedback());

    private static SwingValidationFeedbackService mockFeedback() {
        SwingValidationFeedbackService fb = mock(SwingValidationFeedbackService.class);
        when(fb.confidenceMultiplier(anyString())).thenReturn(1.0);
        return fb;
    }

    @Test
    void extendedNearEma20IsWaitPullbackNotBuyNow() {
        EntryAnalysisInput in = copy(baseLongInput(DailySwingRegime.EXTENDED), 8.0, 72, 78);
        EntryQualityResult r = engine.analyze(in, true);
        assertEquals(EntryState.BUY_PULLBACK, r.longEntryState());
    }

    @Test
    void massivelyExtendedScoresBelowTightEntry() {
        EntryQualityResult tight = engine.analyze(
                copy(baseLongInput(DailySwingRegime.SECOND_LEG), 2.0, 75, 72), true);
        EntryQualityResult extended = engine.analyze(
                copy(baseLongInput(DailySwingRegime.EXTENDED), 22.0, 72, 78), true);
        assertTrue(tight.finalRankScore() > extended.finalRankScore());
        assertEquals(EntryState.TAKE_PROFITS, extended.longEntryState());
    }

    @Test
    void secondLegTightToEma20IsBuyNow() {
        EntryAnalysisInput in = copy(baseLongInput(DailySwingRegime.SECOND_LEG), 2.5, 75, 72);
        EntryQualityResult r = engine.analyze(in, true);
        assertEquals(EntryState.BUY_NOW, r.longEntryState());
        assertTrue(r.entryQualityScore() >= 85);
    }

    @Test
    void parabolicIsAlwaysAvoid() {
        EntryQualityResult r = engine.analyze(baseLongInput(DailySwingRegime.PARABOLIC), true);
        assertEquals(EntryState.AVOID, r.longEntryState());
    }

    @Test
    void rollOverBreakdownPutNow() {
        EntryAnalysisInput in = new EntryAnalysisInput(
                DailySwingRegime.ROLL_OVER,
                40, 30, 35, "MID",
                55, 8.0, 14.0, 1.2,
                65, 50, 75, 65,
                BearishConflictLevel.NONE,
                true, 58, -4.0
        );
        EntryQualityResult r = engine.analyze(in, false);
        assertEquals(PutEntryState.PUT_NOW, r.putEntryState());
    }

    private static EntryAnalysisInput baseLongInput(DailySwingRegime regime) {
        return new EntryAnalysisInput(
                regime, 80, 72, 75, "MID",
                70, 3.0, 8.0, 1.4,
                15, 20, 30, 25,
                BearishConflictLevel.NONE,
                false, 65, 4.0
        );
    }

    private static EntryAnalysisInput copy(EntryAnalysisInput in, double distEma20, int persist, int rs) {
        return new EntryAnalysisInput(
                in.regime(), in.trendScore(), persist, rs, in.maturity(),
                in.continuationProbability(), distEma20, in.distanceFromEma50Pct(), in.volumeExpansion(),
                in.persistenceDecay(), in.distributionScore(), in.breakdownStrength(), in.reclaimFailure(),
                in.bearishConflict(), in.belowEma50(), in.historicalWinRate(), in.historicalAvgReturn()
        );
    }
}
