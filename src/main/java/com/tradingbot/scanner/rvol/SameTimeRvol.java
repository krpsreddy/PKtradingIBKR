package com.tradingbot.scanner.rvol;

import com.tradingbot.services.MarketCalendar;

import java.time.LocalDate;
import java.util.Map;
import java.util.NavigableMap;

/**
 * Same-time relative volume.
 * <p>
 * RVOL(T) = cumulative regular-session volume from the open through completed slot T
 * divided by the mean of that same cumulative volume on earlier trading sessions.
 * A missing slot is not treated as zero. Fewer than {@link #MIN_COMPARABLE_SESSIONS}
 * complete earlier sessions yields null. Future sessions are ignored.
 */
public final class SameTimeRvol {

    public static final int MIN_COMPARABLE_SESSIONS = 5;

    public static final String OK = "OK";
    public static final String NO_SESSION = "NO_SESSION";
    public static final String MISSING_INTERVALS = "MISSING_INTERVALS";
    public static final String INSUFFICIENT_HISTORY = "INSUFFICIENT_HISTORY";

    public record Result(Double rvol, String status, int sessionsUsed, long todayCumulative, long baselineCumulative) {
    }

    private SameTimeRvol() {
    }

    public static Result compute(NavigableMap<LocalDate, long[]> slots, LocalDate session, int completedBars) {
        if (slots == null || session == null || completedBars <= 0 || !MarketCalendar.isTradingDay(session)) {
            return new Result(null, NO_SESSION, 0, 0, 0);
        }
        long[] today = slots.get(session);
        if (today == null || today.length == 0) {
            return new Result(null, NO_SESSION, 0, 0, 0);
        }
        int n = Math.min(completedBars, today.length);
        Long todayCum = cumulative(today, n);
        if (todayCum == null) {
            return new Result(null, MISSING_INTERVALS, 0, 0, 0);
        }
        long sum = 0;
        int count = 0;
        for (Map.Entry<LocalDate, long[]> entry : slots.entrySet()) {
            LocalDate day = entry.getKey();
            if (!day.isBefore(session) || !MarketCalendar.isTradingDay(day)) {
                continue;
            }
            long[] prior = entry.getValue();
            if (prior == null || prior.length < n) {
                continue;
            }
            Long priorCum = cumulative(prior, n);
            if (priorCum == null || priorCum <= 0) {
                continue;
            }
            sum += priorCum;
            count++;
        }
        if (count < MIN_COMPARABLE_SESSIONS) {
            return new Result(null, INSUFFICIENT_HISTORY, count, todayCum, 0);
        }
        long baseline = sum / count;
        if (baseline <= 0) {
            return new Result(null, INSUFFICIENT_HISTORY, count, todayCum, 0);
        }
        return new Result(todayCum / (double) baseline, OK, count, todayCum, baseline);
    }

    /** Sum of the first {@code n} slots, or null when any of those slots is absent. */
    static Long cumulative(long[] slots, int n) {
        long sum = 0;
        for (int i = 0; i < n; i++) {
            if (slots[i] < 0) {
                return null;
            }
            sum += slots[i];
        }
        return sum;
    }
}
