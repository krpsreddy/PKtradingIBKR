package com.tradingbot.livetrader.execution;

import com.tradingbot.scanner.rvol.SameTimeRvol;
import com.tradingbot.symbol.SymbolContext;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ExecutionQualityEngineTest {

    private final ExecutionQualityEngine engine = new ExecutionQualityEngine();

    @Test
    void missingZeroAndValidRvolStayDistinct() {
        assertEquals(0, ExecutionQualityEngine.rvolPoints(null));
        assertEquals(0, ExecutionQualityEngine.rvolPoints(0.0));
        assertEquals(3, ExecutionQualityEngine.rvolPoints(1.0));
        assertEquals(8, ExecutionQualityEngine.rvolPoints(1.5));
        assertEquals(12, ExecutionQualityEngine.rvolPoints(2.5));

        assertEquals(ExecutionQuality.HIGH, quality(null));
        assertEquals(ExecutionQuality.HIGH, quality(0.0));
        assertEquals(ExecutionQuality.INSTITUTIONAL, quality(2.5));
    }

    @Test
    void missingContextDoesNotAdoptAnXLabel() {
        assertNull(LiveTraderOpportunityEnricher.rvolForRanking(null));
        SymbolContext ctx = new SymbolContext("AAA");
        ctx.setRelativeVolume(2.5);
        ctx.setRvolStatus(SameTimeRvol.INSUFFICIENT_HISTORY);
        assertNull(LiveTraderOpportunityEnricher.rvolForRanking(ctx));
        ctx.setRvolStatus(SameTimeRvol.OK);
        assertEquals(2.5, LiveTraderOpportunityEnricher.rvolForRanking(ctx));
        ctx.setRelativeVolume(0.0);
        assertEquals(0.0, LiveTraderOpportunityEnricher.rvolForRanking(ctx));
    }

    private ExecutionQuality quality(Double rvol) {
        return engine.evaluate(80, 112, 66, rvol, 0, 0, 60, 0, "TREND_UP", "CONFIRMED");
    }
}
