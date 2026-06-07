package com.tradingbot.swing.scanner;

import com.tradingbot.swing.daily.trend.DailySwingRegime;
import com.tradingbot.swing.discovery.DailyDiscoveryDirection;
import com.tradingbot.swing.intelligence.BearishConflictLevel;
import com.tradingbot.swing.validation.SwingValidationFeedbackService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class EntryIntelligenceEngine {

    private final SwingValidationFeedbackService validationFeedback;

    public EntryQualityResult analyze(EntryAnalysisInput in, boolean bullishSide) {
        EntryState longState = bullishSide ? classifyLong(in) : EntryState.AVOID;
        PutEntryState putState = bullishSide ? PutEntryState.NONE : classifyPut(in);

        int trendQuality = trendQualityScore(in, bullishSide);
        int entryQuality = bullishSide
                ? entryQualityForLong(longState, in)
                : entryQualityForPut(putState, in);
        entryQuality = clamp(entryQuality + entryDistanceAdjustments(in));
        int riskQuality = riskQualityScore(in, longState, putState, bullishSide);
        int finalRank = compositeScore(trendQuality, entryQuality, riskQuality);

        return new EntryQualityResult(longState, putState, trendQuality, entryQuality, riskQuality, finalRank);
    }

    private EntryState classifyLong(EntryAnalysisInput in) {
        DailySwingRegime r = in.regime();
        if (r == DailySwingRegime.PARABOLIC) {
            return EntryState.AVOID;
        }
        if (in.bearishConflict() == BearishConflictLevel.HIGH
                || DailyDiscoveryDirection.isBearishRegime(r.name())) {
            return EntryState.AVOID;
        }

        double d20 = in.distanceFromEma20Pct();
        int persist = in.persistence();
        int rs = in.rsScore();

        if (d20 >= 20.0) {
            return r == DailySwingRegime.EXTENDED ? EntryState.TAKE_PROFITS : EntryState.WAIT;
        }

        if (r == DailySwingRegime.EXTENDED
                && ("LATE".equals(in.maturity()) || persist < 55)
                && (in.persistenceDecay() > 20 || in.distributionScore() >= 55)) {
            return EntryState.TAKE_PROFITS;
        }

        if (d20 >= 12.0 && r == DailySwingRegime.EXTENDED) {
            return EntryState.TAKE_PROFITS;
        }

        if ((r == DailySwingRegime.HEALTHY_CONTINUATION || r == DailySwingRegime.SECOND_LEG)
                && d20 <= 4.0
                && persist > 70
                && rs > 70
                && in.bearishConflict() == BearishConflictLevel.NONE) {
            return EntryState.BUY_NOW;
        }

        if ((r == DailySwingRegime.HEALTHY_CONTINUATION || r == DailySwingRegime.EXTENDED)
                && d20 > 4.0
                && d20 < 12.0
                && persist >= 55
                && !in.belowEma50()) {
            return EntryState.BUY_PULLBACK;
        }

        if (r == DailySwingRegime.EARLY_TREND
                || persist < 50
                || in.volumeExpansion() < 1.1) {
            return EntryState.WAIT;
        }

        if (persist >= 60 && rs >= 55 && d20 < 12.0) {
            return EntryState.BUY_PULLBACK;
        }

        return EntryState.WAIT;
    }

    private PutEntryState classifyPut(EntryAnalysisInput in) {
        DailySwingRegime r = in.regime();
        if (r == DailySwingRegime.EXHAUSTION && in.rsScore() > 45) {
            return PutEntryState.AVOID;
        }
        if (!DailyDiscoveryDirection.isBearishRegime(r.name())) {
            return PutEntryState.NONE;
        }

        double d20 = in.distanceFromEma20Pct();
        int breakdown = in.breakdownStrength();
        int reclaim = in.reclaimFailure();
        int decay = in.persistenceDecay();

        if (d20 > 12.0 && in.persistence() < 35) {
            return PutEntryState.LATE_SHORT;
        }

        if (r == DailySwingRegime.FAILED_TREND
                && in.belowEma50()
                && d20 > 6.0
                && breakdown >= 55) {
            return PutEntryState.WAIT_FOR_BOUNCE;
        }

        if ((r == DailySwingRegime.ROLL_OVER || r == DailySwingRegime.FAILED_TREND)
                && breakdown > 70
                && reclaim > 60
                && decay > 50
                && d20 <= 10.0) {
            return PutEntryState.PUT_NOW;
        }

        if (r == DailySwingRegime.ROLL_OVER || r == DailySwingRegime.LATE_STAGE_FAILURE) {
            return breakdown >= 60 ? PutEntryState.PUT_NOW : PutEntryState.WAIT_FOR_BOUNCE;
        }

        if (r == DailySwingRegime.DISTRIBUTION) {
            return PutEntryState.PUT_NOW;
        }

        return PutEntryState.WAIT_FOR_BOUNCE;
    }

    private int trendQualityScore(EntryAnalysisInput in, boolean bullish) {
        int base = (int) Math.round(
                in.trendScore() * 0.35
                        + in.rsScore() * 0.25
                        + in.persistence() * 0.20
                        + Math.min(100, in.historicalWinRate()) * 0.20
        );
        if (!bullish) {
            base = (int) Math.round(
                    in.breakdownStrength() * 0.35
                            + in.reclaimFailure() * 0.30
                            + in.persistenceDecay() * 0.20
                            + Math.min(100, in.historicalWinRate()) * 0.15
            );
        } else {
            double mult = validationFeedback.confidenceMultiplier(in.regime().name());
            base = clamp((int) Math.round(base * mult));
        }
        return clamp(base);
    }

    private int entryQualityForLong(EntryState state, EntryAnalysisInput in) {
        int base = switch (state) {
            case BUY_NOW -> clamp(88 + bonusProximity(in.distanceFromEma20Pct(), 4.0));
            case BUY_PULLBACK -> clamp(72 - (int) (in.distanceFromEma20Pct() * 2));
            case WAIT -> clamp(45 + in.persistence() / 4);
            case TAKE_PROFITS -> clamp(25);
            case AVOID -> 15;
        };
        return base;
    }

    private int entryQualityForPut(PutEntryState state, EntryAnalysisInput in) {
        return switch (state) {
            case PUT_NOW -> clamp(85 + in.breakdownStrength() / 10);
            case WAIT_FOR_BOUNCE -> clamp(58);
            case LATE_SHORT -> clamp(22);
            case AVOID, NONE -> 10;
        };
    }

    /** Phase 227.1D — distance / decay penalties applied to entry quality. */
    static int entryDistanceAdjustments(EntryAnalysisInput in) {
        return ema20Adjustment(in.distanceFromEma20Pct())
                + ema50Adjustment(in.distanceFromEma50Pct())
                + persistenceDecayAdjustment(in.persistenceDecay());
    }

    private static int ema20Adjustment(double d20) {
        if (d20 < 4) {
            return 15;
        }
        if (d20 < 8) {
            return 5;
        }
        if (d20 < 12) {
            return 0;
        }
        if (d20 < 20) {
            return -15;
        }
        return -30;
    }

    private static int ema50Adjustment(double d50) {
        if (d50 < 10) {
            return 10;
        }
        if (d50 < 20) {
            return 0;
        }
        if (d50 < 30) {
            return -10;
        }
        return -20;
    }

    private static int persistenceDecayAdjustment(int decay) {
        if (decay > 40) {
            return -20;
        }
        if (decay > 20) {
            return -10;
        }
        return 0;
    }

    private int riskQualityScore(EntryAnalysisInput in, EntryState longState, PutEntryState putState, boolean bullish) {
        int risk = 70;
        if ("LATE".equals(in.maturity())) {
            risk -= 25;
        }
        if (in.distributionScore() >= 60) {
            risk -= 20;
        }
        if (in.bearishConflict() == BearishConflictLevel.HIGH) {
            risk -= 30;
        } else if (in.bearishConflict() == BearishConflictLevel.LOW) {
            risk -= 10;
        }
        if (bullish) {
            if (longState == EntryState.BUY_NOW && in.distanceFromEma20Pct() <= 3) {
                risk += 15;
            }
            if (longState == EntryState.TAKE_PROFITS || longState == EntryState.AVOID) {
                risk -= 25;
            }
            if (in.distanceFromEma20Pct() >= 20) {
                risk -= 20;
            }
        } else {
            if (putState == PutEntryState.PUT_NOW && in.breakdownStrength() >= 70) {
                risk += 12;
            }
            if (putState == PutEntryState.LATE_SHORT) {
                risk -= 30;
            }
        }
        return clamp(risk);
    }

    public static String riskLevel(int riskQualityScore) {
        if (riskQualityScore >= 75) {
            return "LOW";
        }
        if (riskQualityScore >= 50) {
            return "MEDIUM";
        }
        return "HIGH";
    }

    /** Phase 227.2E — balanced entry + trend composite. */
    private static int compositeScore(int trend, int entry, int risk) {
        return clamp((int) Math.round(entry * 0.40 + trend * 0.40 + risk * 0.20));
    }

    private static int bonusProximity(double distance, double threshold) {
        if (distance <= threshold / 2) {
            return 8;
        }
        return 0;
    }

    private static int clamp(int v) {
        return Math.max(0, Math.min(100, v));
    }
}
