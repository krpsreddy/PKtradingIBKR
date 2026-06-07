package com.tradingbot.swing.scanner;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;

import static com.tradingbot.swing.scanner.EntryZoneEngine.*;

@Component
public class PutEntryZoneEngine {

    private final ExpectedMoveEngine expectedMoveEngine;

    public PutEntryZoneEngine(ExpectedMoveEngine expectedMoveEngine) {
        this.expectedMoveEngine = expectedMoveEngine;
    }

    public SwingTradePlan plan(PutEntryZoneInput in) {
        double price = bd(in.currentPrice());
        double ema20 = bd(in.ema20());
        double atr = bd(in.atr());
        if (price <= 0) {
            return SwingTradePlan.empty();
        }

        var move = expectedMoveEngine.compute(
                in.regime(),
                in.historicalAvgReturnPct(),
                in.historicalWinRate(),
                in.atrPct(),
                in.historicalHoldDays()
        );
        String weakness = formatWeakness(move.moveLowPct(), move.moveHighPct(), in.historicalAvgReturnPct());

        return switch (in.entryState()) {
            case PUT_NOW -> putNow(price, ema20, atr, move, weakness, in);
            case WAIT_FOR_BOUNCE -> waitBounce(price, ema20, atr, move, weakness, in);
            case LATE_SHORT -> lateShort(price, move, weakness, in);
            default -> new SwingTradePlan(
                    round2(price), "—", "—", "—", null, "—", null,
                    move.expectedHold(), weakness, "—", null,
                    "Avoid new put exposure.", null
            );
        };
    }

    private SwingTradePlan putNow(
            double price, double ema20, double atr,
            ExpectedMoveEngine.ExpectedMoveResult move, String weakness, PutEntryZoneInput in
    ) {
        double trigger = price - Math.max(atr * 0.5, price * 0.02);
        double stop = price + Math.max(atr, price * 0.03);
        double target = price * (1.0 - move.moveHighPct() / 100.0);
        String rr = riskRewardShort(price, stop, target);

        return new SwingTradePlan(
                round2(price),
                formatRange(trigger, price),
                formatPrice(trigger) + " breakdown",
                formatPrice(stop),
                round2(stop),
                formatPrice(target),
                round2(target),
                move.expectedHold(),
                weakness,
                rr,
                "Breakdown trigger " + formatPrice(trigger),
                null,
                null
        );
    }

    private SwingTradePlan waitBounce(
            double price, double ema20, double atr,
            ExpectedMoveEngine.ExpectedMoveResult move, String weakness, PutEntryZoneInput in
    ) {
        double bounceLow = price + atr * 0.6;
        double bounceHigh = ema20 > price ? ema20 : price + atr * 1.2;
        if (bounceHigh < bounceLow) {
            bounceHigh = bounceLow + atr * 0.4;
        }
        String reason = "Already extended below EMA20 — wait for relief rally into bounce zone.";

        return new SwingTradePlan(
                round2(price),
                formatRange(bounceLow, bounceHigh),
                "Current",
                formatPrice(bounceHigh + atr * 0.5),
                round2(bounceHigh + atr * 0.5),
                "—",
                null,
                move.expectedHold(),
                weakness,
                "—",
                formatRange(bounceLow, bounceHigh),
                reason,
                null
        );
    }

    private SwingTradePlan lateShort(
            double price, ExpectedMoveEngine.ExpectedMoveResult move, String weakness, PutEntryZoneInput in
    ) {
        String reason = String.format(
                "Distance EMA20 %.0f%% — move largely completed. Avoid chasing.",
                Math.abs(in.distanceFromEma20Pct())
        );
        return new SwingTradePlan(
                round2(price), "—", "—", "—", null, "—", null,
                move.expectedHold(), weakness, "—",
                null, reason, "Avoid chasing — late-stage short"
        );
    }

    private static String formatWeakness(double low, double high, double histReturn) {
        double pct = Math.max(low, Math.abs(histReturn) * 0.85);
        double hi = Math.max(high, pct + 2);
        return String.format("-%.0f%% to -%.0f%%", hi, pct);
    }
}
