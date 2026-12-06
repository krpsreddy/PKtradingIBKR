package com.tradingbot.services;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Freshness/completeness check for SPY/QQQ benchmark 5-min candles.
 * <p>
 * Returns {@code null} when the latest stored bar is fresh and complete enough, otherwise a short reason.
 * A missing or stale benchmark must surface as MARKET_DATA_UNAVAILABLE, never as "neutral".
 * All market-time arithmetic uses America/New_York explicitly and a {@link SessionCalendar}
 * (weekends, holidays, 13:00 early closes). The JVM zone is read only inside {@link CandleTime#hibernateJvmZone()}
 * and converted to America/New_York before any session math.
 * <p>
 * A closed session is {@link SessionStatus#COMPLETE}, {@link SessionStatus#PARTIAL}, or
 * {@link SessionStatus#INCOMPLETE} ({@link #classifyClosedSession}). PARTIAL stays usable: interior gaps
 * are reported and do not by themselves make the benchmark stale. INCOMPLETE, a missing series, or a stale
 * latest bar is not usable. An in-progress session is not labeled COMPLETE.
 *
 * <h3>Input zones</h3>
 * <ul>
 *   <li>DB column {@code candles.open_time}: UTC wall clock (verified read-only on 2026-12-04).</li>
 *   <li>JPA {@code Candle.getOpenTime()}: Hibernate ({@code jdbc.time_zone=UTC}) returns the instant as a
 *       LocalDateTime in the <b>JVM default zone</b> (see {@link CandleTime}). Use {@link #staleReason(LocalDateTime, ZonedDateTime, SessionCalendar)}.</li>
 *   <li>Already-converted Eastern wall clock: {@link #staleReasonEastern}.</li>
 *   <li>Raw UTC (native SQL, psql, CSV): {@link #staleReasonFromStorageUtc}.</li>
 * </ul>
 */
public final class BenchmarkFreshness {

    public static final ZoneId MARKET_ZONE = SessionCalendar.MARKET_ZONE;
    public static final Duration MAX_INTRADAY_AGE = Duration.ofMinutes(15);
    /** After the close, the newest bar must end no earlier than this long before the session close. */
    public static final Duration MAX_CLOSE_GAP = Duration.ofMinutes(15);

    private BenchmarkFreshness() {
    }

    /** JPA path: {@link CandleTime} undoes the Hibernate JVM zone, then all math is America/New_York. */
    public static String staleReason(LocalDateTime latestOpenJpa, ZonedDateTime now, SessionCalendar calendar) {
        if (latestOpenJpa == null) {
            return "no 5-min bars";
        }
        return core(CandleTime.openEt(latestOpenJpa), now, calendar);
    }

    public static String staleReason(LocalDateTime latestOpenJpa, ZoneId jvmZone, ZonedDateTime now, SessionCalendar calendar) {
        if (latestOpenJpa == null) {
            return "no 5-min bars";
        }
        return core(CandleTime.openEt(latestOpenJpa, jvmZone), now, calendar);
    }

    /** Input is already Eastern wall clock (e.g. candles normalised by {@link CandleTime#toEastern}). */
    public static String staleReasonEastern(LocalDateTime latestOpenEastern, ZonedDateTime now, SessionCalendar calendar) {
        if (latestOpenEastern == null) {
            return "no 5-min bars";
        }
        return core(latestOpenEastern.atZone(MARKET_ZONE), now, calendar);
    }

    /** Raw column value (naive UTC wall clock). */
    public static String staleReasonFromStorageUtc(LocalDateTime latestOpenUtc, ZonedDateTime now, SessionCalendar calendar) {
        if (latestOpenUtc == null) {
            return "no 5-min bars";
        }
        return core(latestOpenUtc.atZone(ZoneOffset.UTC).withZoneSameInstant(MARKET_ZONE), now, calendar);
    }

    private static String core(ZonedDateTime latestEt, ZonedDateTime now, SessionCalendar cal) {
        ZonedDateTime nowEt = now.withZoneSameInstant(MARKET_ZONE);
        LocalDate today = nowEt.toLocalDate();
        if (cal.isSessionInProgress(nowEt)) {
            ZonedDateTime sessionOpen = today.atTime(SessionCalendar.OPEN).atZone(MARKET_ZONE);
            if (nowEt.isBefore(sessionOpen.plus(MAX_INTRADAY_AGE))) {
                // first minutes of the session: the prior session's closing bars are still acceptable
                return latestEt.toLocalDate().equals(today) ? null : completeness(latestEt, cal.previousTradingDay(today), cal);
            }
            Duration age = Duration.between(latestEt.plus(SessionCalendar.BAR), nowEt);
            return age.compareTo(MAX_INTRADAY_AGE) > 0
                    ? "last bar " + latestEt.toLocalDateTime() + " ET is " + age.toMinutes() + " min old (max " + MAX_INTRADAY_AGE.toMinutes() + ")"
                    : null;
        }
        return completeness(latestEt, cal.lastCompletedSession(nowEt), cal);
    }

    /** The newest bar must belong to {@code session} (or later) and, for that session, reach its close. */
    private static String completeness(ZonedDateTime latestEt, LocalDate session, SessionCalendar cal) {
        LocalDate latestDate = latestEt.toLocalDate();
        if (latestDate.isBefore(session)) {
            return "last bar " + latestEt.toLocalDateTime() + " ET is before last session " + session;
        }
        if (latestDate.equals(session)) {
            LocalTime close = cal.closeTime(session);
            if (close != null) {
                ZonedDateTime barEnd = latestEt.plus(SessionCalendar.BAR);
                ZonedDateTime sessionClose = session.atTime(close).atZone(MARKET_ZONE);
                Duration gap = Duration.between(barEnd, sessionClose);
                if (gap.compareTo(MAX_CLOSE_GAP) > 0) {
                    return "last bar " + latestEt.toLocalDateTime() + " ET ends " + gap.toMinutes()
                            + " min before the " + close + " close of " + session + " (incomplete session)";
                }
            }
        }
        return null;
    }

    /**
     * Closed-session verdict for Eastern wall-clock bar opens.
     * During an in-progress session this returns {@link SessionAssessment#inProgress} and does not assign
     * COMPLETE, PARTIAL, or INCOMPLETE, except in the first 15 minutes when the latest bar still belongs to
     * the previous session: that closed session is classified.
     */
    public static SessionAssessment assessEastern(Collection<LocalDateTime> easternOpens, ZonedDateTime now, SessionCalendar cal) {
        ZonedDateTime nowEt = now.withZoneSameInstant(MARKET_ZONE);
        LocalDateTime latest = latestOpen(easternOpens);
        if (cal.isSessionInProgress(nowEt)) {
            ZonedDateTime sessionOpen = nowEt.toLocalDate().atTime(SessionCalendar.OPEN).atZone(MARKET_ZONE);
            boolean openingWindow = nowEt.isBefore(sessionOpen.plus(MAX_INTRADAY_AGE));
            if (!openingWindow || (latest != null && latest.toLocalDate().equals(nowEt.toLocalDate()))) {
                return SessionAssessment.inProgress(nowEt.toLocalDate());
            }
            return classifyClosedSession(cal.previousTradingDay(nowEt.toLocalDate()), easternOpens, cal);
        }
        return classifyClosedSession(cal.lastCompletedSession(nowEt), easternOpens, cal);
    }

    /**
     * COMPLETE when the last bar ends within {@link #MAX_CLOSE_GAP} of the official close (gap equal to 15 minutes
     * is still complete) and every 5-minute slot strictly before that last bar is present.
     * Slots after that last bar are {@link SessionAssessment#missingFinalSlots()}. COMPLETE does not mean they exist.
     * PARTIAL when the close threshold is met but one or more interior slots are missing.
     * INCOMPLETE when the last bar ends more than 15 minutes before the close, whether or not interior slots are missing.
     */
    public static SessionAssessment classifyClosedSession(LocalDate session, Collection<LocalDateTime> easternOpens, SessionCalendar cal) {
        LocalTime close = cal.closeTime(session);
        if (close == null) {
            return new SessionAssessment(session, null, false, List.of(), List.of(), List.of());
        }
        List<LocalTime> expected = expectedOpens(close);
        Set<LocalTime> present = presentOpens(session, easternOpens, cal);
        if (present.isEmpty()) {
            return new SessionAssessment(session, SessionStatus.INCOMPLETE, false, expected, List.of(), expected);
        }
        LocalTime last = present.stream().max(Comparator.naturalOrder()).orElseThrow();
        ZonedDateTime barEnd = session.atTime(last).atZone(MARKET_ZONE).plus(SessionCalendar.BAR);
        ZonedDateTime sessionClose = session.atTime(close).atZone(MARKET_ZONE);
        Duration gap = Duration.between(barEnd, sessionClose);
        List<LocalTime> missing = new ArrayList<>();
        List<LocalTime> interior = new ArrayList<>();
        List<LocalTime> finals = new ArrayList<>();
        for (LocalTime slot : expected) {
            if (present.contains(slot)) {
                continue;
            }
            missing.add(slot);
            if (slot.isBefore(last)) {
                interior.add(slot);
            } else {
                finals.add(slot);
            }
        }
        SessionStatus status;
        if (gap.compareTo(MAX_CLOSE_GAP) > 0) {
            status = SessionStatus.INCOMPLETE;
        } else if (!interior.isEmpty()) {
            status = SessionStatus.PARTIAL;
        } else {
            // Tail slots inside the 15-minute window stay missingFinalSlots. COMPLETE does not mean the session is full.
            status = SessionStatus.COMPLETE;
        }
        return new SessionAssessment(session, status, false, missing, interior, finals);
    }

    /**
     * A stock session and a benchmark session used together must be the same trading date.
     * Returns a reason when both dates are known and differ; null when either side is unknown or they match.
     */
    public static String sessionAlignmentReason(String leftName, LocalDate leftSession, String rightName, LocalDate rightSession) {
        if (leftSession == null || rightSession == null || leftSession.equals(rightSession)) {
            return null;
        }
        return leftName + " session " + leftSession + " is not the same trading date as "
                + rightName + " session " + rightSession;
    }

    private static LocalDateTime latestOpen(Collection<LocalDateTime> easternOpens) {
        LocalDateTime latest = null;
        if (easternOpens == null) {
            return null;
        }
        for (LocalDateTime open : easternOpens) {
            if (open != null && (latest == null || open.isAfter(latest))) {
                latest = open;
            }
        }
        return latest;
    }

    private static List<LocalTime> expectedOpens(LocalTime close) {
        List<LocalTime> expected = new ArrayList<>();
        for (LocalTime t = SessionCalendar.OPEN; t.isBefore(close); t = t.plus(SessionCalendar.BAR)) {
            expected.add(t);
        }
        return List.copyOf(expected);
    }

    private static Set<LocalTime> presentOpens(LocalDate session, Collection<LocalDateTime> easternOpens, SessionCalendar cal) {
        Set<LocalTime> present = new HashSet<>();
        if (easternOpens == null) {
            return present;
        }
        for (LocalDateTime open : easternOpens) {
            if (open == null || !open.toLocalDate().equals(session)) {
                continue;
            }
            ZonedDateTime z = open.atZone(MARKET_ZONE);
            if (!cal.isRegularSessionBarOpen(z) || z.getSecond() != 0 || z.getNano() != 0) {
                continue;
            }
            long minutes = Duration.between(SessionCalendar.OPEN, z.toLocalTime()).toMinutes();
            if (minutes % SessionCalendar.BAR.toMinutes() != 0) {
                continue;
            }
            present.add(z.toLocalTime());
        }
        return present;
    }
}