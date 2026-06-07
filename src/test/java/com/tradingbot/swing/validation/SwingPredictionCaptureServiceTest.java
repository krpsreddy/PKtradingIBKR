package com.tradingbot.swing.validation;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SwingPredictionCaptureServiceTest {

    @Test
    void parsesExpectedMoveRange() {
        var bounds = SwingPredictionCaptureService.parseExpectedMove("+4% to +8%");
        assertEquals(4.0, bounds.min(), 0.01);
        assertEquals(8.0, bounds.max(), 0.01);
    }

    @Test
    void parsesIdealEntryMidpoint() {
        assertEquals(187.0, SwingPredictionCaptureService.midpoint("186-188"), 0.01);
    }
}
