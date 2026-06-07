package com.tradingbot.paper;

import com.tradingbot.models.PaperExecutionRecord;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PositionLifecycleMapperTest {

    @Test
    void simulatedOpen_mapsSimulatedAndFilled() {
        PaperExecutionRecord r = PaperExecutionRecord.builder()
                .symbol("AAPL")
                .executionMode(PaperExecutionMode.PAPER_RESEARCH)
                .status(PaperExecutionStatus.OPEN)
                .simulatedFill(true)
                .orderType("SIM_LIMIT")
                .fillPrice(new java.math.BigDecimal("324.27"))
                .build();

        assertEquals(ExecutionSource.SIMULATED, PositionLifecycleMapper.resolveExecutionSource(r));
        assertEquals(OrderLifecycleStatus.FILLED, PositionLifecycleMapper.resolveOrderStatus(r));
    }

    @Test
    void ibkrPaperSubmitted_mapsIbkrPaperAndSubmitted() {
        PaperExecutionRecord r = PaperExecutionRecord.builder()
                .symbol("TEAM")
                .executionMode(PaperExecutionMode.PAPER_RESEARCH)
                .status(PaperExecutionStatus.SUBMITTED)
                .ibkrOrderId(42)
                .simulatedFill(false)
                .build();

        assertEquals(ExecutionSource.IBKR_PAPER, PositionLifecycleMapper.resolveExecutionSource(r));
        assertEquals(OrderLifecycleStatus.SUBMITTED, PositionLifecycleMapper.resolveOrderStatus(r));
    }

    @Test
    void rejected_mapsRejected() {
        PaperExecutionRecord r = PaperExecutionRecord.builder()
                .status(PaperExecutionStatus.REJECTED)
                .build();

        assertEquals(OrderLifecycleStatus.REJECTED, PositionLifecycleMapper.resolveOrderStatus(r));
    }
}
