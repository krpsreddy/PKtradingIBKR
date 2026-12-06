package com.tradingbot.scanner.regime;

import com.tradingbot.bearishassist.BearishLifecycleEngine;
import com.tradingbot.scanner.rvol.RvolDataFailureGuard;
import com.tradingbot.scanner.rvol.RvolResolutionService;
import com.tradingbot.intelligence.live.LiveSymbolScanState;
import com.tradingbot.intelligence.live.RealtimeRegimeEngine;
import com.tradingbot.intelligence.snapshot.IntelligenceScoringEngine;
import com.tradingbot.intelligence.snapshot.IntelligenceSignalContext;
import com.tradingbot.intelligence.snapshot.dto.IntelligenceSnapshotDtos.ScannerOpportunityDto;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PenaltyImpactAuditTest {

    @Test
    void penalties_reduce_effective_bullish_and_flag_false_negative() {
        RegimeDecisionAuditEngine engine =
                new RegimeDecisionAuditEngine(
                        new IntelligenceScoringEngine(),
                        new BearishLifecycleEngine(),
                        new RvolDataFailureGuard(),
                        org.mockito.Mockito.mock(RvolResolutionService.class));
        RegimeDecisionAuditStore store = new RegimeDecisionAuditStore();
        RegimeDecisionAuditService service = new RegimeDecisionAuditService(
                engine, store, null, org.mockito.Mockito.mock(com.tradingbot.scanner.validation.FalseNegativeValidationService.class));

        IntelligenceScoringEngine.Scores scores = new IntelligenceScoringEngine.Scores(
                65, 55, 95, 70, 50, 45, 25, 80, 60);
        IntelligenceScoringEngine.TriggerResult trigger = new IntelligenceScoringEngine.TriggerResult(
                "INSTITUTIONAL_PERSISTENCE", "PERSISTENT_TREND", "MICRO_COMPRESSION_BREAKOUT",
                "ADD_ON_COMPRESSION_BREAKOUT", 88, "COMPRESS", true, "breakout", "valid", true);
        IntelligenceSignalContext ctx = new IntelligenceSignalContext(
                "id", "MRVL", "2026-06-01", System.currentTimeMillis(), 0,
                "TRENDING_BULL", "LIVE", 0.0, 0.5, 0.5, 0.5, false, 1_000_000.0, 100.0, 5, 0);
        RealtimeRegimeEngine.LiveRegimeEvaluation eval = new RealtimeRegimeEngine.LiveRegimeEvaluation(
                ctx, scores, trigger, "COMPRESSION_RELEASE", "PERSISTENT_TREND", 10,
                List.of("compression"), "—");

        ScannerOpportunityDto dto = new ScannerOpportunityDto(
                "MRVL", "COMPRESSION_RELEASE", "ADD", "GREEN", "badge",
                46, 80, 60, 52, 40, 30, 47, "—", "LOW",
                List.of("live"), "RTH_OPEN", "0.0x",
                55, "EARLY_WEAKNESS", "WARNING", "HEALTHY", false, null, null, null);

        LiveSymbolScanState state = new LiveSymbolScanState();
        state.update("2026-06-01", 46, 80, 60, 0);

        service.record("MRVL", null, eval, dto, state, 15, 1);

        RegimeDecisionSnapshot snap = store.latest("MRVL");
        assertTrue(snap.getRawBullishScore() >= 90);
        assertTrue(snap.getTotalPenalty() >= 25);
        assertTrue(snap.getEffectiveBullishScore() < snap.getRawBullishScore());

        var falseNeg = service.falseNegatives();
        assertEquals(1, falseNeg.size());
        assertEquals("MRVL", falseNeg.get(0).symbol());

        var report = service.penaltyImpact();
        assertEquals(1, report.symbols().size());
        assertTrue(report.symbols().get(0).totalPenalty() > 0);
    }
}
