package com.tradingbot.swing.validation;

import com.tradingbot.swing.scanner.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
@Service
@RequiredArgsConstructor
public class SwingPredictionCaptureService {

    private static final Pattern RANGE = Pattern.compile("([0-9]+(?:\\.[0-9]+)?)-([0-9]+(?:\\.[0-9]+)?)");
    private static final Pattern PCT = Pattern.compile("([0-9]+(?:\\.[0-9]+)?)");

    private final SwingPredictionRegistryRepository repository;

    @Transactional
    public int captureFromScan(List<DailySwingOpportunity> opportunities) {
        LocalDate today = LocalDate.now();
        int saved = 0;
        for (DailySwingOpportunity o : opportunities) {
            EntryState longState = o.longEntryState();
            if (longState == EntryState.BUY_NOW || longState == EntryState.BUY_PULLBACK) {
                saved += saveIfNew(o, today, "LONG", longState.name(), o.longTradePlan(),
                        o.dailyLongGrade().label(), o.longEntryGrade().label());
            }
            PutEntryState putState = o.putEntryState();
            if (putState == PutEntryState.PUT_NOW || putState == PutEntryState.WAIT_FOR_BOUNCE) {
                saved += saveIfNew(o, today, "SHORT", putState.name(), o.putTradePlan(),
                        o.dailyShortGrade().label(), o.putEntryGrade().label());
            }
        }
        if (saved > 0) {
            log.info("Swing prediction registry: captured {} new rows for {}", saved, today);
        }
        return saved;
    }

    private int saveIfNew(
            DailySwingOpportunity o,
            LocalDate today,
            String side,
            String action,
            SwingTradePlan plan,
            String trendGrade,
            String entryGrade
    ) {
        if (repository.findBySymbolAndPredictionDateAndSideAndOperationalAction(
                o.symbol(), today, side, action).isPresent()) {
            return 0;
        }
        if (plan == null || plan.currentPrice() <= 0) {
            return 0;
        }
        MoveBounds move = parseExpectedMove(plan.expectedMove());
        int holdDays = parseHoldDays(plan.expectedHold(), o.historicalHoldDays());
        BigDecimal entry = resolveEntryPrice(plan);

        SwingPredictionRegistry row = SwingPredictionRegistry.builder()
                .symbol(o.symbol())
                .predictionDate(today)
                .generatedAt(Instant.now())
                .side(side)
                .currentPrice(bd(plan.currentPrice()))
                .idealEntry(plan.idealEntryRange())
                .aggressiveEntry(plan.aggressiveEntry())
                .stopPrice(plan.riskStopPrice() != null ? bd(plan.riskStopPrice()) : null)
                .targetPrice(plan.profitTargetPrice() != null ? bd(plan.profitTargetPrice()) : null)
                .entryPrice(entry)
                .expectedMoveMin(bd(move.min()))
                .expectedMoveMax(bd(move.max()))
                .expectedHoldDays(holdDays)
                .riskReward(plan.riskReward())
                .regime(o.dailyRegime())
                .trendGrade(trendGrade)
                .entryGrade(entryGrade)
                .operationalAction(action)
                .entryQuality(o.entryQualityScore())
                .trendQuality(o.trendQualityScore())
                .riskQuality(o.riskQualityScore())
                .scannerRank(o.finalRankScore())
                .outcomeStatus(SwingPredictionOutcomeStatus.OPEN)
                .targetHit(false)
                .stopHit(false)
                .build();
        repository.save(row);
        return 1;
    }

    static BigDecimal resolveEntryPrice(SwingTradePlan plan) {
        if ("Current".equalsIgnoreCase(plan.aggressiveEntry())) {
            return bd(plan.currentPrice());
        }
        Double mid = midpoint(plan.idealEntryRange());
        if (mid != null) {
            return bd(mid);
        }
        return bd(plan.currentPrice());
    }

    static Double midpoint(String range) {
        if (range == null || range.isBlank() || "—".equals(range)) {
            return null;
        }
        Matcher m = RANGE.matcher(range.replace(",", ""));
        if (m.find()) {
            double low = Double.parseDouble(m.group(1));
            double high = Double.parseDouble(m.group(2));
            return (low + high) / 2.0;
        }
        return null;
    }

    static MoveBounds parseExpectedMove(String move) {
        if (move == null || move.isBlank() || "—".equals(move)) {
            return new MoveBounds(0, 0);
        }
        Matcher m = PCT.matcher(move.replace("%", ""));
        double first = 0;
        double second = 0;
        if (m.find()) {
            first = Double.parseDouble(m.group(1));
        }
        if (m.find()) {
            second = Double.parseDouble(m.group(1));
        }
        double min = Math.min(Math.abs(first), Math.abs(second));
        double max = Math.max(Math.abs(first), Math.abs(second));
        if (move.contains("-") && !move.contains(" to ")) {
            return new MoveBounds(min, max);
        }
        return new MoveBounds(min > 0 ? min : max, max > 0 ? max : min);
    }

    static int parseHoldDays(String hold, double historicalHoldDays) {
        if (hold == null || hold.isBlank() || "—".equals(hold)) {
            return (int) Math.round(Math.max(5, historicalHoldDays));
        }
        Matcher m = PCT.matcher(hold);
        int low = 20;
        int high = 25;
        if (m.find()) {
            low = (int) Math.round(Double.parseDouble(m.group(1)));
        }
        if (m.find()) {
            high = (int) Math.round(Double.parseDouble(m.group(1)));
        }
        return (low + high) / 2;
    }

    private static BigDecimal bd(double v) {
        return BigDecimal.valueOf(v).setScale(4, RoundingMode.HALF_UP);
    }

    record MoveBounds(double min, double max) {
    }
}
