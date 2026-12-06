package com.tradingbot.scanner.session;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Same-time RVOL: cumulative volume of completed 5-minute regular-session slots
 * versus the same slots on earlier sessions. A display label is never parsed.
 */
public final class SameTimeRvolCalculator {

    public static final int MIN_PRIOR_SESSIONS = 5;
    public static final int MAX_PRIOR_SESSIONS = 20;

    public static final String AVAILABLE = "AVAILABLE";
    public static final String INSUFFICIENT_HISTORY = "INSUFFICIENT_HISTORY";
    public static final String MISSING_INTERVALS = "MISSING_INTERVALS";
    public static final String NO_SESSION = "NO_SESSION";
    public static final String UNAVAILABLE = "UNAVAILABLE";

    private SameTimeRvolCalculator() {
    }

    public static RvolResult calculate(List<ScannerBar> bars, ZonedDateTime now) {
        if (bars == null || bars.isEmpty()) {
            return new RvolResult(null, NO_SESSION);
        }
        LocalDate session = evaluationSession(now);
        List<LocalTime> expected = completedSlots(session, now);
        if (expected.isEmpty()) {
            return new RvolResult(null, NO_SESSION);
        }
        Map<LocalDate, Map<LocalTime, Long>> bySession = index(bars);
        Map<LocalTime, Long> current = bySession.get(session);
        if (current == null || current.isEmpty()) {
            return new RvolResult(null, NO_SESSION);
        }
        if (missingSlot(current, expected)) {
            return new RvolResult(null, MISSING_INTERVALS);
        }
        Long currentVolume = cumulative(current, expected);
        if (currentVolume == null) {
            return new RvolResult(null, UNAVAILABLE);
        }

        List<Long> priors = new ArrayList<>();
        LocalDate cursor = session;
        for (int i = 0; i < MAX_PRIOR_SESSIONS && priors.size() < MAX_PRIOR_SESSIONS; i++) {
            cursor = UsEquityCalendar.previousTradingDay(cursor);
            Map<LocalTime, Long> prior = bySession.get(cursor);
            if (prior == null || missingSlot(prior, expected)) {
                continue;
            }
            Long priorVolume = cumulative(prior, expected);
            if (priorVolume == null || priorVolume <= 0) {
                continue;
            }
            priors.add(priorVolume);
        }
        if (priors.size() < MIN_PRIOR_SESSIONS) {
            return new RvolResult(null, INSUFFICIENT_HISTORY);
        }
        double baseline = priors.stream().mapToLong(Long::longValue).average().orElse(0);
        if (baseline <= 0) {
            return new RvolResult(null, UNAVAILABLE);
        }
        return new RvolResult(currentVolume / baseline, AVAILABLE);
    }

    private static LocalDate evaluationSession(ZonedDateTime now) {
        ZonedDateTime et = UsEquityCalendar.toEastern(now);
        if (UsEquityCalendar.isSessionOpen(et)) {
            return et.toLocalDate();
        }
        return UsEquityCalendar.mostRecentCompletedSession(et);
    }

    static List<LocalTime> completedSlots(LocalDate session, ZonedDateTime now) {
        ZonedDateTime et = UsEquityCalendar.toEastern(now);
        LocalTime end;
        if (UsEquityCalendar.isSessionOpen(et) && et.toLocalDate().equals(session)) {
            end = et.toLocalTime();
        } else {
            end = UsEquityCalendar.sessionClose(session);
        }
        List<LocalTime> slots = new ArrayList<>();
        LocalTime cursor = UsEquityCalendar.OPEN;
        while (cursor.plusMinutes(5).compareTo(end) <= 0 && cursor.isBefore(UsEquityCalendar.sessionClose(session))) {
            slots.add(cursor);
            cursor = cursor.plusMinutes(5);
        }
        return slots;
    }

    private static Map<LocalDate, Map<LocalTime, Long>> index(List<ScannerBar> bars) {
        Map<LocalDate, Map<LocalTime, Long>> out = new TreeMap<>();
        for (ScannerBar bar : bars) {
            if (bar.openTime() == null) {
                continue;
            }
            LocalDate date = bar.openTime().toLocalDate();
            LocalTime open = bar.openTime().toLocalTime().withSecond(0).withNano(0);
            if (!UsEquityCalendar.isRegularHoursBar(date, open)) {
                continue;
            }
            out.computeIfAbsent(date, ignored -> new LinkedHashMap<>()).put(open, bar.volume());
        }
        return out;
    }

    private static boolean missingSlot(Map<LocalTime, Long> volumes, List<LocalTime> expected) {
        for (LocalTime slot : expected) {
            if (!volumes.containsKey(slot)) {
                return true;
            }
        }
        return false;
    }

    /** Null when any expected slot has a null volume. Zero is a measured zero. */
    private static Long cumulative(Map<LocalTime, Long> volumes, List<LocalTime> expected) {
        long total = 0;
        for (LocalTime slot : expected) {
            Long volume = volumes.get(slot);
            if (volume == null) {
                return null;
            }
            total += volume;
        }
        return total;
    }

    public record RvolResult(Double rvol, String status) {
    }
}
