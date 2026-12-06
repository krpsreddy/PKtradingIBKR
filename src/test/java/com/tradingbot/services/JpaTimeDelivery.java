package com.tradingbot.services;

import org.hibernate.type.descriptor.WrapperOptions;
import org.hibernate.type.descriptor.java.LocalDateTimeJavaType;
import org.hibernate.type.descriptor.jdbc.TimestampJdbcType;

import java.lang.reflect.Proxy;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Calendar;
import java.util.TimeZone;

/**
 * Test helper: produces {@code Candle.getOpenTime()} values exactly as the repository layer delivers them
 * in production, without Spring or a database.
 * <p>
 * It runs the real Hibernate extractor ({@code TimestampJdbcType} + {@code LocalDateTimeJavaType}) with
 * {@code hibernate.jdbc.time_zone=UTC} (profile "remote", always included). The result depends on the JVM default
 * zone, exactly as in production:
 * <ul>
 *   <li>JVM America/New_York: column 2026-12-04 20:55 -> 15:55</li>
 *   <li>JVM UTC: -> 20:55</li>
 *   <li>JVM Asia/Tokyo: -> 2026-12-05 05:55</li>
 * </ul>
 * {@link #fromColumn(String)} uses the ambient JVM zone (so a run with -Duser.timezone=... changes the values);
 * {@link #fromColumn(LocalDateTime, ZoneId)} switches the default zone temporarily.
 * The ResultSet is a proxy following the PG-driver rule for {@code timestamp without time zone}:
 * {@code getTimestamp(col, cal)} reads the column wall clock in {@code cal}'s zone.
 */
public final class JpaTimeDelivery {

    private static final DateTimeFormatter COLUMN = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final TimeZone JDBC_UTC = TimeZone.getTimeZone("UTC");

    private JpaTimeDelivery() {
    }

    /** @param columnUtc raw DB value as UTC wall clock, e.g. {@code 2026-12-04T20:55}; ambient JVM zone. */
    public static LocalDateTime fromColumn(String columnUtc) {
        return fromColumn(LocalDateTime.parse(columnUtc));
    }

    public static synchronized LocalDateTime fromColumn(LocalDateTime columnUtc) {
        try {
            WrapperOptions options = (WrapperOptions) Proxy.newProxyInstance(
                    WrapperOptions.class.getClassLoader(), new Class[]{WrapperOptions.class}, (p, m, args) -> {
                        if (m.getName().equals("getJdbcTimeZone")) return JDBC_UTC;
                        Class<?> r = m.getReturnType();
                        return r == boolean.class ? (Object) false : r == int.class ? (Object) 0 : null;
                    });
            String text = columnUtc.format(COLUMN);
            ResultSet rs = (ResultSet) Proxy.newProxyInstance(
                    ResultSet.class.getClassLoader(), new Class[]{ResultSet.class}, (p, m, args) -> {
                        if (m.getName().equals("getTimestamp")) {
                            Calendar cal = args.length > 1 ? (Calendar) args[1] : Calendar.getInstance();
                            LocalDateTime l = LocalDateTime.parse(text, COLUMN);
                            Calendar c = Calendar.getInstance(cal.getTimeZone());
                            c.clear();
                            c.set(l.getYear(), l.getMonthValue() - 1, l.getDayOfMonth(), l.getHour(), l.getMinute(), l.getSecond());
                            return new Timestamp(c.getTimeInMillis());
                        }
                        if (m.getName().equals("wasNull")) return false;
                        throw new UnsupportedOperationException(m.getName());
                    });
            return TimestampJdbcType.INSTANCE.getExtractor(LocalDateTimeJavaType.INSTANCE).extract(rs, 1, options);
        } catch (java.sql.SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    /** As the repository layer delivers it when the JVM default zone is {@code jvmZone}. */
    public static synchronized LocalDateTime fromColumn(LocalDateTime columnUtc, ZoneId jvmZone) {
        TimeZone saved = TimeZone.getDefault();
        try {
            TimeZone.setDefault(TimeZone.getTimeZone(jvmZone));
            return fromColumn(columnUtc);
        } finally {
            TimeZone.setDefault(saved);
        }
    }
}