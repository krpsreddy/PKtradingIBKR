package com.tradingbot.scanner.validation;

import com.tradingbot.scanner.regime.RegimeDecisionSnapshot;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FalseNegativeValidationTest {

    @Test
    void shouldCapture_whenRawHighAndBearishSelected() {
        RegimeDecisionSnapshot snap = new RegimeDecisionSnapshot();
        snap.setBullishLeader("COMPRESSION_BREAKOUT");
        snap.setFinalRegime("EARLY_WEAKNESS");
        snap.setRawBullishScore(95);
        assertTrue(FalseNegativeValidationService.shouldCapture(snap));
    }

    @Test
    void shouldNotCapture_whenBullishWins() {
        RegimeDecisionSnapshot snap = new RegimeDecisionSnapshot();
        snap.setBullishLeader("COMPRESSION_BREAKOUT");
        snap.setFinalRegime("COMPRESSION_BREAKOUT");
        snap.setRawBullishScore(95);
        assertFalse(FalseNegativeValidationService.shouldCapture(snap));
    }

    @Test
    void classifier_severe_false_negative() {
        assertEquals(FalseNegativeOutcomeClassification.SEVERE_FALSE_NEGATIVE,
                FalseNegativeOutcomeClassifier.classify(11.8));
        assertEquals(FalseNegativeOutcomeClassification.FALSE_NEGATIVE,
                FalseNegativeOutcomeClassifier.classify(6.0));
        assertEquals(FalseNegativeOutcomeClassification.CORRECT_REJECTION,
                FalseNegativeOutcomeClassifier.classify(1.5));
        assertEquals(FalseNegativeOutcomeClassification.NEUTRAL,
                FalseNegativeOutcomeClassifier.classify(3.0));
    }
}
