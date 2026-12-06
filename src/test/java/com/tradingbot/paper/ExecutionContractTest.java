package com.tradingbot.paper;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExecutionContractTest {

    @Test
    void paperProfileIsNotPaperExecution() {
        assertEquals("PAPER", ExecutionContract.brokerProfile(false));
        assertEquals("LIVE", ExecutionContract.brokerProfile(true));
        assertEquals("Execution mode is OFF", ExecutionContract.executionBlockReason(
                PaperExecutionMode.OFF, true, null, false, false));
        assertFalse(ExecutionContract.paperSafetyEligible(true, false, true));
    }

    @Test
    void disconnectedBrokerDoesNotSupportTheLiveMarkStatement() {
        assertFalse(ExecutionContract.liveIbkrMarksAvailable(false, false));
        assertFalse(ExecutionContract.liveIbkrMarksStatementSupported(true, false, false));
        assertFalse(ExecutionContract.liveIbkrMarksStatementSupported(false, true, true));
        assertTrue(ExecutionContract.liveIbkrMarksStatementSupported(true, true, true));
        assertEquals("IBKR disconnected", ExecutionContract.executionBlockReason(
                PaperExecutionMode.PAPER_RESEARCH, true, null, false, false));
    }

    @Test
    void simulatedModeDoesNotClaimAnIbkrOrder() {
        assertNull(ExecutionContract.executionBlockReason(
                PaperExecutionMode.PAPER_RESEARCH, true, null, true, false));
        assertTrue(ExecutionContract.paperSafetyEligible(true, true, true));
        assertFalse(ExecutionContract.paperSafetyEligible(false, true, true));
    }
}
