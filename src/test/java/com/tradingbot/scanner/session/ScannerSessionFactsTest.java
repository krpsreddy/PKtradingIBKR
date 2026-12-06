package com.tradingbot.scanner.session;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ScannerSessionFactsTest {

    @Test
    void saturdayAfterFridayCloseIsLastSessionNotStale() {
        List<ScannerBar> bars = fullSessions(
                LocalDate.of(2026, 12, 4),
                LocalDate.of(2026, 12, 3),
                LocalDate.of(2026, 12, 2),
                LocalDate.of(2026, 12, 1),
                LocalDate.of(2026, 11, 30),
                LocalDate.of(2026, 11, 25)
        );
        ZonedDateTime now = at(LocalDate.of(2026, 12, 5), LocalTime.of(19, 40));
        ScannerProvenance.Facts facts = ScannerProvenance.assess(bars, delayedQuote(now), now);

        assertEquals("LAST_SESSION_CLOSE", facts.dataFreshness());
        assertEquals("LAST_COMPLETED_BAR", facts.priceSource());
        assertEquals("2026-12-04T15:55:00-05:00", facts.priceAsOf());
        assertEquals(10.0, facts.evaluationPrice());
        assertTrue(facts.marketClosed());
        assertEquals("DELAYED", facts.quoteFreshness());
        assertEquals(10.0, facts.vwap());
        assertEquals("AVAILABLE", facts.vwapStatus());
        assertNull(facts.vwapReason());
        assertEquals("AVAILABLE", facts.rvolStatus());
        assertEquals(2.0, facts.rvol());
    }

    @Test
    void candleOlderThanTheLastCompletedSessionStaysStale() {
        List<ScannerBar> bars = List.of(bar(LocalDate.of(2026, 12, 3), LocalTime.of(15, 55), 100L));
        ZonedDateTime now = at(LocalDate.of(2026, 12, 5), LocalTime.of(19, 40));
        ScannerProvenance.Facts facts = ScannerProvenance.assess(bars, null, now);

        assertEquals("STALE", facts.dataFreshness());
        assertEquals("LAST_COMPLETED_BAR", facts.priceSource());
        assertEquals("2026-12-03T15:55:00-05:00", facts.priceAsOf());
        assertEquals("VWAP_UNAVAILABLE", facts.vwapStatus());
        assertEquals("NO_SESSION_BARS", facts.vwapReason());
        assertNull(facts.vwap());
        assertEquals("NO_SESSION", facts.rvolStatus());
        assertNull(facts.rvol());
    }

    @Test
    void overnightUsesThePriorSessionClose() {
        LocalDate monday = LocalDate.of(2026, 12, 7);
        List<ScannerBar> bars = List.of(bar(monday, LocalTime.of(15, 55), 100L));
        ZonedDateTime now = at(LocalDate.of(2026, 12, 8), LocalTime.of(2, 0));
        ScannerProvenance.Facts facts = ScannerProvenance.assess(bars, null, now);

        assertEquals("LAST_SESSION_CLOSE", facts.dataFreshness());
        assertEquals("2026-12-07T15:55:00-05:00", facts.priceAsOf());
        assertTrue(facts.marketClosed());
        assertEquals("MISSING", facts.quoteFreshness());
    }

    @Test
    void thanksgivingDoesNotTreatTheHolidayAsAMissingSession() {
        LocalDate wednesday = LocalDate.of(2026, 11, 25);
        List<ScannerBar> bars = List.of(bar(wednesday, LocalTime.of(15, 55), 100L));
        ZonedDateTime now = at(LocalDate.of(2026, 11, 26), LocalTime.of(11, 0));
        ScannerProvenance.Facts facts = ScannerProvenance.assess(bars, null, now);

        assertEquals("LAST_SESSION_CLOSE", facts.dataFreshness());
        assertEquals("2026-11-25T15:55:00-05:00", facts.priceAsOf());
        assertTrue(facts.marketClosed());
    }

    @Test
    void earlyCloseUsesTheOnePmBarAndIgnoresALaterPrint() {
        LocalDate blackFriday = LocalDate.of(2026, 11, 27);
        List<ScannerBar> bars = List.of(
                bar(blackFriday, LocalTime.of(12, 55), 80L),
                bar(blackFriday, LocalTime.of(15, 55), 999L)
        );
        ZonedDateTime now = at(blackFriday, LocalTime.of(14, 0));
        ScannerProvenance.Facts facts = ScannerProvenance.assess(bars, null, now);

        assertEquals("LAST_SESSION_CLOSE", facts.dataFreshness());
        assertEquals("2026-11-27T12:55:00-05:00", facts.priceAsOf());
        assertEquals(10.0, facts.evaluationPrice());
        assertEquals(10.0, facts.vwap());
    }

    @Test
    void missingCandleDuringAnOpenSessionIsNotAClosedSession() {
        ZonedDateTime now = at(LocalDate.of(2026, 12, 9), LocalTime.of(10, 30));
        ScannerProvenance.Facts facts = ScannerProvenance.assess(List.of(), null, now);

        assertEquals("MISSING", facts.dataFreshness());
        assertEquals("NONE", facts.priceSource());
        assertNull(facts.priceAsOf());
        assertNull(facts.evaluationPrice());
        assertEquals("NO_SESSION", facts.rvolStatus());
        assertEquals("VWAP_UNAVAILABLE", facts.vwapStatus());
        assertEquals("NO_BARS", facts.vwapReason());
        assertEquals(false, facts.marketClosed());
    }

    @Test
    void openSessionFlagsADelayedBarAndKeepsACurrentBar() {
        LocalDate day = LocalDate.of(2026, 12, 9);
        ZonedDateTime late = at(day, LocalTime.of(10, 30));
        ScannerProvenance.Facts delayed = ScannerProvenance.assess(
                List.of(bar(day, LocalTime.of(9, 30), 50L)), null, late);
        assertEquals("DELAYED", delayed.dataFreshness());
        assertEquals("LAST_COMPLETED_BAR", delayed.priceSource());
        assertEquals("2026-12-09T09:30:00-05:00", delayed.priceAsOf());

        ZonedDateTime current = at(day, LocalTime.of(10, 7));
        ScannerProvenance.Facts fresh = ScannerProvenance.assess(
                List.of(bar(day, LocalTime.of(10, 0), 50L)), null, current);
        assertEquals("CURRENT", fresh.dataFreshness());
        assertEquals("LAST_COMPLETED_BAR", fresh.priceSource());
        assertEquals("2026-12-09T10:00:00-05:00", fresh.priceAsOf());
    }

    @Test
    void delayedQuoteStaysDelayedBesideAValidClosedSessionCandle() {
        LocalDate friday = LocalDate.of(2026, 12, 4);
        ZonedDateTime now = at(LocalDate.of(2026, 12, 5), LocalTime.of(19, 40));
        QuoteObservation quote = new QuoteObservation(109.48, now.toInstant(), false, true);
        ScannerProvenance.Facts facts = ScannerProvenance.assess(
                List.of(bar(friday, LocalTime.of(15, 55), 100L)), quote, now);

        assertEquals("LAST_SESSION_CLOSE", facts.dataFreshness());
        assertEquals("DELAYED", facts.quoteFreshness());
        assertEquals("LAST_COMPLETED_BAR", facts.priceSource());
    }

    @Test
    void aDelayedFlagIsNeverLiveEvenWhenTheTimestampIsNew() {
        ZonedDateTime now = at(LocalDate.of(2026, 12, 9), LocalTime.of(10, 0));
        QuoteObservation quote = new QuoteObservation(109.48, now.toInstant(), true, true);
        assertEquals("DELAYED", QuoteFreshnessClassifier.classify(quote, now));

        ScannerProvenance.Facts facts = ScannerProvenance.assess(
                List.of(bar(now.toLocalDate(), LocalTime.of(9, 55), 40L)), quote, now);
        assertEquals("LAST_COMPLETED_BAR", facts.priceSource());
        assertEquals("DELAYED", facts.quoteFreshness());
    }

    @Test
    void genuineLiveTickIsLiveOnlyWhileTheSessionIsOpen() {
        ZonedDateTime now = at(LocalDate.of(2026, 12, 9), LocalTime.of(10, 0));
        QuoteObservation live = new QuoteObservation(111.0, now.toInstant(), true, false);
        ScannerProvenance.Facts open = ScannerProvenance.assess(
                List.of(bar(now.toLocalDate(), LocalTime.of(9, 55), 40L)), live, now);
        assertEquals("LIVE_TICK", open.priceSource());
        assertEquals("LIVE", open.quoteFreshness());
        assertEquals(111.0, open.evaluationPrice());

        ZonedDateTime saturday = at(LocalDate.of(2026, 12, 5), LocalTime.of(19, 40));
        QuoteObservation weekend = new QuoteObservation(111.0, saturday.toInstant(), true, false);
        ScannerProvenance.Facts closed = ScannerProvenance.assess(
                List.of(bar(LocalDate.of(2026, 12, 4), LocalTime.of(15, 55), 40L)), weekend, saturday);
        assertEquals("LAST_COMPLETED_BAR", closed.priceSource());
        assertEquals("DELAYED", closed.quoteFreshness());
    }

    @Test
    void zeroVolumeCandlesDoNotInventVwap() {
        LocalDate friday = LocalDate.of(2026, 12, 4);
        ScannerBar bar = new ScannerBar(LocalDateTime.of(friday, LocalTime.of(15, 55)), 11, 9, 10, 0L);
        ZonedDateTime now = at(LocalDate.of(2026, 12, 5), LocalTime.of(12, 0));
        ScannerProvenance.Facts facts = ScannerProvenance.assess(List.of(bar), null, now);

        assertNull(facts.vwap());
        assertEquals("VWAP_UNAVAILABLE", facts.vwapStatus());
        assertEquals("NO_VOLUME", facts.vwapReason());
        assertEquals("LAST_SESSION_CLOSE", facts.dataFreshness());
    }

    @Test
    void sessionVwapUsesTypicalPriceAndDoesNotCrossSessions() {
        LocalDate friday = LocalDate.of(2026, 12, 4);
        LocalDate thursday = LocalDate.of(2026, 12, 3);
        List<ScannerBar> bars = List.of(
                new ScannerBar(LocalDateTime.of(friday, LocalTime.of(15, 50)), 12, 10, 11, 100L),
                new ScannerBar(LocalDateTime.of(friday, LocalTime.of(15, 55)), 8, 6, 7, 100L),
                new ScannerBar(LocalDateTime.of(thursday, LocalTime.of(15, 55)), 100, 100, 100, 1_000_000L)
        );
        SessionVwapCalculator.VwapResult vwap = SessionVwapCalculator.calculate(bars, friday);
        assertEquals(9.0, vwap.vwap());
        assertEquals("AVAILABLE", vwap.status());
    }

    @Test
    void rvolRequiresFiveCompletePriorSessionsAndIgnoresLabels() {
        LocalDate friday = LocalDate.of(2026, 12, 4);
        List<ScannerBar> thin = new ArrayList<>();
        thin.addAll(fullSession(friday, 200L));
        thin.addAll(fullSession(LocalDate.of(2026, 12, 3), 100L));
        ZonedDateTime closed = at(LocalDate.of(2026, 12, 5), LocalTime.of(18, 0));
        SameTimeRvolCalculator.RvolResult insufficient = SameTimeRvolCalculator.calculate(thin, closed);
        assertEquals("INSUFFICIENT_HISTORY", insufficient.status());
        assertNull(insufficient.rvol());

        List<ScannerBar> enough = fullSessions(
                friday,
                LocalDate.of(2026, 12, 3),
                LocalDate.of(2026, 12, 2),
                LocalDate.of(2026, 12, 1),
                LocalDate.of(2026, 11, 30),
                LocalDate.of(2026, 11, 25)
        );
        SameTimeRvolCalculator.RvolResult available = SameTimeRvolCalculator.calculate(enough, closed);
        assertEquals("AVAILABLE", available.status());
        assertEquals(2.0, available.rvol());
    }

    @Test
    void rvolReportsMissingIntervalsAndNullVolumeWithoutANumber() {
        LocalDate friday = LocalDate.of(2026, 12, 4);
        ZonedDateTime now = at(LocalDate.of(2026, 12, 5), LocalTime.of(18, 0));
        SameTimeRvolCalculator.RvolResult gaps = SameTimeRvolCalculator.calculate(
                List.of(bar(friday, LocalTime.of(15, 55), 100L)), now);
        assertEquals("MISSING_INTERVALS", gaps.status());
        assertNull(gaps.rvol());

        ScannerBar unmeasured = new ScannerBar(
                LocalDateTime.of(friday, LocalTime.of(9, 30)), 11, 9, 10, null);
        ZonedDateTime open = at(friday, LocalTime.of(9, 36));
        SameTimeRvolCalculator.RvolResult missingVolume = SameTimeRvolCalculator.calculate(List.of(unmeasured), open);
        assertEquals("UNAVAILABLE", missingVolume.status());
        assertNull(missingVolume.rvol());
    }

    @Test
    void measuredZeroRvolStaysZero() {
        LocalDate friday = LocalDate.of(2026, 12, 4);
        List<ScannerBar> bars = new ArrayList<>();
        bars.addAll(fullSession(friday, 0L));
        bars.addAll(fullSessions(
                LocalDate.of(2026, 12, 3),
                LocalDate.of(2026, 12, 2),
                LocalDate.of(2026, 12, 1),
                LocalDate.of(2026, 11, 30),
                LocalDate.of(2026, 11, 25)
        ));
        SameTimeRvolCalculator.RvolResult result = SameTimeRvolCalculator.calculate(
                bars, at(LocalDate.of(2026, 12, 5), LocalTime.of(18, 0)));
        assertEquals("AVAILABLE", result.status());
        assertEquals(0.0, result.rvol());
    }

    private static ZonedDateTime at(LocalDate date, LocalTime time) {
        return ZonedDateTime.of(date, time, UsEquityCalendar.ET);
    }

    private static QuoteObservation delayedQuote(ZonedDateTime now) {
        return new QuoteObservation(109.48, Instant.from(now), false, true);
    }

    private static ScannerBar bar(LocalDate date, LocalTime open, Long volume) {
        return new ScannerBar(LocalDateTime.of(date, open), 11, 9, 10, volume);
    }

    private static List<ScannerBar> fullSession(LocalDate date, long volume) {
        List<ScannerBar> bars = new ArrayList<>();
        LocalTime cursor = UsEquityCalendar.OPEN;
        LocalTime close = UsEquityCalendar.sessionClose(date);
        while (cursor.isBefore(close)) {
            bars.add(bar(date, cursor, volume));
            cursor = cursor.plusMinutes(5);
        }
        return bars;
    }

    private static List<ScannerBar> fullSessions(LocalDate... dates) {
        List<ScannerBar> bars = new ArrayList<>();
        for (int i = 0; i < dates.length; i++) {
            long volume = i == 0 ? 200L : 100L;
            bars.addAll(fullSession(dates[i], volume));
        }
        return bars;
    }
}
