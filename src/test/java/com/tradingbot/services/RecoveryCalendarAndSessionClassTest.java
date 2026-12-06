package com.tradingbot.services;

import com.tradingbot.dataintegrity.continuity.CandleContinuityValidator;
import com.tradingbot.models.Candle;
import com.tradingbot.recovery.RecoveryFixtures;
import com.tradingbot.scanner.rvol.IntradaySessionBars;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Session slots come from {@link NyseSessionCalendar} through {@link MarketCalendar}.
 * COMPLETE may still list missing final slots inside the 15-minute close window.
 * That is existing Regime v3 behavior. A truncated session is INCOMPLETE.
 * PARTIAL means the close threshold was met and an interior slot is missing.
 */
class RecoveryCalendarAndSessionClassTest {

    private static final ZoneId NY = RecoveryFixtures.NY;
    private static final ZoneId TOKYO = ZoneId.of("Asia/Tokyo");

    @Test
    void springForwardMonday_keepsTheRegularSession_andEdtOffset() {
        LocalDate day = RecoveryFixtures.SPRING;
        ZonedDateTime open = ZonedDateTime.of(day, LocalTime.of(9, 30), NY);
        ZonedDateTime last = ZonedDateTime.of(day, LocalTime.of(15, 55), NY);
        assertEquals(ZoneOffset.ofHours(-4), open.getOffset());
        assertEquals(ZoneOffset.ofHours(-4), last.getOffset());
        assertEquals(78, MarketCalendar.sessionBars(day));
        assertEquals(LocalTime.of(16, 0), NyseSessionCalendar.closeOf(day));
        assertSameSlot(0, open);
        assertSameSlot(77, last);
        assertEquals(-1, MarketCalendar.slotOf(ZonedDateTime.of(day, LocalTime.of(16, 0), NY)));
    }

    @Test
    void fallBackMonday_keepsTheRegularSession_andEstOffset() {
        LocalDate day = RecoveryFixtures.FALL;
        ZonedDateTime open = ZonedDateTime.of(day, LocalTime.of(9, 30), NY);
        ZonedDateTime last = ZonedDateTime.of(day, LocalTime.of(15, 55), NY);
        assertEquals(ZoneOffset.ofHours(-5), open.getOffset());
        assertEquals(ZoneOffset.ofHours(-5), last.getOffset());
        assertEquals(78, MarketCalendar.sessionBars(day));
        assertSameSlot(0, open);
        assertSameSlot(77, last);
        assertEquals(LocalTime.of(14, 30), open.withZoneSameInstant(ZoneOffset.UTC).toLocalTime());
        assertEquals(LocalTime.of(20, 55), last.withZoneSameInstant(ZoneOffset.UTC).toLocalTime());
    }

    @Test
    void thanksgiving2026_hasNoSession() {
        LocalDate day = RecoveryFixtures.HOLIDAY;
        assertTrue(NyseSessionCalendar.isHolidayDate(day));
        assertFalse(NyseSessionCalendar.isTradingDayDate(day));
        assertFalse(MarketCalendar.isTradingDay(day));
        assertNull(NyseSessionCalendar.closeOf(day));
        assertEquals(0, MarketCalendar.sessionBars(day));
        assertEquals(-1, MarketCalendar.slotOf(ZonedDateTime.of(day, LocalTime.of(10, 0), NY)));
        SessionAssessment assessment = BenchmarkFreshness.classifyClosedSession(day, List.of(), new NyseSessionCalendar());
        assertNull(assessment.status());
        assertFalse(assessment.hasOfficialCloseBar(LocalTime.of(16, 0)));
    }

    @Test
    void earlyClose_2026_11_27_finalBarIs1255() {
        LocalDate day = RecoveryFixtures.EARLY;
        assertEquals(LocalTime.of(13, 0), NyseSessionCalendar.closeOf(day));
        assertEquals(42, MarketCalendar.sessionBars(day));
        List<LocalTime> slots = RecoveryFixtures.slots(day);
        assertEquals(LocalTime.of(9, 30), slots.get(0));
        assertEquals(LocalTime.of(12, 55), slots.get(slots.size() - 1));
        assertEquals(41, MarketCalendar.slotOf(ZonedDateTime.of(day, LocalTime.of(12, 55), NY)));
        assertEquals(-1, MarketCalendar.slotOf(ZonedDateTime.of(day, LocalTime.of(13, 0), NY)));
        assertEquals(-1, MarketCalendar.slotOf(ZonedDateTime.of(day, LocalTime.of(15, 55), NY)));
    }

    @Test
    void normalSession_finalBarIs1555() {
        LocalDate day = RecoveryFixtures.NORMAL;
        List<LocalTime> slots = RecoveryFixtures.slots(day);
        assertEquals(78, slots.size());
        assertEquals(LocalTime.of(9, 30), slots.get(0));
        assertEquals(LocalTime.of(15, 55), slots.get(77));
        assertEquals(77, MarketCalendar.slotOf(ZonedDateTime.of(day, LocalTime.of(15, 55), NY)));
        assertEquals(-1, MarketCalendar.slotOf(ZonedDateTime.of(day, LocalTime.of(16, 0), NY)));
        assertEquals(LocalTime.of(16, 0), MarketCalendar.closeTime(day));
    }

    @Test
    void utcTokyoAndNewYorkInstants_shareTheSameSlot_underAnyJvmZone() {
        ZonedDateTime close = ZonedDateTime.of(RecoveryFixtures.NORMAL, LocalTime.of(15, 55), NY);
        assertEquals(77, MarketCalendar.slotOf(close), "jvm=" + ZoneId.systemDefault());
        assertEquals(77, MarketCalendar.slotOf(close.withZoneSameInstant(ZoneOffset.UTC)));
        assertEquals(77, MarketCalendar.slotOf(close.withZoneSameInstant(TOKYO)));
        IntradaySessionBars bars = IntradaySessionBars.from(
                "SPY",
                candles(RecoveryFixtures.NORMAL, t -> !t.equals(LocalTime.of(15, 55))),
                close.withZoneSameInstant(ZoneOffset.UTC).plusHours(2));
        assertEquals(SessionStatus.COMPLETE, bars.sessionStatus());
        assertNull(bars.officialSessionClose());
        assertNotNull(bars.lastClose());
    }

    @Test
    void oneMissingMiddleCandle_isPartial_notComplete_andTheOfficialCloseRemains() {
        SessionAssessment a = classify(RecoveryFixtures.NORMAL, Set.of(LocalTime.of(12, 0)));
        assertEquals(SessionStatus.PARTIAL, a.status());
        assertNotEquals(SessionStatus.COMPLETE, a.status());
        assertTrue(a.missingInteriorSlots().contains(LocalTime.of(12, 0)));
        assertTrue(a.hasOfficialCloseBar(LocalTime.of(16, 0)));
        IntradaySessionBars bars = barsExcept(RecoveryFixtures.NORMAL, Set.of(LocalTime.of(12, 0)));
        assertEquals(SessionStatus.PARTIAL, bars.sessionStatus());
        assertNotNull(bars.officialSessionClose());
        assertEquals(bars.lastClose(), bars.officialSessionClose());
    }

    @Test
    void consecutiveMiddleCandles_arePartial() {
        Set<LocalTime> missing = Set.of(LocalTime.of(10, 0), LocalTime.of(10, 5), LocalTime.of(10, 10));
        SessionAssessment a = classify(RecoveryFixtures.NORMAL, missing);
        assertEquals(SessionStatus.PARTIAL, a.status());
        assertEquals(missing.size(), a.missingInteriorSlots().size());
        assertTrue(a.hasOfficialCloseBar(LocalTime.of(16, 0)));
    }

    @Test
    void missingOpeningCandle_isPartial_withTheOfficialClosePresent() {
        SessionAssessment a = classify(RecoveryFixtures.NORMAL, Set.of(LocalTime.of(9, 30)));
        assertEquals(SessionStatus.PARTIAL, a.status());
        assertTrue(a.missingInteriorSlots().contains(LocalTime.of(9, 30)));
        assertTrue(a.missingFinalSlots().isEmpty());
        assertTrue(a.hasOfficialCloseBar(LocalTime.of(16, 0)));
    }

    @Test
    void missingClosingCandle_staysCompleteInsideTheFifteenMinuteWindow_andOfficialCloseIsNull() {
        // Last present open is 15:50. That bar ends at 15:55, five minutes before 16:00.
        // COMPLETE here does not mean the 15:55 candle exists. Do not reclassify this as PARTIAL.
        LocalTime missing = LocalTime.of(15, 55);
        SessionAssessment a = classify(RecoveryFixtures.NORMAL, Set.of(missing));
        assertEquals(SessionStatus.COMPLETE, a.status());
        assertNotEquals(SessionStatus.PARTIAL, a.status());
        assertEquals(List.of(missing), a.missingFinalSlots());
        assertTrue(a.missingInteriorSlots().isEmpty());
        assertFalse(a.hasOfficialCloseBar(LocalTime.of(16, 0)));
        IntradaySessionBars bars = barsExcept(RecoveryFixtures.NORMAL, Set.of(missing));
        assertEquals(SessionStatus.COMPLETE, bars.sessionStatus());
        assertNull(bars.officialSessionClose());
        assertEquals(100 + RecoveryFixtures.slots(RecoveryFixtures.NORMAL).indexOf(LocalTime.of(15, 50)), bars.lastClose(), 1e-9);
    }

    @Test
    void missingFinalSlotsInsideFifteenMinutes_stayComplete() {
        // Last present open is 15:40. The bar ends at 15:45, exactly 15 minutes before 16:00.
        // Gap equal to 15 minutes is still COMPLETE. The tail is listed, not reclassified as PARTIAL.
        Set<LocalTime> missing = Set.of(LocalTime.of(15, 45), LocalTime.of(15, 50), LocalTime.of(15, 55));
        SessionAssessment a = classify(RecoveryFixtures.NORMAL, missing);
        assertEquals(SessionStatus.COMPLETE, a.status());
        assertEquals(List.of(LocalTime.of(15, 45), LocalTime.of(15, 50), LocalTime.of(15, 55)), a.missingFinalSlots());
        assertFalse(a.hasOfficialCloseBar(LocalTime.of(16, 0)));
        IntradaySessionBars bars = barsExcept(RecoveryFixtures.NORMAL, missing);
        assertNull(bars.officialSessionClose());
        assertNotNull(bars.lastClose());
    }

    @Test
    void truncatedSession_isIncomplete_notCompleteOrPartial() {
        List<LocalTime> slots = RecoveryFixtures.slots(RecoveryFixtures.NORMAL);
        Set<LocalTime> missing = slots.stream()
                .filter(t -> !t.isBefore(LocalTime.of(15, 40)))
                .collect(java.util.stream.Collectors.toSet());
        // Last present open is 15:35. The bar ends at 15:40, twenty minutes before 16:00.
        SessionAssessment a = classify(RecoveryFixtures.NORMAL, missing);
        assertEquals(SessionStatus.INCOMPLETE, a.status());
        assertNotEquals(SessionStatus.COMPLETE, a.status());
        assertNotEquals(SessionStatus.PARTIAL, a.status());
        assertFalse(a.hasOfficialCloseBar(LocalTime.of(16, 0)));
        assertFalse(a.usableClosedSession());
        IntradaySessionBars bars = barsExcept(RecoveryFixtures.NORMAL, missing);
        assertEquals(SessionStatus.INCOMPLETE, bars.sessionStatus());
        assertNull(bars.officialSessionClose());
        assertEquals(100 + slots.indexOf(LocalTime.of(15, 35)), bars.lastClose(), 1e-9);
    }

    @Test
    void entireSessionMissing_isIncomplete() {
        SessionAssessment a = BenchmarkFreshness.classifyClosedSession(
                RecoveryFixtures.NORMAL, List.of(), new NyseSessionCalendar());
        assertEquals(SessionStatus.INCOMPLETE, a.status());
        assertEquals(78, a.missingSlots().size());
        assertFalse(a.hasOfficialCloseBar(LocalTime.of(16, 0)));
        assertNull(IntradaySessionBars.from("SPY", List.of(), ZonedDateTime.of(RecoveryFixtures.NORMAL, LocalTime.of(18, 0), NY))
                .officialSessionClose());
    }

    @Test
    void earlyClose_missingFinalBar_officialCloseIsNull_truncatedDayIsIncomplete() {
        LocalTime finalBar = LocalTime.of(12, 55);
        SessionAssessment missingFinal = classify(RecoveryFixtures.EARLY, Set.of(finalBar));
        assertEquals(SessionStatus.COMPLETE, missingFinal.status());
        assertEquals(List.of(finalBar), missingFinal.missingFinalSlots());
        assertFalse(missingFinal.hasOfficialCloseBar(LocalTime.of(13, 0)));
        IntradaySessionBars bars = barsExcept(RecoveryFixtures.EARLY, Set.of(finalBar));
        assertNull(bars.officialSessionClose());
        assertNotNull(bars.lastClose());

        List<LocalTime> slots = RecoveryFixtures.slots(RecoveryFixtures.EARLY);
        Set<LocalTime> tail = slots.stream().filter(t -> !t.isBefore(LocalTime.of(12, 40))).collect(java.util.stream.Collectors.toSet());
        SessionAssessment truncated = classify(RecoveryFixtures.EARLY, tail);
        assertEquals(SessionStatus.INCOMPLETE, truncated.status());
        assertFalse(truncated.hasOfficialCloseBar(LocalTime.of(13, 0)));
    }

    @Test
    void openSession_isNotClassifiedComplete() {
        List<LocalDateTime> opens = RecoveryFixtures.slots(RecoveryFixtures.NORMAL).stream()
                .filter(t -> !t.isAfter(LocalTime.of(10, 0)))
                .map(t -> LocalDateTime.of(RecoveryFixtures.NORMAL, t))
                .toList();
        SessionAssessment a = BenchmarkFreshness.assessEastern(
                opens,
                ZonedDateTime.of(RecoveryFixtures.NORMAL, LocalTime.of(11, 0), NY),
                new NyseSessionCalendar());
        assertTrue(a.inProgress());
        assertNull(a.status());
        assertFalse(a.hasOfficialCloseBar(LocalTime.of(16, 0)));
        assertNotEquals(SessionStatus.COMPLETE, a.status());
    }

    @Test
    void continuityValidator_reportsAGap_andRejectsADuplicateTimestamp() {
        CandleContinuityValidator validator = new CandleContinuityValidator();
        LocalDateTime first = LocalDateTime.of(RecoveryFixtures.NORMAL, LocalTime.of(9, 30));
        LocalDateTime third = LocalDateTime.of(RecoveryFixtures.NORMAL, LocalTime.of(9, 45));
        CandleContinuityValidator.ContinuityResult gap = validator.validate(List.of(bar(first, 10), bar(third, 12)), 5);
        assertFalse(gap.acceptable());
        assertTrue(gap.issues().stream().anyMatch(issue -> issue.contains("Missing")), gap.issues().toString());

        CandleContinuityValidator.ContinuityResult duplicate = validator.validate(List.of(bar(first, 10), bar(first, 99)), 5);
        assertFalse(duplicate.acceptable());
        assertTrue(duplicate.continuityScore() < 100);
    }

    private static void assertSameSlot(int expected, ZonedDateTime et) {
        assertEquals(expected, MarketCalendar.slotOf(et));
        assertEquals(expected, MarketCalendar.slotOf(et.withZoneSameInstant(ZoneOffset.UTC)));
        assertEquals(expected, MarketCalendar.slotOf(et.withZoneSameInstant(TOKYO)));
    }

    private static SessionAssessment classify(LocalDate session, Set<LocalTime> missing) {
        List<LocalDateTime> opens = RecoveryFixtures.slots(session).stream()
                .filter(t -> !missing.contains(t))
                .map(t -> LocalDateTime.of(session, t))
                .toList();
        return BenchmarkFreshness.classifyClosedSession(session, opens, new NyseSessionCalendar());
    }

    private static IntradaySessionBars barsExcept(LocalDate session, Set<LocalTime> missing) {
        return IntradaySessionBars.from(
                "SPY",
                candles(session, t -> !missing.contains(t)),
                ZonedDateTime.of(session, LocalTime.of(18, 0), NY));
    }

    private static List<Candle> candles(LocalDate session, java.util.function.Predicate<LocalTime> include) {
        List<LocalTime> slots = RecoveryFixtures.slots(session);
        List<Candle> out = new ArrayList<>();
        for (LocalTime t : slots) {
            if (include.test(t)) {
                out.add(bar(LocalDateTime.of(session, t), 100 + slots.indexOf(t)));
            }
        }
        return out;
    }

    private static Candle bar(LocalDateTime open, double close) {
        return Candle.builder()
                .symbol("SPY").timeframe("5MIN")
                .open(BigDecimal.valueOf(close)).high(BigDecimal.valueOf(close))
                .low(BigDecimal.valueOf(close)).close(BigDecimal.valueOf(close))
                .volume(1_000L).openTime(open).closeTime(open.plusMinutes(5))
                .build();
    }
}
