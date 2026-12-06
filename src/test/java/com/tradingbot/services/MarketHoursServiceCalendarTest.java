package com.tradingbot.services;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Scanner session clock uses {@link NyseSessionCalendar}. The same answers must hold when the JVM
 * zone is New York, UTC, or Tokyo, because the inputs are explicit America/New_York instants.
 */
class MarketHoursServiceCalendarTest {

    final MarketHoursService hours = new MarketHoursService(new NyseSessionCalendar());

    @Test
    void lastTradingDay_usesHolidayAndEarlyClose_notWeekdayFourPm() {
        assertEquals(LocalDate.parse("2026-11-25"), hours.lastTradingDay(et("2026-11-27T12:30")));
        assertEquals(LocalDate.parse("2026-11-27"), hours.lastTradingDay(et("2026-11-27T13:00")));
        assertEquals(LocalDate.parse("2026-11-27"), hours.lastTradingDay(et("2026-11-28T11:00")));
        assertEquals(LocalDate.parse("2026-11-27"), hours.lastTradingDay(et("2026-11-30T10:00")));
        assertEquals(LocalDate.parse("2026-12-04"), hours.lastTradingDay(et("2026-12-04T16:00")));
        assertEquals(LocalDate.parse("2026-12-03"), hours.lastTradingDay(et("2026-12-04T15:59")));
        assertEquals(LocalDate.parse("2026-01-16"), hours.lastTradingDay(et("2026-01-19T11:00")));
    }

    @Test
    void regularSessionCandle_rejectsHolidayAndBarsAfterTheCalendarClose() {
        assertTrue(hours.isRegularSessionCandle(LocalDateTime.parse("2026-12-04T09:30")));
        assertTrue(hours.isRegularSessionCandle(LocalDateTime.parse("2026-12-04T15:55")));
        assertFalse(hours.isRegularSessionCandle(LocalDateTime.parse("2026-12-04T16:00")));
        assertTrue(hours.isRegularSessionCandle(LocalDateTime.parse("2026-11-27T12:55")));
        assertFalse(hours.isRegularSessionCandle(LocalDateTime.parse("2026-11-27T13:00")));
        assertFalse(hours.isRegularSessionCandle(LocalDateTime.parse("2026-11-27T15:55")));
        assertFalse(hours.isRegularSessionCandle(LocalDateTime.parse("2026-11-26T10:00")));
        assertFalse(hours.isRegularSessionCandle(LocalDateTime.parse("2026-11-28T10:00")));
        assertFalse(hours.isRegularSessionCandle(null));
    }

    @Test
    void signalWindow_isClosedOnAHolidayAndAfterAnEarlyClose() {
        assertFalse(hours.isMarketOpen(et("2026-11-26T10:00")));
        assertFalse(hours.isMarketOpen(et("2026-11-27T14:00")));
        assertTrue(hours.isMarketOpen(et("2026-12-04T14:00")));
        assertTrue(hours.isMarketOpen(et("2026-12-04T15:30")));
        assertFalse(hours.isMarketOpen(et("2026-12-04T15:31")));
        assertFalse(hours.isRecoveryFailWindow(et("2026-11-27T14:00")));
        assertTrue(hours.isRecoveryFailWindow(et("2026-11-27T12:30")));
    }

    @Test
    void explicitNewYorkInstant_doesNotDependOnTheJvmZone() {
        ZonedDateTime tokyoWall = ZonedDateTime.of(2026, 11, 27, 14, 0, 0, 0, ZoneId.of("Asia/Tokyo"));
        ZonedDateTime sameInstant = tokyoWall.withZoneSameInstant(SessionCalendar.MARKET_ZONE);
        assertEquals(hours.lastTradingDay(sameInstant), hours.lastTradingDay(et("2026-11-27T00:00")));
    }

    private static ZonedDateTime et(String iso) {
        return LocalDateTime.parse(iso).atZone(SessionCalendar.MARKET_ZONE);
    }
}
