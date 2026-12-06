package com.tradingbot.services;

import com.tradingbot.models.Candle;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;

/**
 * Converts candle times as delivered by JPA into explicit America/New_York values, whatever the JVM zone is.
 * <p>
 * Why this is needed (verified with the real Hibernate 6.5.3 type classes): the DB column holds UTC wall clock and
 * Hibernate runs with {@code hibernate.jdbc.time_zone=UTC}. It reads the column as an instant and hands back a
 * {@link LocalDateTime} <b>in the JVM default zone</b>: column 20:55 becomes 15:55 with a JVM in America/New_York,
 * 20:55 with a JVM in UTC and 05:55 (next day) with a JVM in Asia/Tokyo. The value is therefore "local time of the JVM
 * zone"; re-attaching that zone recovers the exact instant, which is then expressed in America/New_York.
 * <p>
 * Limits: exact for every zone without DST (UTC, Tokyo, Kolkata...) and for DST zones except inside the
 * ambiguous/skipped hour of the JVM zone's own DST change (never during regular US trading hours for the zones tested,
 * see CandleTimeTest).
 */
public final class CandleTime {

    public static final ZoneId MARKET_ZONE = SessionCalendar.MARKET_ZONE;

    private CandleTime() {
    }

    /**
     * The only {@code ZoneId.systemDefault()} read on the market-time path.
     * Hibernate has already expressed the UTC column as a {@link LocalDateTime} in this zone.
     * Callers attach the zone and convert to America/New_York immediately; they do not do session math in it.
     */
    public static ZoneId hibernateJvmZone() {
        return ZoneId.systemDefault();
    }

    /** JPA value -> instant in America/New_York, using the current JVM default zone. */
    public static ZonedDateTime openEt(LocalDateTime jpaValue) {
        return openEt(jpaValue, hibernateJvmZone());
    }

    public static ZonedDateTime openEt(LocalDateTime jpaValue, ZoneId jvmZone) {
        return jpaValue.atZone(jvmZone).withZoneSameInstant(MARKET_ZONE);
    }

    /** JPA value -> Eastern wall clock (the form the indicator code and RTH filters expect). */
    public static LocalDateTime easternWallClock(LocalDateTime jpaValue) {
        return openEt(jpaValue).toLocalDateTime();
    }

    public static LocalDateTime easternWallClock(LocalDateTime jpaValue, ZoneId jvmZone) {
        return openEt(jpaValue, jvmZone).toLocalDateTime();
    }

    /** Raw UTC column value (native SQL, psql, CSV) -> Eastern wall clock. */
    public static LocalDateTime easternWallClockFromStorageUtc(LocalDateTime utcWallClock) {
        return utcWallClock.atZone(java.time.ZoneOffset.UTC).withZoneSameInstant(MARKET_ZONE).toLocalDateTime();
    }

    /** Copy of the candle with open/close times as Eastern wall clock; the original is not modified. */
    public static Candle toEastern(Candle c) {
        return toEastern(c, hibernateJvmZone());
    }

    public static Candle toEastern(Candle c, ZoneId jvmZone) {
        return Candle.builder()
                .id(c.getId()).symbol(c.getSymbol()).timeframe(c.getTimeframe())
                .open(c.getOpen()).high(c.getHigh()).low(c.getLow()).close(c.getClose()).volume(c.getVolume())
                .openTime(c.getOpenTime() == null ? null : easternWallClock(c.getOpenTime(), jvmZone))
                .closeTime(c.getCloseTime() == null ? null : easternWallClock(c.getCloseTime(), jvmZone))
                .build();
    }
}