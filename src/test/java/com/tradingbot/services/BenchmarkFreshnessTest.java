package com.tradingbot.services;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Inputs are built the way the repository layer delivers them: DB column = UTC wall clock, and
 * {@code Candle.getOpenTime()} = that instant as local time of the JVM default zone (JpaTimeDelivery). The same
 * assertions must hold when the test JVM runs with -Duser.timezone=UTC, Asia/Tokyo or the default.
 */
class BenchmarkFreshnessTest {

    final SessionCalendar cal = new NyseSessionCalendar();

    private static ZonedDateTime et(String iso) {
        return LocalDateTime.parse(iso).atZone(SessionCalendar.MARKET_ZONE);
    }

    /** Value as delivered by JPA for a raw column value (UTC wall clock), ambient JVM zone. */
    private static LocalDateTime jpa(String columnUtc) {
        return JpaTimeDelivery.fromColumn(columnUtc);
    }

    private String stale(String columnUtc, String nowEt) {
        return BenchmarkFreshness.staleReason(jpa(columnUtc), et(nowEt), cal);
    }

    // ---- after the close
    @Test
    void closedMarket_todayLastBar_isFresh() {
        assertNull(stale("2026-12-04T20:55", "2026-12-04T19:40"));
        assertNull(stale("2026-12-04T20:45", "2026-12-04T19:40"));          // ends 15:50 = 10 min before close
    }

    @Test
    void closedMarket_priorSessionBar_isStale() {
        assertNotNull(stale("2026-12-03T20:55", "2026-12-04T19:40"));
    }

    @Test
    void closedMarket_incompleteSession_isStale() {
        String r = stale("2026-12-04T18:00", "2026-12-04T19:40");           // last bar 13:00 ET: 2h55 short of the close
        assertNotNull(r);
        assertTrue(r.contains("incomplete session"), r);
    }

    @Test
    void sixMonthOldSpy_isStale() {
        assertNotNull(stale("2026-05-29T19:55", "2026-12-04T19:40"));
    }

    @Test
    void weekend_fridayBarIsFresh() {
        assertNull(stale("2026-12-04T20:55", "2026-12-05T12:00"));
        assertNull(stale("2026-12-04T20:55", "2026-12-06T22:00"));
    }

    // ---- in session (the case the original code got wrong: a fresh bar looked 5 h old)
    @Test
    void inSession_winter_freshBar_isFresh() {
        assertNull(stale("2026-12-07T15:20", "2026-12-07T10:35"));           // 10:20 ET open
    }

    @Test
    void inSession_winter_barTwentyMinutesOld_isStale() {
        assertNotNull(stale("2026-12-07T15:20", "2026-12-07T10:45"));
    }

    @Test
    void inSession_summer_freshBar_isFresh() {
        assertNull(stale("2026-10-30T14:20", "2026-10-30T10:35"));          // EDT: 14:20Z = 10:20 ET
        assertNotNull(stale("2026-10-30T14:20", "2026-10-30T10:45"));
    }

    @Test
    void inSession_justClosedLastBar_isFresh() {
        assertNull(stale("2026-12-07T20:50", "2026-12-07T15:58"));
    }

    @Test
    void firstMinutesOfSession_priorSessionClosingBar_isAccepted() {
        assertNull(stale("2026-12-04T20:55", "2026-12-07T09:38"));
        assertNotNull(stale("2026-12-03T20:55", "2026-12-07T09:38"));
        assertNotNull(stale("2026-12-04T19:00", "2026-12-07T09:38"), "prior session ended at 14:05 ET: incomplete");
    }

    // ---- DST boundaries
    @Test
    void springForward_fridayEstBarSeenMondayEdtOpen() {
        assertNull(stale("2026-03-06T20:55", "2026-03-09T09:38"));
    }

    @Test
    void springForward_mondayBars() {
        assertNull(stale("2026-03-09T13:30", "2026-03-09T09:40"));           // 09:30 ET open (EDT)
        assertNull(stale("2026-03-09T14:25", "2026-03-09T10:35"));
        assertNotNull(stale("2026-03-09T14:05", "2026-03-09T10:35"));        // 10:05 ET open: 25 min old
    }

    @Test
    void fallBack_fridayEdtBarSeenMondayEstOpen() {
        assertNull(stale("2026-10-30T19:55", "2026-11-02T09:38"));
    }

    @Test
    void fallBack_mondayEstBars() {
        assertNull(stale("2026-11-02T14:30", "2026-11-02T09:40"));
        assertNull(stale("2026-11-02T20:50", "2026-11-02T15:58"));
        assertNotNull(stale("2026-11-02T14:30", "2026-11-02T10:30"));
    }

    // ---- early closes (2026-11-27 and 2026-12-24 close at 13:00 ET)
    @Test
    void earlyClose_2026_11_27() {
        // Thanksgiving Thursday is closed; Wednesday's bars stay fresh through the holiday and the half-day open
        assertNull(stale("2026-11-25T20:55", "2026-11-26T10:00"));
        assertNull(stale("2026-11-25T20:55", "2026-11-27T09:38"));
        // in session on the half day
        assertNull(stale("2026-11-27T16:50", "2026-11-27T12:00"));           // 11:50 ET open, age 5
        // after the early close: 12:55 bar completes the session...
        assertNull(stale("2026-11-27T17:55", "2026-11-27T14:00"));
        assertNull(stale("2026-11-27T17:55", "2026-11-27T19:40"));
        // ...a bar at 12:00 does not (55 min short of the 13:00 close), and Wednesday's bar is a missing session
        String r = stale("2026-11-27T17:00", "2026-11-27T14:00");
        assertNotNull(r);
        assertTrue(r.contains("13:00 close"), r);
        assertNotNull(stale("2026-11-25T20:55", "2026-11-27T14:00"));
        // right at 13:00 the market is closed, not "in session with a 5-min-old bar"
        assertNull(stale("2026-11-27T17:55", "2026-11-27T13:01"));
    }

    @Test
    void earlyClose_2026_12_24_andChristmasHoliday() {
        assertNull(stale("2026-12-24T17:55", "2026-12-24T13:30"));
        assertNull(stale("2026-12-24T17:55", "2026-12-25T10:00"));           // Christmas: closed
        assertNull(stale("2026-12-24T17:55", "2026-12-28T09:38"));           // Monday open: prior session = Dec 24
        assertNotNull(stale("2026-12-24T17:55", "2026-12-28T10:30"));        // in session, 2 days old
        assertNotNull(stale("2026-12-23T20:55", "2026-12-24T13:30"));
        assertNotNull(stale("2026-12-24T16:00", "2026-12-24T13:30"));        // 11:00 ET open: incomplete
    }

    @Test
    void holidays_neverMakeAFreshFridayLookStale() {
        // MLK Monday 2027-01-18 and the Tuesday open
        assertNull(stale("2027-01-15T20:55", "2027-01-18T10:00"));
        assertNull(stale("2027-01-15T20:55", "2027-01-19T09:38"));
        assertNotNull(stale("2027-01-15T20:55", "2027-01-19T10:30"));
        // Good Friday 2027-03-26: Thursday's bar is current
        assertNull(stale("2027-03-25T20:55", "2027-03-26T10:00"));
        // Juneteenth observed Friday 2027-06-18, Independence Day observed Monday 2027-07-05
        assertNull(stale("2027-06-17T20:55", "2027-06-18T11:00"));
        assertNull(stale("2027-07-02T20:55", "2027-07-05T11:00"));
        // ...but a missing session before a holiday is still stale
        assertNotNull(stale("2027-01-14T20:55", "2027-01-18T10:00"));
    }

    // ---- JVM-zone independence
    @Test
    void jpaPathIsIndependentOfJvmZone_andMatchesRawUtcPath() {
        String[] nows = {"09:31", "09:40", "10:35", "12:00", "13:01", "13:30", "15:58", "16:30", "19:40"};
        String[] days = {"2026-03-06", "2026-03-09", "2026-10-30", "2026-11-02", "2026-11-27", "2026-12-04", "2026-12-24", "2027-01-18"};
        for (String z : CandleTimeTest.JVM_ZONES) {
            ZoneId jvm = ZoneId.of(z);
            for (String day : days) {
                LocalDateTime col = LocalDate.parse(day).atStartOfDay();
                for (int i = 0; i < 288; i++, col = col.plusMinutes(5)) {
                    boolean regular = cal.isRegularSessionBarOpen(
                            col.atZone(java.time.ZoneOffset.UTC).withZoneSameInstant(SessionCalendar.MARKET_ZONE));
                    if (!regular) continue;                                    // only RTH bars matter (see CandleTime limits)
                    LocalDateTime entity = JpaTimeDelivery.fromColumn(col, jvm);
                    for (String now : nows) {
                        ZonedDateTime n = et(day + "T" + now);
                        assertEquals(BenchmarkFreshness.staleReasonFromStorageUtc(col, n, cal),
                                BenchmarkFreshness.staleReason(entity, jvm, n, cal),
                                z + " column " + col + " now " + n);
                    }
                }
            }
        }
    }

    // ---- regression for the reported bug: treating the JPA value as UTC makes a fresh bar look old
    @Test
    void regression_easternValueFedAsUtc_wouldLookStale_butJpaPathIsFresh() {
        LocalDateTime easternValue = JpaTimeDelivery.fromColumn(LocalDateTime.parse("2026-12-07T15:20"), ZoneId.of("America/New_York"));
        ZonedDateTime now = et("2026-12-07T10:35");
        assertNotNull(BenchmarkFreshness.staleReasonFromStorageUtc(easternValue, now, cal),
                "documents the old wrong behaviour: a JPA value mis-read as UTC");
        assertNull(BenchmarkFreshness.staleReason(easternValue, ZoneId.of("America/New_York"), now, cal));
    }

    @Test
    void easternEntryPoint_matches() {
        assertNull(BenchmarkFreshness.staleReasonEastern(LocalDateTime.parse("2026-12-07T10:20"), et("2026-12-07T10:35"), cal));
        assertNotNull(BenchmarkFreshness.staleReasonEastern(LocalDateTime.parse("2026-12-07T10:20"), et("2026-12-07T10:45"), cal));
    }

    @Test
    void closeGap_fifteenMinutesIsComplete_twentyIsIncomplete() {
        assertNull(stale("2026-12-04T20:40", "2026-12-04T19:40"), "15:40 open ends 15:45, gap == 15 is not incomplete");
        String r = stale("2026-12-04T20:35", "2026-12-04T19:40");
        assertNotNull(r);
        assertTrue(r.contains("incomplete session"), r);
        SessionAssessment atBoundary = closed("2026-12-04", LocalTime.of(15, 40));
        assertEquals(SessionStatus.COMPLETE, atBoundary.status());
        assertEquals(List.of(LocalTime.of(15, 45), LocalTime.of(15, 50), LocalTime.of(15, 55)), atBoundary.missingFinalSlots());
        assertFalse(atBoundary.missingSlots().isEmpty(), "COMPLETE must not imply every expected candle exists");
        assertFalse(atBoundary.hasOfficialCloseBar(LocalTime.of(16, 0)));
        assertEquals(SessionStatus.INCOMPLETE, closed("2026-12-04", LocalTime.of(15, 35)).status());
        assertNotEquals(SessionStatus.COMPLETE, closed("2026-12-04", LocalTime.of(15, 35)).status());
    }

    @Test
    void missingLastSlot_isComplete_interiorGap_isPartial_notIncomplete() {
        SessionAssessment tail = closed("2026-12-04", LocalTime.of(15, 50));
        assertEquals(SessionStatus.COMPLETE, tail.status());
        assertEquals(List.of(LocalTime.of(15, 55)), tail.missingSlots());
        assertEquals(List.of(LocalTime.of(15, 55)), tail.missingFinalSlots());
        assertTrue(tail.missingInteriorSlots().isEmpty());
        assertFalse(tail.hasOfficialCloseBar(LocalTime.of(16, 0)));
        SessionAssessment full = closed("2026-12-04", LocalTime.of(15, 55));
        assertEquals(SessionStatus.COMPLETE, full.status());
        assertTrue(full.hasOfficialCloseBar(LocalTime.of(16, 0)));
        assertTrue(full.missingFinalSlots().isEmpty());
        assertTrue(full.missingSlots().isEmpty());
        assertNull(BenchmarkFreshness.staleReasonEastern(LocalDateTime.parse("2026-12-04T15:50"), et("2026-12-04T19:40"), cal));

        List<LocalDateTime> partial = sessionUntil("2026-12-04", LocalTime.of(15, 55));
        partial.remove(LocalDateTime.parse("2026-12-04T11:00"));
        partial.remove(LocalDateTime.parse("2026-12-04T14:15"));
        SessionAssessment p = BenchmarkFreshness.classifyClosedSession(LocalDate.parse("2026-12-04"), partial, cal);
        assertEquals(SessionStatus.PARTIAL, p.status());
        assertEquals(List.of(LocalTime.of(11, 0), LocalTime.of(14, 15)), p.missingInteriorSlots());
        assertTrue(p.hasOfficialCloseBar(LocalTime.of(16, 0)));
        assertTrue(p.usableClosedSession());
        assertNotEquals(SessionStatus.INCOMPLETE, p.status());
        assertNull(BenchmarkFreshness.staleReasonEastern(LocalDateTime.parse("2026-12-04T15:55"), et("2026-12-04T19:40"), cal));

        List<LocalDateTime> truncated = sessionUntil("2026-12-04", LocalTime.of(15, 30));
        truncated.remove(LocalDateTime.parse("2026-12-04T11:00"));
        SessionAssessment inc = BenchmarkFreshness.classifyClosedSession(LocalDate.parse("2026-12-04"), truncated, cal);
        assertEquals(SessionStatus.INCOMPLETE, inc.status());
        assertTrue(inc.missingInteriorSlots().contains(LocalTime.of(11, 0)));
    }

    @Test
    void earlyClose_gapBoundary_andInProgressIsNotComplete() {
        SessionAssessment half = closed("2026-11-27", LocalTime.of(12, 40));
        assertEquals(SessionStatus.COMPLETE, half.status());
        assertFalse(half.hasOfficialCloseBar(LocalTime.of(13, 0)));
        assertTrue(closed("2026-11-27", LocalTime.of(12, 55)).hasOfficialCloseBar(LocalTime.of(13, 0)));
        assertEquals(SessionStatus.INCOMPLETE, closed("2026-11-27", LocalTime.of(12, 35)).status());
        assertEquals(42, sessionUntil("2028-07-03", LocalTime.of(12, 55)).size());
        assertEquals(SessionStatus.COMPLETE, closed("2028-11-24", LocalTime.of(12, 55)).status());

        List<LocalDateTime> morning = sessionUntil("2026-12-07", LocalTime.of(10, 25));
        SessionAssessment live = BenchmarkFreshness.assessEastern(morning, et("2026-12-07T10:35"), cal);
        assertTrue(live.inProgress());
        assertNull(live.status());
        assertNotEquals(SessionStatus.COMPLETE, live.status());

        SessionAssessment opening = BenchmarkFreshness.assessEastern(
                sessionUntil("2026-12-04", LocalTime.of(15, 55)), et("2026-12-07T09:38"), cal);
        assertFalse(opening.inProgress());
        assertEquals(LocalDate.parse("2026-12-04"), opening.sessionDate());
        assertEquals(SessionStatus.COMPLETE, opening.status());
    }

    @Test
    void sessionAlignment_requiresTheSameTradingDate() {
        assertNull(BenchmarkFreshness.sessionAlignmentReason("SPY", LocalDate.parse("2026-12-04"), "QQQ", LocalDate.parse("2026-12-04")));
        assertNull(BenchmarkFreshness.sessionAlignmentReason("AAPL", LocalDate.parse("2026-12-04"), "SPY", null));
        String reason = BenchmarkFreshness.sessionAlignmentReason(
                "AAPL", LocalDate.parse("2026-12-07"), "SPY", LocalDate.parse("2026-12-04"));
        assertNotNull(reason);
        assertTrue(reason.contains("2026-12-07") && reason.contains("2026-12-04"), reason);
    }

    private SessionAssessment closed(String session, LocalTime lastOpen) {
        return BenchmarkFreshness.classifyClosedSession(LocalDate.parse(session), sessionUntil(session, lastOpen), cal);
    }

    private static List<LocalDateTime> sessionUntil(String session, LocalTime lastOpen) {
        List<LocalDateTime> opens = new ArrayList<>();
        LocalDate date = LocalDate.parse(session);
        for (LocalTime t = SessionCalendar.OPEN; !t.isAfter(lastOpen); t = t.plusMinutes(5)) {
            opens.add(date.atTime(t));
        }
        return opens;
    }

    @Test
    void missingBar_isStale() {
        assertNotNull(BenchmarkFreshness.staleReason(null, et("2026-12-07T11:00"), cal));
        assertNotNull(BenchmarkFreshness.staleReasonFromStorageUtc(null, et("2026-12-07T11:00"), cal));
        assertNotNull(BenchmarkFreshness.staleReasonEastern(null, et("2026-12-07T11:00"), cal));
    }
}