package com.tradingbot.services;

import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;

@Service
public class MarketHoursService {

    public static final ZoneId MARKET_ZONE = ZoneId.of("America/New_York");

    private final SessionCalendar calendar;

    public MarketHoursService(SessionCalendar calendar) {
        this.calendar = calendar;
    }

    /** Opening momentum detector window (separate from regular 9:35 signal window). */
    private static final LocalTime OPEN_MOM_START = LocalTime.of(9, 30);
    private static final LocalTime OPEN_MOM_END = LocalTime.of(9, 45);
    private static final LocalTime OPEN_MOM_RANK_END = LocalTime.of(10, 0);
    private static final LocalTime OPEN_SCOUT_END = LocalTime.of(9, 40);
    private static final LocalTime OPEN_FAIL_END = LocalTime.of(11, 0);
    private static final LocalTime RECOVERY_FAIL_START = LocalTime.of(10, 30);
    private static final LocalTime RECOVERY_FAIL_END = LocalTime.of(15, 0);

    /** Signal generation window. The calendar close cuts this short on an early-close day. */
    private static final LocalTime SIGNAL_START = LocalTime.of(9, 35);
    private static final LocalTime SIGNAL_END = LocalTime.of(15, 30);

    public boolean isMarketOpen() {
        return isMarketOpen(MarketTime.now());
    }

    public boolean isMarketOpen(ZonedDateTime estTime) {
        return inWindow(estTime, SIGNAL_START, SIGNAL_END, true);
    }

    public boolean isOpenMomentumWindow() {
        return isOpenMomentumWindow(MarketTime.now());
    }

    public boolean isOpenMomentumWindow(ZonedDateTime estTime) {
        return inWindow(estTime, OPEN_MOM_START, OPEN_MOM_END, true);
    }

    public boolean isOpenScoutWindow() {
        return isOpenScoutWindow(MarketTime.now());
    }

    public boolean isOpenScoutWindow(ZonedDateTime estTime) {
        return inWindow(estTime, OPEN_MOM_START, OPEN_SCOUT_END, false);
    }

    public boolean isOpenScoutRankingWindow() {
        return isOpenScoutWindow();
    }

    public boolean isOpenMomentumRankingWindow() {
        return inWindow(MarketTime.now(), OPEN_MOM_START, OPEN_MOM_RANK_END, true);
    }

    public boolean isOpenFailWindow() {
        return isOpenFailWindow(MarketTime.now());
    }

    public boolean isOpenFailWindow(ZonedDateTime estTime) {
        return inWindow(estTime, SIGNAL_START, OPEN_FAIL_END, true);
    }

    public boolean isRecoveryFailWindow() {
        return isRecoveryFailWindow(MarketTime.now());
    }

    public boolean isRecoveryFailWindow(ZonedDateTime estTime) {
        return inWindow(estTime, RECOVERY_FAIL_START, RECOVERY_FAIL_END, true);
    }

    public String getMarketStatus() {
        return isMarketOpen() ? "MARKET OPEN" : "MARKET CLOSED";
    }

    /**
     * Naive candle opens are Eastern wall-clock times, same as {@link MarketTime#toMarketZoned}.
     * A holiday is not a regular session. An early close rejects bars at or after 13:00 ET.
     */
    public boolean isRegularSessionCandle(LocalDateTime openTime) {
        if (openTime == null) {
            return false;
        }
        return calendar.isRegularSessionBarOpen(MarketTime.toMarketZoned(openTime));
    }

    public String formatEstNow() {
        ZonedDateTime now = MarketTime.now();
        String suffix = now.getZone().getRules().isDaylightSavings(now.toInstant()) ? "EDT" : "EST";
        return now.toLocalTime().withNano(0).toString() + " " + suffix;
    }

    /** Most recent session that has already reached its calendar close (16:00 ET, or 13:00 on an early close). */
    public LocalDate lastTradingDay() {
        return lastTradingDay(MarketTime.now());
    }

    public LocalDate lastTradingDay(ZonedDateTime estTime) {
        return calendar.lastCompletedSession(estTime);
    }

    /**
     * True when {@code estTime} falls in {@code [start, end]} on a trading day and is still before the
     * calendar close. {@code endInclusive} matches the previous window bounds. A holiday or a time at
     * or after the early close is outside every window.
     */
    private boolean inWindow(ZonedDateTime estTime, LocalTime start, LocalTime end, boolean endInclusive) {
        ZonedDateTime et = estTime.withZoneSameInstant(MARKET_ZONE);
        LocalTime close = calendar.closeTime(et.toLocalDate());
        if (close == null) {
            return false;
        }
        LocalTime time = et.toLocalTime();
        if (time.isBefore(start) || !time.isBefore(close)) {
            return false;
        }
        return endInclusive ? !time.isAfter(end) : time.isBefore(end);
    }
}
