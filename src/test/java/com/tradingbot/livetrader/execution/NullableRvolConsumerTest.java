package com.tradingbot.livetrader.execution;

import com.tradingbot.bearishassist.BearishBiasEngine;
import com.tradingbot.bearishassist.PutAssistEvaluator;
import com.tradingbot.decisiontrace.DecisionNarrativeBuilder;
import com.tradingbot.decisiontrace.DecisionTraceType;
import com.tradingbot.decisiontrace.EntryReasoningSnapshot;
import com.tradingbot.decisiontrace.SuppressionReasoningSnapshot;
import com.tradingbot.entry.EntryQualityEngine;
import com.tradingbot.entry.EntryQualityState;
import com.tradingbot.execution.paperintelligence.entry.AdaptiveLimitEntryEngine;
import com.tradingbot.execution.paperintelligence.fills.PaperFillSimulationEngine;
import com.tradingbot.execution.paperintelligence.telemetry.PaperExecutionTelemetryService;
import com.tradingbot.livetrader.LiveTraderDtos.RankedOpportunityDto;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NullableRvolConsumerTest {

    @Test
    void paperFillTreatsMissingAsUnknownAndZeroAsLow() {
        assertEquals(1.0, PaperFillSimulationEngine.spreadFactor(null));
        assertEquals(0.0, PaperFillSimulationEngine.extraSlippage(null));
        assertEquals(1.8, PaperFillSimulationEngine.spreadFactor(0.0));
        assertEquals(0.002, PaperFillSimulationEngine.extraSlippage(0.0));
        assertEquals(1.0, PaperFillSimulationEngine.spreadFactor(2.0));
        assertFalse(PaperFillSimulationEngine.measuredBelow(null, 1.2));
        assertTrue(PaperFillSimulationEngine.measuredBelow(0.0, 1.2));
    }

    @Test
    void limitPlanDoesNotRewardOrPenalizeMissingRvol() {
        AdaptiveLimitEntryEngine engine = new AdaptiveLimitEntryEngine();
        var missing = engine.plan(row(null), null, 100);
        var zero = engine.plan(row(0.0), null, 100);
        var hot = engine.plan(row(2.5), null, 100);
        assertEquals(missing.fillProbability(), zero.fillProbability() + 0);
        assertTrue(hot.fillProbability() > missing.fillProbability());
        assertTrue(zero.slippageRisk() > missing.slippageRisk());
        assertTrue(hot.limitPrice().doubleValue() > missing.limitPrice().doubleValue());
    }

    @Test
    void telemetryKeepsNullAndZeroDistinct() {
        assertNull(PaperExecutionTelemetryService.rvolColumn(null));
        assertEquals(0, PaperExecutionTelemetryService.rvolColumn(0.0).signum());
        assertEquals("2.500", PaperExecutionTelemetryService.rvolColumn(2.5).toPlainString());
    }

    @Test
    void entryQualityDoesNotQualifyMissingRvol() {
        EntryQualityEngine engine = new EntryQualityEngine();
        var missing = engine.evaluate(null, 82, 125, 70, null, 0, 40, 10, "TREND_UP", "CONFIRMED", "CONFIRMED", null);
        var zero = engine.evaluate(null, 82, 125, 70, 0.0, 0, 40, 10, "TREND_UP", "CONFIRMED", "CONFIRMED", null);
        var hot = engine.evaluate(null, 82, 125, 70, 2.5, 0, 40, 10, "TREND_UP", "CONFIRMED", "CONFIRMED", null);
        assertFalse(missing.autoExecutionAllowed());
        assertEquals(EntryQualityState.WEAK_STRUCTURE, missing.state());
        assertFalse(zero.autoExecutionAllowed());
        assertEquals(EntryQualityState.LOW_PARTICIPATION, zero.state());
        assertTrue(hot.autoExecutionAllowed());
        assertEquals(EntryQualityState.IDEAL, hot.state());
    }

    @Test
    void putAssistAndBiasDoNotTreatMissingAsALowMeasurement() {
        assertEquals("RVOL unavailable for put assist", PutAssistEvaluator.rvolBlock(null, 1.2));
        assertEquals("RVOL too low for put assist", PutAssistEvaluator.rvolBlock(0.0, 1.2));
        assertNull(PutAssistEvaluator.rvolBlock(2.0, 1.2));
        BearishBiasEngine bias = new BearishBiasEngine();
        int missing = bias.score(null, 40, 40, 20, -8, 60, true, null, "FAIL", "DECELERATING", null);
        int zero = bias.score(null, 40, 40, 20, -8, 60, true, 0.0, "FAIL", "DECELERATING", null);
        assertTrue(missing > zero);
    }

    @Test
    void narrativesRenderUnavailableInsteadOfZero() {
        DecisionNarrativeBuilder builder = new DecisionNarrativeBuilder();
        String entry = builder.entryNarrative(new EntryReasoningSnapshot(
                Instant.EPOCH, "SPY", "TREND_UP", "UP", "PERSISTING", "EARLY",
                60, 70, 40, 2, "UP", null, "ABOVE", "UP", "SECTOR", "BROAD",
                0, "HIGH", "AUTO", null, null, "RTH", 10, 10, 10, List.of("live"), 60, 70, ""));
        String rejected = builder.suppressionNarrative(new SuppressionReasoningSnapshot(
                Instant.EPOCH, "SPY", "TREND_UP", DecisionTraceType.REJECTION, "REJECTED", "QUALITY",
                "UP", "EARLY", "PERSISTING", 60, 70, 40, null, 0, true, false, null, null, null, ""));
        assertTrue(entry.contains("RVOL unavailable"));
        assertTrue(rejected.contains("RVOL=unavailable"));
    }

    private static RankedOpportunityDto row(Double rvol) {
        return new RankedOpportunityDto(
                "SPY", "BREAKOUT", "WATCH", "GREEN", "", "CONFIRMED",
                70, 0, 50, 50, 40, 80, List.of(), "—", "LOW", false, false, 0,
                "HIGH", "PERSISTING", "FLAT", rvol, "—", "—", "—", "LAST_COMPLETED_BAR",
                0, true, 0, null, null, 100.0, "LAST_COMPLETED_BAR", "2026-12-04T15:10:00-05:00", "OK",
                com.tradingbot.scanner.contract.ScannerVersions.RANKING_ALGORITHM,
                com.tradingbot.scanner.contract.ScannerVersions.RANKED_CONTRACT);
    }
}
