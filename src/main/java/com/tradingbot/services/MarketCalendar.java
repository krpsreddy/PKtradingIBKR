package com.tradingbot.services;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZonedDateTime;

/**
 * Scanner-facing session clock. Every date answer delegates to {@link NyseSessionCalendar}.
 * This class holds no holiday list and no early-close list.
 * <p>
 * The previous scanner copy knew early closes only and was missing 2028-07-03 and 2028-11-24.
 * Those dates now come from the shared calendar, as do full-day holidays.
 */
public final class MarketCalendar {

    public static final LocalTime RTH_OPEN = SessionCalendar.OPEN;
    public static final LocalTime RTH_CLOSE = NyseSessionCalendar.REGULAR_CLOSE;
    public static final LocalTime EARLY_CLOSE = NyseSessionCalendar.EARLY_CLOSE;
    public static final int BAR_MINUTES = (int) SessionCalendar.BAR.toMinutes();

    private static final NyseSessionCalendar SESSIONS = new NyseSessionCalendar();

    private MarketCalendar() {
    }

    public static boolean isEarlyClose(LocalDate date) {
        return NyseSessionCalendar.isEarlyCloseDate(date);
    }

    public static boolean isTradingDay(LocalDate date) {
        return NyseSessionCalendar.isTradingDayDate(date);
    }

    /** Null on weekends and holidays. 13:00 ET on an early close, otherwise 16:00 ET. */
    public static LocalTime closeTime(LocalDate date) {
        return NyseSessionCalendar.closeOf(date);
    }

    /** 5-minute regular-session bars (78, 42 on an early close, 0 when the shared calendar is closed). */
    public static int sessionBars(LocalDate date) {
        LocalTime close = NyseSessionCalendar.closeOf(date);
        if (close == null) {
            return 0;
        }
        return (int) (Duration.between(RTH_OPEN, close).toMinutes() / BAR_MINUTES);
    }

    public static boolean isWeekday(LocalDate date) {
        DayOfWeek d = date.getDayOfWeek();
        return d != DayOfWeek.SATURDAY && d != DayOfWeek.SUNDAY;
    }

    /** True when a bar opening at this instant lies in the regular session (open inclusive, close exclusive). */
    public static boolean isRegularSessionBarOpen(ZonedDateTime barOpen) {
        return SESSIONS.isRegularSessionBarOpen(barOpen);
    }

    /** Slot index (0 = 09:30 bar) of an aligned regular-session bar open, or -1. */
    public static int slotOf(ZonedDateTime barOpen) {
        if (!isRegularSessionBarOpen(barOpen)) {
            return -1;
        }
        ZonedDateTime et = barOpen.withZoneSameInstant(SessionCalendar.MARKET_ZONE);
        if (et.getSecond() != 0 || et.getNano() != 0) {
            return -1;
        }
        long minutes = Duration.between(RTH_OPEN, et.toLocalTime()).toMinutes();
        if (minutes % BAR_MINUTES != 0) {
            return -1;
        }
        return (int) (minutes / BAR_MINUTES);
    }
}
