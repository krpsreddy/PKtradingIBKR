package com.tradingbot.services;

import org.springframework.stereotype.Component;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Set;

/**
 * Single NYSE date source for 2025-2028 (full-day holidays and 13:00 ET early closes).
 * Scanner {@link MarketCalendar} delegates here. There is no second holiday list.
 * <p>
 * Compared on 2026-12-05 to the owner list drawn from NYSE Group / ICE calendars
 * (ICE release 2024-11-08 for 2025, ICE release 2025-12-23 for 2026-2028, plus the
 * 2025-01-09 National Day of Mourning). The sets match that list; nothing was added.
 * See MARKET_CALENDAR_VALIDATION.md. Outside the table only weekends are closed
 * ({@link #isCovered(LocalDate)}).
 */
@Component
public class NyseSessionCalendar implements SessionCalendar {

    public static final LocalTime REGULAR_CLOSE = LocalTime.of(16, 0);
    public static final LocalTime EARLY_CLOSE = LocalTime.of(13, 0);
    public static final int FIRST_YEAR = 2025;
    public static final int LAST_YEAR = 2028;

    private static final Set<LocalDate> HOLIDAYS = Set.of(
            // 2025 (Jan 9 = National Day of Mourning)
            d(2025, 1, 1), d(2025, 1, 9), d(2025, 1, 20), d(2025, 2, 17), d(2025, 4, 18), d(2025, 5, 26),
            d(2025, 6, 19), d(2025, 7, 4), d(2025, 9, 1), d(2025, 11, 27), d(2025, 12, 25),
            // 2026
            d(2026, 1, 1), d(2026, 1, 19), d(2026, 2, 16), d(2026, 4, 3), d(2026, 5, 25),
            d(2026, 6, 19), d(2026, 7, 3), d(2026, 9, 7), d(2026, 11, 26), d(2026, 12, 25),
            // 2027
            d(2027, 1, 1), d(2027, 1, 18), d(2027, 2, 15), d(2027, 3, 26), d(2027, 5, 31),
            d(2027, 6, 18), d(2027, 7, 5), d(2027, 9, 6), d(2027, 11, 25), d(2027, 12, 24),
            // 2028 (New Year's Day falls on a Saturday: no observed holiday)
            d(2028, 1, 17), d(2028, 2, 21), d(2028, 4, 14), d(2028, 5, 29),
            d(2028, 6, 19), d(2028, 7, 4), d(2028, 9, 4), d(2028, 11, 23), d(2028, 12, 25));

    private static final Set<LocalDate> EARLY_CLOSES = Set.of(
            d(2025, 7, 3), d(2025, 11, 28), d(2025, 12, 24),
            d(2026, 11, 27), d(2026, 12, 24),
            d(2027, 11, 26),
            d(2028, 7, 3), d(2028, 11, 24));

    private static LocalDate d(int y, int m, int day) {
        return LocalDate.of(y, m, day);
    }

    /** The one holiday set. Scanner code must not keep its own copy. */
    public static Set<LocalDate> holidayDates() {
        return HOLIDAYS;
    }

    /** The one 13:00 ET early-close set. */
    public static Set<LocalDate> earlyCloseDates() {
        return EARLY_CLOSES;
    }

    public static boolean isHolidayDate(LocalDate date) {
        return HOLIDAYS.contains(date);
    }

    public static boolean isEarlyCloseDate(LocalDate date) {
        return EARLY_CLOSES.contains(date);
    }

    public static boolean isTradingDayDate(LocalDate date) {
        DayOfWeek w = date.getDayOfWeek();
        return w != DayOfWeek.SATURDAY && w != DayOfWeek.SUNDAY && !HOLIDAYS.contains(date);
    }

    /** Regular-session close in America/New_York, or {@code null} when the market is closed. */
    public static LocalTime closeOf(LocalDate date) {
        if (!isTradingDayDate(date)) {
            return null;
        }
        return EARLY_CLOSES.contains(date) ? EARLY_CLOSE : REGULAR_CLOSE;
    }

    public boolean isCovered(LocalDate date) {
        return date.getYear() >= FIRST_YEAR && date.getYear() <= LAST_YEAR;
    }

    public boolean isHoliday(LocalDate date) {
        return isHolidayDate(date);
    }

    public boolean isEarlyClose(LocalDate date) {
        return isEarlyCloseDate(date);
    }

    @Override
    public boolean isTradingDay(LocalDate date) {
        return isTradingDayDate(date);
    }

    @Override
    public LocalTime closeTime(LocalDate date) {
        return closeOf(date);
    }
}