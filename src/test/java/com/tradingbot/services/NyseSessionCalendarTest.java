package com.tradingbot.services;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class NyseSessionCalendarTest {

    final NyseSessionCalendar cal = new NyseSessionCalendar();

    static LocalDate d(String s) {
        return LocalDate.parse(s);
    }

    static ZonedDateTime et(String iso) {
        return java.time.LocalDateTime.parse(iso).atZone(ZoneId.of("America/New_York"));
    }

    @Test
    void holidays2026_areClosed() {
        for (String h : new String[]{"2026-01-01", "2026-01-19", "2026-02-16", "2026-04-03", "2026-05-25", "2026-06-19",
                "2026-07-03", "2026-09-07", "2026-11-26", "2026-12-25"}) {
            assertFalse(cal.isTradingDay(d(h)), h);
            assertNull(cal.closeTime(d(h)), h);
        }
    }

    @Test
    void holidays2027_areClosed() {
        for (String h : new String[]{"2027-01-01", "2027-01-18", "2027-02-15", "2027-03-26", "2027-05-31", "2027-06-18",
                "2027-07-05", "2027-09-06", "2027-11-25", "2027-12-24"}) {
            assertFalse(cal.isTradingDay(d(h)), h);
        }
    }

    @Test
    void earlyCloses_are1300() {
        assertEquals(LocalTime.of(13, 0), cal.closeTime(d("2026-11-27")));
        assertEquals(LocalTime.of(13, 0), cal.closeTime(d("2026-12-24")));
        assertEquals(LocalTime.of(13, 0), cal.closeTime(d("2027-11-26")));
        assertEquals(LocalTime.of(13, 0), cal.closeTime(d("2025-12-24")));
        assertTrue(cal.isEarlyClose(d("2026-11-27")));
    }

    @Test
    void normalDay_closes1600_weekendsClosed() {
        assertEquals(LocalTime.of(16, 0), cal.closeTime(d("2026-12-04")));
        assertEquals(LocalTime.of(16, 0), cal.closeTime(d("2026-12-23")));
        assertFalse(cal.isTradingDay(d("2026-12-05")));
        assertFalse(cal.isTradingDay(d("2026-12-06")));
        assertNull(cal.closeTime(d("2026-12-05")));
    }

    @Test
    void regularSessionBar_earlyCloseAndHoliday() {
        assertTrue(cal.isRegularSessionBarOpen(et("2026-11-27T12:55")));
        assertFalse(cal.isRegularSessionBarOpen(et("2026-11-27T13:00")));
        assertTrue(cal.isRegularSessionBarOpen(et("2026-12-04T15:55")));
        assertFalse(cal.isRegularSessionBarOpen(et("2026-12-04T16:00")));
        assertFalse(cal.isRegularSessionBarOpen(et("2026-12-04T09:25")));
        assertFalse(cal.isRegularSessionBarOpen(et("2026-12-25T10:00")));      // holiday
        assertFalse(cal.isRegularSessionBarOpen(et("2026-12-05T10:00")));      // Saturday
        assertTrue(cal.isRegularSessionBarOpen(et("2026-12-24T09:30")));
        assertFalse(cal.isRegularSessionBarOpen(et("2026-12-24T14:00")));
    }

    @Test
    void sessionInProgress() {
        assertTrue(cal.isSessionInProgress(et("2026-12-07T09:30")));
        assertFalse(cal.isSessionInProgress(et("2026-12-07T09:29")));
        assertFalse(cal.isSessionInProgress(et("2026-12-07T16:00")));
        assertTrue(cal.isSessionInProgress(et("2026-11-27T12:59")));
        assertFalse(cal.isSessionInProgress(et("2026-11-27T13:00")));
        assertFalse(cal.isSessionInProgress(et("2026-11-26T11:00")));           // Thanksgiving
    }

    @Test
    void lastCompletedSession_acrossHolidaysWeekendsAndEarlyCloses() {
        assertEquals(d("2026-12-04"), cal.lastCompletedSession(et("2026-12-04T19:40")));
        assertEquals(d("2026-12-03"), cal.lastCompletedSession(et("2026-12-04T10:00")));   // in session
        assertEquals(d("2026-12-03"), cal.lastCompletedSession(et("2026-12-04T08:00")));   // pre-market
        assertEquals(d("2026-12-04"), cal.lastCompletedSession(et("2026-12-07T09:38")));   // Monday morning
        assertEquals(d("2026-12-04"), cal.lastCompletedSession(et("2026-12-05T12:00")));   // Saturday
        assertEquals(d("2026-11-25"), cal.lastCompletedSession(et("2026-11-26T12:00")));   // Thanksgiving
        assertEquals(d("2026-11-25"), cal.lastCompletedSession(et("2026-11-27T09:40")));   // half day, before close
        assertEquals(d("2026-11-27"), cal.lastCompletedSession(et("2026-11-27T13:00")));   // right at the early close
        assertEquals(d("2026-12-24"), cal.lastCompletedSession(et("2026-12-25T10:00")));   // Christmas
        assertEquals(d("2026-12-24"), cal.lastCompletedSession(et("2026-12-28T09:38")));
        assertEquals(d("2027-01-15"), cal.lastCompletedSession(et("2027-01-18T10:00")));   // MLK Monday
        assertEquals(d("2027-03-25"), cal.lastCompletedSession(et("2027-03-26T10:00")));   // Good Friday
    }

    @Test
    void previousTradingDay_skipsHolidayWeekends() {
        assertEquals(d("2027-01-15"), cal.previousTradingDay(d("2027-01-19")));
        assertEquals(d("2026-12-24"), cal.previousTradingDay(d("2026-12-28")));
        assertEquals(d("2026-07-02"), cal.previousTradingDay(d("2026-07-06")));
    }

    @Test
    void ownerList_2025through2028_matchesTheSingleDateSet() {
        Set<LocalDate> holidays = new HashSet<>();
        add(holidays, 2025, "01-01", "01-09", "01-20", "02-17", "04-18", "05-26", "06-19", "07-04", "09-01", "11-27", "12-25");
        add(holidays, 2026, "01-01", "01-19", "02-16", "04-03", "05-25", "06-19", "07-03", "09-07", "11-26", "12-25");
        add(holidays, 2027, "01-01", "01-18", "02-15", "03-26", "05-31", "06-18", "07-05", "09-06", "11-25", "12-24");
        add(holidays, 2028, "01-17", "02-21", "04-14", "05-29", "06-19", "07-04", "09-04", "11-23", "12-25");
        Set<LocalDate> early = new HashSet<>();
        add(early, 2025, "07-03", "11-28", "12-24");
        add(early, 2026, "11-27", "12-24");
        add(early, 2027, "11-26");
        add(early, 2028, "07-03", "11-24");

        assertEquals(holidays, NyseSessionCalendar.holidayDates());
        assertEquals(early, NyseSessionCalendar.earlyCloseDates());
        assertFalse(NyseSessionCalendar.isHolidayDate(d("2028-01-01")), "Jan 1 2028 is Saturday: no observed holiday");
        assertTrue(NyseSessionCalendar.isHolidayDate(d("2027-12-24")));
        assertFalse(NyseSessionCalendar.isEarlyCloseDate(d("2027-12-24")), "Christmas Eve 2027 is a full close");
        assertEquals(LocalTime.of(13, 0), cal.closeTime(d("2028-07-03")));
        assertEquals(LocalTime.of(13, 0), cal.closeTime(d("2028-11-24")));
        assertTrue(holidays.stream().noneMatch(early::contains));
    }

    private static void add(Set<LocalDate> into, int year, String... md) {
        for (String s : md) {
            into.add(LocalDate.parse(year + "-" + s));
        }
    }

    @Test
    void coverage() {
        assertTrue(cal.isCovered(d("2026-12-04")));
        assertFalse(cal.isCovered(d("2029-01-02")));
        assertTrue(cal.isTradingDay(d("2029-01-02")));      // outside the table only weekends are closed
    }
}