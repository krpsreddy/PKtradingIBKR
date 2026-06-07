package com.tradingbot.swing.portfolio;

import com.tradingbot.swing.scanner.*;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertTrue;

class PositionQualityScorerTest {

    private final PositionQualityScorer scorer = new PositionQualityScorer();

    @Test
    void highQualityLongScoresAboveLowEntryExtended() {
        DailySwingOpportunity nvda = row(88, 96, 70, 74, EntryState.BUY_NOW, EntryGrade.ENTRY_A_PLUS);
        DailySwingOpportunity rklb = row(90, 55, 40, 68, EntryState.WAIT, EntryGrade.ENTRY_C);

        int nvdaScore = scorer.score(nvda, true, java.util.Map.of());
        int rklbScore = scorer.score(rklb, true, java.util.Map.of());

        assertTrue(nvdaScore >= 80);
        assertTrue(nvdaScore > rklbScore);
    }

    private static DailySwingOpportunity row(
            int trend, int entry, int risk, int finalRank,
            EntryState state, EntryGrade grade
    ) {
        SwingTradePlan plan = new SwingTradePlan(
                100, "98-100", "Current", "EMA20", 95.0, "110", 110.0,
                "25d", "+4% to +8%", "2:1", null, null, null
        );
        return new DailySwingOpportunity(
                "TEST", "SECOND_LEG", "", DailyLongGrade.A_PLUS, DailyShortGrade.NONE,
                80, 75, "MID", 70, 8, 25, 70, 80, 50, 50, 30, 55, 25, 20, "", "SEMIS",
                LocalDate.now(), state, grade, PutEntryState.NONE, EntryGrade.ENTRY_D,
                trend, entry, risk, finalRank, 3, 8, "LOW", 8, plan, SwingTradePlan.empty()
        );
    }
}
