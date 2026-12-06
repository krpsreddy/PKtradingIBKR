package com.tradingbot.swing.validation;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SwingOutcomeValidationEngineTest {

    @Test
    void targetHitIsSuccess() {
        assertEquals(
                SwingPredictionOutcomeStatus.SUCCESS,
                SwingOutcomeValidationEngine.classify(5.0, 8.0, true, false, 10, 20, 10));
    }

    @Test
    void stopHitIsFailure() {
        assertEquals(
                SwingPredictionOutcomeStatus.FAILURE,
                SwingOutcomeValidationEngine.classify(2.0, 8.0, false, true, 5, 20, 5));
    }

    @Test
    void positiveWithoutTargetAfterHoldIsPartial() {
        assertEquals(
                SwingPredictionOutcomeStatus.PARTIAL_SUCCESS,
                SwingOutcomeValidationEngine.classify(3.0, 8.0, false, false, 25, 20, 30));
    }

    @Test
    void negativeAfterWindowIsFailure() {
        assertEquals(
                SwingPredictionOutcomeStatus.FAILURE,
                SwingOutcomeValidationEngine.classify(-4.0, 8.0, false, false, 45, 20, 45));
    }

    @Test
    void longAndShortUseTheSameClassifierOnDirectionalReturn() {
        double longGain = SwingOutcomeValidationEngine.directionalReturn("LONG", 100, 110);
        double shortGain = SwingOutcomeValidationEngine.directionalReturn("SHORT", 100, 90);
        double longLoss = SwingOutcomeValidationEngine.directionalReturn("LONG", 100, 90);
        double shortLoss = SwingOutcomeValidationEngine.directionalReturn("SHORT", 100, 110);

        assertTrue(longGain > 0);
        assertTrue(shortGain > 0);
        assertEquals(longGain, shortGain, 0.0001);
        assertTrue(longLoss < 0);
        assertTrue(shortLoss < 0);
        assertEquals(
                SwingPredictionOutcomeStatus.SUCCESS,
                SwingOutcomeValidationEngine.classify(longGain, 8.0, false, false, 3, 20, 5));
        assertEquals(
                SwingPredictionOutcomeStatus.SUCCESS,
                SwingOutcomeValidationEngine.classify(shortGain, 8.0, false, false, 3, 20, 5));
        assertEquals(
                SwingPredictionOutcomeStatus.OPEN,
                SwingOutcomeValidationEngine.classify(longLoss, 8.0, false, false, 3, 20, 5));
        assertEquals(
                SwingPredictionOutcomeStatus.OPEN,
                SwingOutcomeValidationEngine.classify(shortLoss, 8.0, false, false, 3, 20, 5));
    }
}
