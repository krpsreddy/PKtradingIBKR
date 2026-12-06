package com.tradingbot.scanner.session;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Map;
import java.util.Set;

/**
 * NYSE regular-session calendar in America/New_York.
 * Signal windows in {@code MarketHoursService} are not used here.
 */
public final class UsEquityCalendar {

    public static final ZoneId ET = ZoneId.of("America/New_York");
    public static final LocalTime OPEN = LocalTime.of(9, 30);
    public static final LocalTime REGULAR_CLOSE = LocalTime.of(16, 0);
    public static final LocalTime EARLY_CLOSE = LocalTime.of(13, 0);

    private static final Set<LocalDate> HOLIDAYS = Set.of(
            LocalDate.of(2024, 1, 1),
            LocalDate.of(2024, 1, 15),
            LocalDate.of(2024, 2, 19),
            LocalDate.of(2024, 3, 29),
            LocalDate.of(2024, 5, 27),
            LocalDate.of(2024, 6, 19),
            LocalDate.of(2024, 7, 4),
            LocalDate.of(2024, 9, 2),
            LocalDate.of(2024, 11, 28),
            LocalDate.of(2024, 12, 25),
            LocalDate.of(2025, 1, 1),
            LocalDate.of(2025, 1, 9),
            LocalDate.of(2025, 1, 20),
            LocalDate.of(2025, 2, 17),
            LocalDate.of(2025, 4, 18),
            LocalDate.of(2025, 5, 26),
            LocalDate.of(2025, 6, 19),
            LocalDate.of(2025, 7, 4),
            LocalDate.of(2025, 9, 1),
            LocalDate.of(2025, 11, 27),
            LocalDate.of(2025, 12, 25),
            LocalDate.of(2026, 1, 1),
            LocalDate.of(2026, 1, 19),
            LocalDate.of(2026, 2, 16),
            LocalDate.of(2026, 4, 3),
            LocalDate.of(2026, 5, 25),
            LocalDate.of(2026, 6, 19),
            LocalDate.of(2026, 7, 3),
            LocalDate.of(2026, 9, 7),
            LocalDate.of(2026, 11, 26),
            LocalDate.of(2026, 12, 25),
            LocalDate.of(2027, 1, 1),
            LocalDate.of(2027, 1, 18),
            LocalDate.of(2027, 2, 15),
            LocalDate.of(2027, 3, 26),
            LocalDate.of(2027, 5, 31),
            LocalDate.of(2027, 6, 18),
            LocalDate.of(2027, 7, 5),
            LocalDate.of(2027, 9, 6),
            LocalDate.of(2027, 11, 25),
            LocalDate.of(2027, 12, 24)
    );

    /** Session close is 13:00 ET on these dates. */
    private static final Map<LocalDate, LocalTime> EARLY_CLOSES = Map.of(
            LocalDate.of(2024, 7, 3), EARLY_CLOSE,
            LocalDate.of(2024, 11, 29), EARLY_CLOSE,
            LocalDate.of(2024, 12, 24), EARLY_CLOSE,
            LocalDate.of(2025, 7, 3), EARLY_CLOSE,
            LocalDate.of(2025, 11, 28), EARLY_CLOSE,
            LocalDate.of(2025, 12, 24), EARLY_CLOSE,
            LocalDate.of(2026, 11, 27), EARLY_CLOSE,
            LocalDate.of(2026, 12, 24), EARLY_CLOSE,
            LocalDate.of(2027, 11, 26), EARLY_CLOSE
    );

    private UsEquityCalendar() {
    }

    public static ZonedDateTime toEastern(ZonedDateTime time) {
        return time.withZoneSameInstant(ET);
    }

    public static boolean isTradingDay(LocalDate date) {
        DayOfWeek day = date.getDayOfWeek();
        return day != DayOfWeek.SATURDAY && day != DayOfWeek.SUNDAY && !HOLIDAYS.contains(date);
    }

    public static LocalTime sessionClose(LocalDate date) {
        return EARLY_CLOSES.getOrDefault(date, REGULAR_CLOSE);
    }

    public static boolean isSessionOpen(ZonedDateTime now) {
        ZonedDateTime et = toEastern(now);
        LocalDate date = et.toLocalDate();
        if (!isTradingDay(date)) {
            return false;
        }
        LocalTime time = et.toLocalTime();
        return !time.isBefore(OPEN) && time.isBefore(sessionClose(date));
    }

    /** Last session whose official close is at or before {@code now}. */
    public static LocalDate mostRecentCompletedSession(ZonedDateTime now) {
        ZonedDateTime et = toEastern(now);
        LocalDate date = et.toLocalDate();
        if (isTradingDay(date) && !et.toLocalTime().isBefore(sessionClose(date))) {
            return date;
        }
        return previousTradingDay(date);
    }

    public static LocalDate previousTradingDay(LocalDate date) {
        LocalDate cursor = date.minusDays(1);
        while (!isTradingDay(cursor)) {
            cursor = cursor.minusDays(1);
        }
        return cursor;
    }

    public static boolean isRegularHoursBar(LocalDate date, LocalTime open) {
        return isTradingDay(date) && !open.isBefore(OPEN) && open.isBefore(sessionClose(date));
    }
}
