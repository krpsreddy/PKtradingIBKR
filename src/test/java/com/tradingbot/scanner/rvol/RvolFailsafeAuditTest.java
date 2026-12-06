package com.tradingbot.scanner.rvol;

import com.tradingbot.bearishassist.BearishLifecycleEngine;
import com.tradingbot.intelligence.live.LiveSymbolScanState;
import com.tradingbot.intelligence.live.RealtimeRegimeEngine;
import com.tradingbot.intelligence.snapshot.IntelligenceScoringEngine;
import com.tradingbot.intelligence.snapshot.IntelligenceSignalContext;
import com.tradingbot.intelligence.snapshot.dto.IntelligenceSnapshotDtos.ScannerOpportunityDto;
import com.tradingbot.scanner.regime.RegimeDecisionAuditEngine;
import com.tradingbot.scanner.regime.RegimeDecisionSnapshot;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RvolFailsafeAuditTest {

    @Test
    void failsafe_suppresses_rvol_penalty_when_data_failure_active() {
        RvolDataFailureGuard guard = new RvolDataFailureGuard();
        guard.update(new RvolHealthAuditDtos.RvolUniverseSummary(
                10, 9, 9, 1, 90, 10, 90));

        RvolResolutionService rvolRes = Mockito.mock(RvolResolutionService.class);
        Mockito.when(rvolRes.resolveFromLabel(Mockito.any(), Mockito.any())).thenReturn(0.0);
        RegimeDecisionAuditEngine engine = new RegimeDecisionAuditEngine(
                new IntelligenceScoringEngine(), new BearishLifecycleEngine(), guard, rvolRes);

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
                46, 80, 60, 65, 40, 30, 47, "—", "LOW",
                List.of("live"), "RTH_OPEN", "0.0x",
                55, "EARLY_WEAKNESS", "WARNING", "HEALTHY", false, null, null, null);
        LiveSymbolScanState state = new LiveSymbolScanState();
        state.update("2026-06-01", 46, 80, 60, 0);

        assertTrue(guard.isFailsafeActive(), "failsafe should be active for 90% zero RVOL universe");

        RegimeDecisionSnapshot snap = engine.analyze("MRVL", null, eval, dto, state, 1, 1, null);

        assertEquals(0.0, snap.getRvol(), 0.01);
        assertEquals(0, snap.getRvolPenalty());
        assertTrue(snap.isBypassRvolPenalty(), "rvol=" + snap.getRvol() + " failsafe=" + guard.isFailsafeActive());
        assertTrue(snap.getPenaltyReasons().stream()
                .anyMatch(p -> p.contains("RVOL penalty bypassed")));
        assertEquals(30, snap.getTotalPenalty());
    }
}
