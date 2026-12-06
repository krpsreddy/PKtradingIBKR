package com.tradingbot.services;

import com.tradingbot.models.Candle;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** What entity LocalDateTime values become under different JVM zones, and that CandleTime undoes it exactly. */
class CandleTimeTest {

    static final List<String> JVM_ZONES = List.of("UTC", "Asia/Tokyo", "Asia/Kolkata", "America/New_York",
            "America/Los_Angeles", "Europe/London", "Australia/Sydney", "Pacific/Auckland");
    static final String[] DAYS = {"2026-03-06", "2026-03-09", "2026-10-30", "2026-11-02", "2026-11-27", "2026-12-04", "2026-12-24"};

    @Test
    void entityValueDependsOnJvmZone_documentedExamples() {
        LocalDateTime col = LocalDateTime.parse("2026-12-04T20:55");
        assertEquals(LocalDateTime.parse("2026-12-04T15:55"), JpaTimeDelivery.fromColumn(col, ZoneId.of("America/New_York")));
        assertEquals(LocalDateTime.parse("2026-12-04T20:55"), JpaTimeDelivery.fromColumn(col, ZoneId.of("UTC")));
        assertEquals(LocalDateTime.parse("2026-12-05T05:55"), JpaTimeDelivery.fromColumn(col, ZoneId.of("Asia/Tokyo")));
        // summer, Eastern JVM: 13:30 UTC is the 09:30 open
        assertEquals(LocalDateTime.parse("2026-10-30T09:30"),
                JpaTimeDelivery.fromColumn(LocalDateTime.parse("2026-10-30T13:30"), ZoneId.of("America/New_York")));
    }

    @Test
    void easternWallClock_isExactInEveryJvmZone_forAllRegularSessionBars() {
        for (String z : JVM_ZONES) {
            ZoneId jvm = ZoneId.of(z);
            for (String day : DAYS) {
                LocalDateTime col = LocalDate.parse(day).atStartOfDay();
                for (int i = 0; i < 288; i++, col = col.plusMinutes(5)) {
                    LocalDateTime expected = CandleTime.easternWallClockFromStorageUtc(col);
                    LocalDateTime entity = JpaTimeDelivery.fromColumn(col, jvm);
                    boolean regular = new NyseSessionCalendar().isRegularSessionBarOpen(expected.atZone(SessionCalendar.MARKET_ZONE));
                    if (regular) {
                        assertEquals(expected, CandleTime.easternWallClock(entity, jvm), z + " " + col);
                    }
                }
            }
        }
    }

    @Test
    void easternWallClock_isExactForAllSlots_inZonesWithoutDstTrouble() {
        for (String z : List.of("UTC", "Asia/Tokyo", "Asia/Kolkata", "America/New_York")) {
            ZoneId jvm = ZoneId.of(z);
            for (String day : DAYS) {
                LocalDateTime col = LocalDate.parse(day).atStartOfDay();
                for (int i = 0; i < 288; i++, col = col.plusMinutes(5)) {
                    assertEquals(CandleTime.easternWallClockFromStorageUtc(col),
                            CandleTime.easternWallClock(JpaTimeDelivery.fromColumn(col, jvm), jvm), z + " " + col);
                }
            }
        }
    }

    @Test
    void toEastern_copiesCandle_andNormalisesBothTimes() {
        ZoneId tokyo = ZoneId.of("Asia/Tokyo");
        Candle c = Candle.builder().symbol("SPY").timeframe("5MIN")
                .openTime(JpaTimeDelivery.fromColumn(LocalDateTime.parse("2026-12-04T14:30"), tokyo))
                .closeTime(JpaTimeDelivery.fromColumn(LocalDateTime.parse("2026-12-04T14:35"), tokyo)).build();
        Candle e = CandleTime.toEastern(c, tokyo);
        assertEquals(LocalDateTime.parse("2026-12-04T09:30"), e.getOpenTime());
        assertEquals(LocalDateTime.parse("2026-12-04T09:35"), e.getCloseTime());
        assertEquals(LocalDateTime.parse("2026-12-04T23:30"), c.getOpenTime(), "original untouched (Tokyo local)");
    }

    @Test
    void ambientZone_roundTrip() {
        LocalDateTime col = LocalDateTime.parse("2026-10-30T13:30");
        assertEquals(LocalDateTime.parse("2026-10-30T09:30"), CandleTime.easternWallClock(JpaTimeDelivery.fromColumn(col)));
        assertEquals(col.atZone(ZoneOffset.UTC).withZoneSameInstant(SessionCalendar.MARKET_ZONE),
                CandleTime.openEt(JpaTimeDelivery.fromColumn(col)));
    }
}