package com.tradingbot.paper;

import com.tradingbot.config.PaperExecutionProperties;
import com.tradingbot.models.PaperExecutionRecord;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PaperExecutionPolicyServiceTest {

    @Test
    void ibkrPaperOnly_rejectsSimulatedOpen() {
        PaperExecutionProperties props = new PaperExecutionProperties();
        props.getResearch().setEnabled(true);
        props.setSimulatedFillsOnly(false);
        PaperExecutionPolicyService policy = new PaperExecutionPolicyService(props);

        PaperExecutionRecord simulated = PaperExecutionRecord.builder()
                .symbol("AAPL")
                .simulatedFill(true)
                .status(PaperExecutionStatus.OPEN)
                .build();

        assertFalse(policy.isEligibleOpenPosition(simulated));
        assertTrue(policy.isIbkrPaperOnly());
        assertEquals("IBKR_PAPER_EXECUTION", policy.executionModeLabel());
    }

    @Test
    void simulationMode_blocksAutoExecutionLabel() {
        PaperExecutionProperties props = new PaperExecutionProperties();
        props.getResearch().setEnabled(true);
        props.setSimulatedFillsOnly(true);
        PaperExecutionPolicyService policy = new PaperExecutionPolicyService(props);

        assertTrue(policy.isSimulatedModeActive());
        assertEquals("SIMULATION_MODE", policy.executionModeLabel());
    }
}
