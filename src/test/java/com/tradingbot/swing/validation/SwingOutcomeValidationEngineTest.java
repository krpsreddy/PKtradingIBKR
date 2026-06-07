package com.tradingbot.swing.validation;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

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
}
