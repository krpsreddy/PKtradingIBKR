package com.tradingbot.swing.validation;

import com.tradingbot.swing.daily.DailyCandle;
import com.tradingbot.swing.storage.DailyCandleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class SwingOutcomeValidationEngine {

    static final int[] VALIDATION_WINDOWS = {5, 10, 20, 30, 45};

    private final SwingPredictionRegistryRepository registryRepository;
    private final DailyCandleRepository candleRepository;

    @Transactional
    public int validateOpenPredictions() {
        List<SwingPredictionRegistry> open = registryRepository.findByOutcomeStatus(
                SwingPredictionOutcomeStatus.OPEN);
        int closed = 0;
        for (SwingPredictionRegistry row : open) {
            if (validateOne(row)) {
                closed++;
            }
        }
        log.info("Swing outcome validation: {} open processed, {} closed", open.size(), closed);
        return closed;
    }

    boolean validateOne(SwingPredictionRegistry row) {
        if (row.getEntryPrice() == null || row.getPredictionDate() == null) {
            return false;
        }
        LocalDate from = row.getPredictionDate().plusDays(1);
        LocalDate to = LocalDate.now();
        if (from.isAfter(to)) {
            return false;
        }
        List<DailyCandle> candles = candleRepository.findBySymbolAndDateBetweenOrderByDateAsc(
                row.getSymbol(), from, to);
        if (candles.isEmpty()) {
            return false;
        }

        double entry = row.getEntryPrice().doubleValue();
        boolean shortSide = "SHORT".equals(row.getSide());
        double target = row.getTargetPrice() != null ? row.getTargetPrice().doubleValue() : 0;
        double stop = row.getStopPrice() != null ? row.getStopPrice().doubleValue() : 0;
        double moveMin = row.getExpectedMoveMin() != null ? row.getExpectedMoveMin().doubleValue() : 0;
        int holdDays = row.getExpectedHoldDays() != null ? row.getExpectedHoldDays() : 20;

        double mfe = 0;
        double mae = 0;
        boolean targetHit = false;
        boolean stopHit = false;
        Integer daysToTarget = null;
        Integer daysToStop = null;
        int daysHeld = 0;

        LocalDate start = row.getPredictionDate();
        for (DailyCandle c : candles) {
            daysHeld = (int) ChronoUnit.DAYS.between(start, c.getDate());
            double high = c.getHigh().doubleValue();
            double low = c.getLow().doubleValue();
            double close = c.getClose().doubleValue();

            if (shortSide) {
                mfe = Math.max(mfe, pct(entry - low, entry));
                mae = Math.max(mae, pct(high - entry, entry));
                if (target > 0 && low <= target && !targetHit) {
                    targetHit = true;
                    daysToTarget = daysHeld;
                }
                if (stop > 0 && high >= stop && !stopHit) {
                    stopHit = true;
                    daysToStop = daysHeld;
                }
            } else {
                mfe = Math.max(mfe, pct(high - entry, entry));
                mae = Math.max(mae, pct(entry - low, entry));
                if (target > 0 && high >= target && !targetHit) {
                    targetHit = true;
                    daysToTarget = daysHeld;
                }
                if (stop > 0 && low <= stop && !stopHit) {
                    stopHit = true;
                    daysToStop = daysHeld;
                }
            }
        }

        double lastClose = candles.get(candles.size() - 1).getClose().doubleValue();
        double currentReturn = directionalReturn(row.getSide(), entry, lastClose);

        row.setCurrentReturnPct(bd(currentReturn));
        row.setMaxFavorableExcursionPct(bd(mfe));
        row.setMaxAdverseExcursionPct(bd(mae));
        row.setTargetHit(targetHit);
        row.setStopHit(stopHit);
        row.setDaysToTarget(daysToTarget);
        row.setDaysToStop(daysToStop);
        row.setDaysHeld(daysHeld);
        row.setLastValidatedAt(Instant.now());

        int window = pickWindow(daysHeld, holdDays);
        row.setValidationWindowDays(window);

        SwingPredictionOutcomeStatus status = classify(
                currentReturn, moveMin, targetHit, stopHit, daysHeld, holdDays, window);
        row.setOutcomeStatus(status);
        if (status != SwingPredictionOutcomeStatus.OPEN) {
            row.setClosedAt(Instant.now());
            registryRepository.save(row);
            return true;
        }
        registryRepository.save(row);
        return false;
    }

    static SwingPredictionOutcomeStatus classify(
            double currentReturn,
            double expectedMoveMin,
            boolean targetHit,
            boolean stopHit,
            int daysHeld,
            int expectedHoldDays,
            int windowDays
    ) {
        if (stopHit) {
            return SwingPredictionOutcomeStatus.FAILURE;
        }
        if (targetHit || currentReturn >= expectedMoveMin) {
            return SwingPredictionOutcomeStatus.SUCCESS;
        }
        if (currentReturn > 0) {
            if (daysHeld >= expectedHoldDays || windowDays >= 45) {
                return SwingPredictionOutcomeStatus.PARTIAL_SUCCESS;
            }
            return SwingPredictionOutcomeStatus.OPEN;
        }
        if (daysHeld >= expectedHoldDays || windowDays >= 45) {
            return SwingPredictionOutcomeStatus.FAILURE;
        }
        return SwingPredictionOutcomeStatus.OPEN;
    }

    /**
     * Positive when price moved in the predicted direction.
     * LONG uses close minus entry. SHORT uses entry minus close.
     */
    static double directionalReturn(String side, double entry, double lastClose) {
        boolean shortSide = "SHORT".equals(side);
        return shortSide ? pct(entry - lastClose, entry) : pct(lastClose - entry, entry);
    }

    static int pickWindow(int daysHeld, int expectedHold) {
        for (int w : VALIDATION_WINDOWS) {
            if (daysHeld <= w) {
                return w;
            }
        }
        return 45;
    }

    private static double pct(double num, double den) {
        if (den <= 0) {
            return 0;
        }
        return (num / den) * 100.0;
    }

    private static BigDecimal bd(double v) {
        return BigDecimal.valueOf(v).setScale(4, RoundingMode.HALF_UP);
    }
}
