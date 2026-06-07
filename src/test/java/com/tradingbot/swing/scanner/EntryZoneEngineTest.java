package com.tradingbot.swing.scanner;

import com.tradingbot.swing.daily.trend.DailySwingRegime;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EntryZoneEngineTest {

    private final EntryZoneEngine engine = new EntryZoneEngine(new ExpectedMoveEngine());

    @Test
    void buyNowHasIdealRangeAndRiskReward() {
        SwingTradePlan plan = engine.plan(new EntryZoneInput(
                BigDecimal.valueOf(188),
                BigDecimal.valueOf(182),
                BigDecimal.valueOf(175),
                BigDecimal.valueOf(5),
                2.6,
                DailySwingRegime.SECOND_LEG,
                EntryState.BUY_NOW,
                78, 82, 74, 96,
                3.2,
                4.2, 25, 72
        ));
        assertEquals("Current", plan.aggressiveEntry());
        assertNotNull(plan.idealEntryRange());
        assertTrue(plan.idealEntryRange().contains("-"));
        assertNotNull(plan.riskStopPrice());
        assertNotNull(plan.riskReward());
    }

    @Test
    void waitShowsPullbackBeforeTarget() {
        SwingTradePlan plan = engine.plan(new EntryZoneInput(
                BigDecimal.valueOf(42),
                BigDecimal.valueOf(36),
                BigDecimal.valueOf(34),
                BigDecimal.valueOf(2.5),
                6.0,
                DailySwingRegime.EXTENDED,
                EntryState.WAIT,
                55, 70, 60, 45,
                17.0,
                8.0, 20, 55
        ));
        assertNotNull(plan.pullbackZone());
        assertEquals("—", plan.profitTarget());
        assertTrue(plan.zoneReason().contains("Extended"));
    }

    @Test
    void takeProfitsHasSuggestedAction() {
        SwingTradePlan plan = engine.plan(new EntryZoneInput(
                BigDecimal.valueOf(85),
                BigDecimal.valueOf(70),
                BigDecimal.valueOf(65),
                BigDecimal.valueOf(6),
                7.0,
                DailySwingRegime.PARABOLIC,
                EntryState.TAKE_PROFITS,
                40, 50, 35, 30,
                22.0,
                -49.0, 12, 8
        ));
        assertTrue(plan.suggestedAction().contains("Scale Out"));
    }
}
