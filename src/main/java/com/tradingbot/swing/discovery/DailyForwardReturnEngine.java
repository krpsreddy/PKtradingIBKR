package com.tradingbot.swing.discovery;

import com.tradingbot.swing.daily.DailyCandle;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class DailyForwardReturnEngine {

    public static final int DEFAULT_HOLD_DAYS = 18;

    public Map<LocalDate, BigDecimal> closeByDate(List<DailyCandle> candles) {
        return candles.stream()
                .collect(Collectors.toMap(DailyCandle::getDate, DailyCandle::getClose, (a, b) -> b));
    }

    public ForwardOutcome forwardOutcome(List<DailyCandle> candles, LocalDate asOf, int holdDays) {
        List<DailyCandle> sorted = candles.stream()
                .sorted(Comparator.comparing(DailyCandle::getDate))
                .toList();
        Map<LocalDate, BigDecimal> closes = closeByDate(sorted);
        BigDecimal entry = closes.get(asOf);
        if (entry == null || entry.compareTo(BigDecimal.ZERO) <= 0) {
            return ForwardOutcome.none();
        }
        List<LocalDate> futureDates = sorted.stream()
                .map(DailyCandle::getDate)
                .filter(d -> d.isAfter(asOf))
                .sorted()
                .limit(holdDays)
                .toList();
        if (futureDates.isEmpty()) {
            return ForwardOutcome.none();
        }
        LocalDate exitDate = futureDates.get(futureDates.size() - 1);
        BigDecimal exit = closes.get(exitDate);
        if (exit == null) {
            return ForwardOutcome.none();
        }
        BigDecimal ret = exit.subtract(entry).divide(entry, 6, RoundingMode.HALF_UP);
        int actualDays = (int) java.time.temporal.ChronoUnit.DAYS.between(asOf, exitDate);
        return new ForwardOutcome(ret, actualDays, true);
    }

    public record ForwardOutcome(BigDecimal returnPct, int holdDays, boolean valid) {
        public static ForwardOutcome none() {
            return new ForwardOutcome(BigDecimal.ZERO, 0, false);
        }

        public boolean bullishWin() {
            return valid && returnPct.doubleValue() >= 0.03;
        }

        public boolean bearishWin() {
            return valid && returnPct.doubleValue() <= -0.03;
        }
    }
}
