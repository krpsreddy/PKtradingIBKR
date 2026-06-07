package com.tradingbot.swing.intelligence;

import com.tradingbot.swing.daily.trend.DailySwingRegime;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SwingGradeEngineTest {

    private final SwingGradeEngine engine = new SwingGradeEngine();

    @Test
    void gradesAPlusForStrongHealthyContinuation() {
        var in = inputs(DailySwingRegime.HEALTHY_CONTINUATION, 68, 12, 88, 82, 6, 3, true);
        var r = engine.grade(in);
        assertEquals("A+", r.gradeLabel());
        assertEquals(SwingGrade.SWING_A_PLUS.name(), r.gradeCode());
    }

    @Test
    void parabolicAlwaysAvoid() {
        var in = inputs(DailySwingRegime.PARABOLIC, 8, -49, 70, 50, 8, 2, true);
        var r = engine.grade(in);
        assertEquals("AVOID", r.gradeLabel());
        assertEquals(SwingGrade.AVOID.name(), r.gradeCode());
    }

    @Test
    void bearishPutAPlus() {
        var in = new SwingGradeInputs(
                "MRNA", DailySwingRegime.ROLL_OVER, "ROLL_OVER",
                62, -12, 18, 28, 38, -4, -3, 1.6, "LATE",
                BearishConflictLevel.HIGH, 78, false
        );
        var r = engine.grade(in);
        assertEquals("PUT A+", r.gradeLabel());
    }

    private static SwingGradeInputs inputs(
            DailySwingRegime regime,
            double wr,
            double avgRet,
            int rs,
            int persist,
            double ema50,
            double ema200,
            boolean bullish
    ) {
        return new SwingGradeInputs(
                "TEST", regime, SwingGradeEngine.regimeFamily(regime),
                wr, avgRet, 25, rs, persist, ema50, ema200, 1.7, "MATURE",
                BearishConflictLevel.NONE, 94, bullish
        );
    }
}
