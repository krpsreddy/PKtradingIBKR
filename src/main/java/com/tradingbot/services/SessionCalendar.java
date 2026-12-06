package com.tradingbot.services;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;

/**
 * Minimal exchange-session calendar used by the benchmark/regime/refresh code (America/New_York, explicit).
 * <p>
 * Integration contract: an implementation only has to answer two questions; everything else is derived.
 * <ul>
 *   <li>{@link #isTradingDay(LocalDate)} - false on weekends and exchange holidays</li>
 *   <li>{@link #closeTime(LocalDate)} - regular-session close in ET (16:00, or 13:00 on early closes); {@code null} when closed</li>
 * </ul>
 * The scanner patch's full {@code MarketCalendar} can be adapted with one bean (see REGIME_REFRESH_IMPLEMENTATION_REPORT.md).
 */
public interface SessionCalendar {

    ZoneId MARKET_ZONE = ZoneId.of("America/New_York");
    LocalTime OPEN = LocalTime.of(9, 30);
    Duration BAR = Duration.ofMinutes(5);

    boolean isTradingDay(LocalDate date);

    /** Regular-session close (ET) or {@code null} when the market is closed that day. */
    LocalTime closeTime(LocalDate date);

    /** True when a 5-min bar opening at this instant lies inside the regular session (open inclusive, close exclusive). */
    default boolean isRegularSessionBarOpen(ZonedDateTime barOpen) {
        ZonedDateTime et = barOpen.withZoneSameInstant(MARKET_ZONE);
        LocalTime close = closeTime(et.toLocalDate());
        LocalTime t = et.toLocalTime();
        return close != null && !t.isBefore(OPEN) && t.isBefore(close);
    }

    /** True from the open until the close of a trading day. */
    default boolean isSessionInProgress(ZonedDateTime now) {
        ZonedDateTime et = now.withZoneSameInstant(MARKET_ZONE);
        LocalTime close = closeTime(et.toLocalDate());
        LocalTime t = et.toLocalTime();
        return close != null && !t.isBefore(OPEN) && t.isBefore(close);
    }

    /** Most recent trading day strictly before {@code date}. */
    default LocalDate previousTradingDay(LocalDate date) {
        LocalDate d = date.minusDays(1);
        for (int i = 0; i < 14 && !isTradingDay(d); i++) {
            d = d.minusDays(1);
        }
        return d;
    }

    /** Most recent session that has already closed at {@code now}. */
    default LocalDate lastCompletedSession(ZonedDateTime now) {
        ZonedDateTime et = now.withZoneSameInstant(MARKET_ZONE);
        LocalDate today = et.toLocalDate();
        LocalTime close = closeTime(today);
        if (close != null && !et.toLocalTime().isBefore(close)) {
            return today;
        }
        return previousTradingDay(today);
    }
}