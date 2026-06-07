package com.tradingbot.swing.scanner;

import com.tradingbot.swing.daily.trend.DailySwingRegime;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Component
public class EntryZoneEngine {

    private final ExpectedMoveEngine expectedMoveEngine;

    public EntryZoneEngine(ExpectedMoveEngine expectedMoveEngine) {
        this.expectedMoveEngine = expectedMoveEngine;
    }

    public SwingTradePlan plan(EntryZoneInput in) {
        double price = bd(in.currentPrice());
        double ema20 = bd(in.ema20());
        double ema50 = bd(in.ema50());
        double atr = bd(in.atr());
        if (price <= 0) {
            return SwingTradePlan.empty();
        }

        ExpectedMoveEngine.ExpectedMoveResult move = expectedMoveEngine.compute(
                in.regime(),
                in.historicalAvgReturnPct(),
                in.historicalWinRate(),
                in.atrPct(),
                in.historicalHoldDays()
        );

        return switch (in.entryState()) {
            case BUY_NOW -> buyNow(price, ema20, atr, move, in);
            case BUY_PULLBACK -> buyPullback(price, ema20, ema50, atr, move, in);
            case WAIT -> waitZone(price, ema20, atr, move, in);
            case TAKE_PROFITS -> takeProfits(price, move, in);
            case AVOID -> avoidPlan(price, move);
            default -> minimalPlan(price, move, in.entryState());
        };
    }

    private SwingTradePlan buyNow(
            double price, double ema20, double atr,
            ExpectedMoveEngine.ExpectedMoveResult move, EntryZoneInput in
    ) {
        double idealLow = Math.min(price, Math.max(ema20, price - atr * 0.5));
        double idealHigh = price;
        double stop = ema20 > 0 ? ema20 - atr : price - atr * 1.5;
        double target = price * (1.0 + move.moveHighPct() / 100.0);
        String rr = riskReward(idealHigh, stop, target);

        return new SwingTradePlan(
                round2(price),
                formatRange(idealLow, idealHigh),
                "Current",
                "EMA20 − 1 ATR",
                round2(stop),
                formatPrice(target),
                round2(target),
                move.expectedHold(),
                move.expectedMove(),
                rr,
                null,
                null,
                null
        );
    }

    private SwingTradePlan buyPullback(
            double price, double ema20, double ema50, double atr,
            ExpectedMoveEngine.ExpectedMoveResult move, EntryZoneInput in
    ) {
        double zoneLow = ema20 - atr;
        double zoneHigh = ema20 + atr * 0.35;
        double idealLow = Math.min(zoneLow, zoneHigh);
        double idealHigh = Math.max(zoneLow, zoneHigh);
        double stop = ema50 > 0 ? ema50 - atr * 0.25 : price - atr * 2;
        double target = price * (1.0 + Math.max(move.moveHighPct(), in.historicalAvgReturnPct()) / 100.0);
        double entryMid = (idealLow + idealHigh) / 2.0;
        String rr = riskReward(entryMid, stop, target);

        return new SwingTradePlan(
                round2(price),
                formatRange(idealLow, idealHigh),
                "Current",
                "EMA50",
                round2(stop),
                formatPrice(target),
                round2(target),
                move.expectedHold(),
                move.expectedMove(),
                rr,
                "EMA20 ± 1 ATR (" + formatRange(zoneLow, zoneHigh) + ")",
                null,
                null
        );
    }

    private SwingTradePlan waitZone(
            double price, double ema20, double atr,
            ExpectedMoveEngine.ExpectedMoveResult move, EntryZoneInput in
    ) {
        double pullLow = ema20 > 0 ? ema20 - atr : price * (1.0 - in.distanceFromEma20Pct() / 100.0);
        double pullHigh = ema20 > 0 ? ema20 + atr * 0.25 : price * 0.98;
        String reason = String.format(
                "Extended %.0f%% beyond preferred continuation zone — wait for pullback toward EMA20.",
                in.distanceFromEma20Pct()
        );

        return new SwingTradePlan(
                round2(price),
                formatRange(pullLow, pullHigh),
                "—",
                "—",
                null,
                "—",
                null,
                move.expectedHold(),
                move.expectedMove(),
                "—",
                formatRange(pullLow, pullHigh),
                reason,
                null
        );
    }

    private SwingTradePlan takeProfits(double price, ExpectedMoveEngine.ExpectedMoveResult move, EntryZoneInput in) {
        String reason = String.format(
                "Regime %s — continuation %.0f%%, historical return %.1f%%.",
                in.regime().name().replace('_', ' '),
                in.historicalWinRate(),
                in.historicalAvgReturnPct()
        );
        return new SwingTradePlan(
                round2(price),
                "—",
                "—",
                "Tighten below recent swing low",
                null,
                "—",
                null,
                move.expectedHold(),
                move.expectedMove(),
                "—",
                null,
                reason,
                "Scale Out · Reduce Risk · Tighten Stops"
        );
    }

    private SwingTradePlan avoidPlan(double price, ExpectedMoveEngine.ExpectedMoveResult move) {
        return new SwingTradePlan(
                round2(price), "—", "—", "—", null, "—", null,
                move.expectedHold(), move.expectedMove(), "—",
                null, "Avoid new exposure — regime not actionable.", null
        );
    }

    private SwingTradePlan minimalPlan(double price, ExpectedMoveEngine.ExpectedMoveResult move, EntryState state) {
        return new SwingTradePlan(
                round2(price), "—", "—", "—", null, "—", null,
                move.expectedHold(), move.expectedMove(), "—",
                null, state.displayLabel(), null
        );
    }

    static String riskReward(double entry, double stop, double target) {
        if (entry <= stop || target <= entry) {
            return "—";
        }
        double risk = entry - stop;
        double reward = target - entry;
        if (risk <= 0) {
            return "—";
        }
        return String.format("%.1f:1", reward / risk);
    }

    static String riskRewardShort(double entry, double stop, double target) {
        if (stop <= entry || target >= entry) {
            return "—";
        }
        double risk = stop - entry;
        double reward = entry - target;
        if (risk <= 0) {
            return "—";
        }
        return String.format("%.1f:1", reward / risk);
    }

    static double bd(BigDecimal v) {
        return v != null ? v.doubleValue() : 0;
    }

    static double round2(double v) {
        return BigDecimal.valueOf(v).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }

    static String formatPrice(double v) {
        if (v >= 200) {
            return String.format("%.0f", v);
        }
        return String.format("%.2f", v);
    }

    static String formatRange(double low, double high) {
        return formatPrice(low) + "-" + formatPrice(high);
    }
}
