package com.tradingbot.services;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Scanner calendar is a delegate. Dates are asserted against NyseSessionCalendar only. */
class MarketCalendarTest {

    private static final ZoneId NY = SessionCalendar.MARKET_ZONE;

    @Test
    void everyDate_2025through2028_delegatesToTheSharedCalendar() {
        LocalDate d = LocalDate.of(2025, 1, 1);
        LocalDate end = LocalDate.of(2028, 12, 31);
        while (!d.isAfter(end)) {
            assertEquals(NyseSessionCalendar.isEarlyCloseDate(d), MarketCalendar.isEarlyClose(d), d.toString());
            assertEquals(NyseSessionCalendar.isTradingDayDate(d), MarketCalendar.isTradingDay(d), d.toString());
            LocalTime close = NyseSessionCalendar.closeOf(d);
            int bars = close == null ? 0 : (int) (Duration.between(MarketCalendar.RTH_OPEN, close).toMinutes() / 5);
            assertEquals(bars, MarketCalendar.sessionBars(d), d.toString());
            assertEquals(NyseSessionCalendar.closeOf(d), MarketCalendar.closeTime(d), d.toString());
            d = d.plusDays(1);
        }
    }

    @Test
    void earlyClosesMissingFromTheOldScannerList_are42BarSessions() {
        assertEquals(42, MarketCalendar.sessionBars(LocalDate.of(2028, 7, 3)));
        assertEquals(42, MarketCalendar.sessionBars(LocalDate.of(2028, 11, 24)));
        assertTrue(MarketCalendar.isEarlyClose(LocalDate.of(2028, 7, 3)));
        assertTrue(MarketCalendar.isEarlyClose(LocalDate.of(2028, 11, 24)));
        assertEquals(0, MarketCalendar.sessionBars(LocalDate.of(2027, 12, 24)));
        assertFalse(MarketCalendar.isEarlyClose(LocalDate.of(2027, 12, 24)));
        assertFalse(MarketCalendar.isTradingDay(LocalDate.of(2025, 1, 9)));
        assertEquals(78, MarketCalendar.sessionBars(LocalDate.of(2026, 12, 4)));
    }

    @Test
    void slotAndRegularSession_followTheSharedClose_inAmericaNewYork() {
        assertEquals(0, MarketCalendar.slotOf(ZonedDateTime.of(2026, 12, 4, 9, 30, 0, 0, NY)));
        assertEquals(77, MarketCalendar.slotOf(ZonedDateTime.of(2026, 12, 4, 15, 55, 0, 0, NY)));
        assertEquals(-1, MarketCalendar.slotOf(ZonedDateTime.of(2026, 11, 27, 13, 0, 0, 0, NY)));
        assertEquals(41, MarketCalendar.slotOf(ZonedDateTime.of(2028, 7, 3, 12, 55, 0, 0, NY)));
        assertEquals(-1, MarketCalendar.slotOf(ZonedDateTime.of(2028, 7, 3, 13, 0, 0, 0, NY)));
        assertFalse(MarketCalendar.isRegularSessionBarOpen(ZonedDateTime.of(2026, 12, 25, 10, 0, 0, 0, NY)));
        ZonedDateTime tokyo = ZonedDateTime.of(2026, 12, 4, 15, 55, 0, 0, NY).withZoneSameInstant(ZoneId.of("Asia/Tokyo"));
        assertEquals(77, MarketCalendar.slotOf(tokyo));
    }
}
