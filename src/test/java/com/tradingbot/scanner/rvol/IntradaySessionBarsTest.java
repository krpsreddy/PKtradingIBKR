package com.tradingbot.scanner.rvol;

import com.tradingbot.models.Candle;
import com.tradingbot.services.SessionStatus;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class IntradaySessionBarsTest {

    private static final ZoneId NY = ZoneId.of("America/New_York");

    @Test
    void onlyFullyCompletedBarsCount() {
        List<Candle> bars = session("2026-12-04", LocalTime.of(9, 30), LocalTime.of(10, 0));
        assertEquals(6, IntradaySessionBars.from("AAPL", bars, et(2026, 12, 4, 10, 0)).completedBars());
        assertEquals(5, IntradaySessionBars.from("AAPL", bars, et(2026, 12, 4, 9, 59)).completedBars());
        assertEquals(0, IntradaySessionBars.from("AAPL", bars, et(2026, 12, 4, 9, 34)).completedBars());
    }

    @Test
    void afterTheClose_fullSession_hasOfficialClose() {
        IntradaySessionBars b = IntradaySessionBars.from("AAPL", fullDay("2026-12-04"), et(2026, 12, 4, 18, 0));
        assertEquals(LocalDate.of(2026, 12, 4), b.asOfSession());
        assertEquals(78, b.completedBars());
        assertEquals(SessionStatus.COMPLETE, b.sessionStatus());
        assertEquals(161.0, b.lastClose(), 1e-9);
        assertEquals(161.0, b.officialSessionClose(), 1e-9);
    }

    @Test
    void marketOpenButNothingStoredToday_doesNotUseYesterdayClose() {
        IntradaySessionBars b = IntradaySessionBars.from("AAPL", fullDay("2026-12-04"), et(2026, 12, 7, 10, 0));
        assertEquals(LocalDate.of(2026, 12, 7), b.asOfSession());
        assertEquals(6, b.completedBars());
        assertNull(b.sessionVwap());
        assertNull(b.lastClose());
        assertNull(b.officialSessionClose());
        assertNull(b.sessionStatus());
    }

    @Test
    void latestBarsNotYetStored_capsKAtNewestStoredBar() {
        List<Candle> c = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            c.add(bar(LocalDateTime.of(2026, 12, 4, 9, 30).plusMinutes(5L * i), 100 + i, 1000));
        }
        IntradaySessionBars b = IntradaySessionBars.from("X", c, et(2026, 12, 4, 10, 0));
        assertEquals(4, b.completedBars());
        assertEquals(103.0, b.lastClose(), 1e-9);
        assertNull(b.officialSessionClose());
    }

    @Test
    void premarketIgnored_lastCloseIsLastCompletedBar_notTheOfficialClose() {
        List<Candle> c = new ArrayList<>();
        c.add(bar(LocalDateTime.of(2026, 12, 4, 9, 25), 50, 999_999));
        c.add(bar(LocalDateTime.of(2026, 12, 4, 9, 30), 100, 100));
        c.add(bar(LocalDateTime.of(2026, 12, 4, 9, 35), 103, 300));
        c.add(bar(LocalDateTime.of(2026, 12, 4, 9, 40), 200, 5000));
        IntradaySessionBars b = IntradaySessionBars.from("X", c, et(2026, 12, 4, 9, 44));
        assertEquals(2, b.completedBars());
        assertEquals((100.0 * 100 + 103.0 * 300) / 400.0, b.sessionVwap(), 1e-9);
        assertEquals(103.0, b.lastClose(), 1e-9);
        assertNull(b.officialSessionClose());
        assertNull(b.sessionStatus());
    }

    @Test
    void missingOfficialClose_isComplete_andDoesNotSubstituteThePriorBar() {
        List<Candle> bars = session("2026-12-04", LocalTime.of(9, 30), LocalTime.of(15, 55));
        IntradaySessionBars b = IntradaySessionBars.from("SPY", bars, et(2026, 12, 4, 16, 10));
        assertEquals(SessionStatus.COMPLETE, b.sessionStatus());
        assertEquals(77, b.completedBars());
        assertEquals(160.0, b.lastClose(), 1e-9);
        assertNull(b.officialSessionClose());
    }

    @Test
    void partialInteriorGap_keepsTheOfficialClose() {
        List<Candle> bars = fullDay("2026-12-04");
        bars.removeIf(c -> c.getOpenTime().equals(LocalDateTime.of(2026, 12, 4, 11, 0)));
        IntradaySessionBars b = IntradaySessionBars.from("SPY", bars, et(2026, 12, 4, 16, 10));
        assertEquals(SessionStatus.PARTIAL, b.sessionStatus());
        assertEquals(161.0, b.officialSessionClose(), 1e-9);
        assertEquals(b.lastClose(), b.officialSessionClose());
    }

    @Test
    void incompleteSession_hasNoOfficialClose() {
        List<Candle> bars = session("2026-12-04", LocalTime.of(9, 30), LocalTime.of(15, 35));
        IntradaySessionBars b = IntradaySessionBars.from("SPY", bars, et(2026, 12, 4, 16, 10));
        assertEquals(SessionStatus.INCOMPLETE, b.sessionStatus());
        assertEquals(156.0, b.lastClose(), 1e-9);
        assertNull(b.officialSessionClose());
    }

    @Test
    void holiday_keepsThePriorSession_andItsOfficialClose() {
        IntradaySessionBars b = IntradaySessionBars.from("SPY", fullDay("2026-11-25"), et(2026, 11, 26, 10, 0));
        assertEquals(LocalDate.of(2026, 11, 25), b.asOfSession());
        assertEquals(78, b.completedBars());
        assertEquals(SessionStatus.COMPLETE, b.sessionStatus());
        assertEquals(161.0, b.officialSessionClose(), 1e-9);
    }

    @Test
    void earlyClose_officialBarIs1255() {
        List<Candle> bars = session("2026-11-27", LocalTime.of(9, 30), LocalTime.of(13, 0));
        IntradaySessionBars b = IntradaySessionBars.from("SPY", bars, et(2026, 11, 27, 14, 0));
        assertEquals(42, b.completedBars());
        assertEquals(SessionStatus.COMPLETE, b.sessionStatus());
        assertEquals(131.0, b.officialSessionClose(), 1e-9);
    }

    @Test
    void earlyClose_missingOfficialBar_doesNotSubstitute() {
        List<Candle> bars = session("2026-11-27", LocalTime.of(9, 30), LocalTime.of(12, 55));
        IntradaySessionBars b = IntradaySessionBars.from("SPY", bars, et(2026, 11, 27, 14, 0));
        assertEquals(SessionStatus.COMPLETE, b.sessionStatus());
        assertEquals(130.0, b.lastClose(), 1e-9);
        assertNull(b.officialSessionClose());
    }

    @Test
    void tokyoClock_matchesTheNewYorkVerdict() {
        List<Candle> bars = session("2026-12-04", LocalTime.of(9, 30), LocalTime.of(15, 55));
        ZonedDateTime ny = et(2026, 12, 4, 16, 10);
        IntradaySessionBars fromTokyo = IntradaySessionBars.from("SPY", bars, ny.withZoneSameInstant(ZoneId.of("Asia/Tokyo")));
        IntradaySessionBars fromNy = IntradaySessionBars.from("SPY", bars, ny);
        assertEquals(fromNy.sessionStatus(), fromTokyo.sessionStatus());
        assertEquals(fromNy.officialSessionClose(), fromTokyo.officialSessionClose());
        assertEquals(fromNy.lastClose(), fromTokyo.lastClose());
        assertNull(fromTokyo.officialSessionClose());
    }

    /** Bars from {@code open} inclusive to {@code endExclusive}. Close price is hour * 10 + minute / 5, so 15:55 → 161 and 12:55 → 131. */
    private static List<Candle> session(String date, LocalTime open, LocalTime endExclusive) {
        List<Candle> out = new ArrayList<>();
        LocalDate d = LocalDate.parse(date);
        for (LocalTime t = open; t.isBefore(endExclusive); t = t.plusMinutes(5)) {
            double price = t.getHour() * 10 + t.getMinute() / 5.0;
            out.add(bar(d.atTime(t), price, 1000));
        }
        return out;
    }

    private static List<Candle> fullDay(String date) {
        return session(date, LocalTime.of(9, 30), LocalTime.of(16, 0));
    }

    private static ZonedDateTime et(int y, int m, int d, int hh, int mm) {
        return ZonedDateTime.of(y, m, d, hh, mm, 0, 0, NY);
    }

    private static Candle bar(LocalDateTime openEt, double price, long vol) {
        BigDecimal p = BigDecimal.valueOf(price);
        return Candle.builder().symbol("X").timeframe("5MIN").open(p).high(p).low(p).close(p)
                .volume(vol).openTime(openEt).closeTime(openEt.plusMinutes(5)).build();
    }
}
