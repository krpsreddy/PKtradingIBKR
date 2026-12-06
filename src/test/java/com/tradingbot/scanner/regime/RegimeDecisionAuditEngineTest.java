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

class RegimeDecisionAuditEngineTest {

    private final RegimeDecisionAuditEngine engine =
            new RegimeDecisionAuditEngine(
                    new IntelligenceScoringEngine(),
                    new BearishLifecycleEngine(),
                    new RvolDataFailureGuard(),
                    org.mockito.Mockito.mock(RvolResolutionService.class));

    @Test
    void analyze_weakPmAndBearishBias_selectsEarlyWeakness() {
        IntelligenceScoringEngine.Scores scores = new IntelligenceScoringEngine.Scores(
                55, 50, 81, 60, 45, 40, 30, 72, 53);
        IntelligenceScoringEngine.TriggerResult trigger = new IntelligenceScoringEngine.TriggerResult(
                "INSTITUTIONAL_PERSISTENCE", "PERSISTENT_TREND", "MICRO_COMPRESSION_BREAKOUT",
                "ADD_ON_COMPRESSION_BREAKOUT", 78, "COMPRESS", true, "breakout", "valid", true);
        IntelligenceSignalContext ctx = new IntelligenceSignalContext(
                "id", "MRVL", "2026-06-01", System.currentTimeMillis(), 0,
                "TRENDING_BULL", "LIVE", 0.0, 0.5, 0.5, 0.5, false, 1_000_000.0, 100.0, 5, 0);
        RealtimeRegimeEngine.LiveRegimeEvaluation eval = new RealtimeRegimeEngine.LiveRegimeEvaluation(
                ctx, scores, trigger, "COMPRESSION_RELEASE", "PERSISTENT_TREND", 8,
                List.of("compression"), "—");

        ScannerOpportunityDto dto = new ScannerOpportunityDto(
                "MRVL", "COMPRESSION_RELEASE", "ADD", "GREEN", "badge",
                46, 72, 53, 65, 40, 33, 47, "—", "LOW",
                List.of("live"), "RTH_OPEN", "0.0x",
                55, "EARLY_WEAKNESS", "WARNING", "HEALTHY", false, null, null, null);

        LiveSymbolScanState state = new LiveSymbolScanState();
        state.update("2026-06-01", 46, 72, 53, 0);

        RegimeDecisionSnapshot snap = engine.analyze("MRVL", null, eval, dto, state, 15, 1, null);

        assertEquals("EARLY_WEAKNESS", snap.getFinalRegime());
        assertEquals("BEARISH_LIFECYCLE", snap.getWinningEngine());
        assertTrue(snap.getCompressionBreakoutScore() >= 70);
        assertTrue(snap.getEarlyWeaknessScore() >= 70);
        assertTrue(snap.getSummaryReason().contains("EARLY_WEAKNESS"));
        assertTrue(snap.getRawBullishScore() >= snap.getEffectiveBullishScore());
        assertTrue(snap.getTotalPenalty() >= 25);
    }
}
