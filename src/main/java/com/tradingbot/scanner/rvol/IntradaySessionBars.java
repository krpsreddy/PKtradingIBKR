package com.tradingbot.scanner.rvol;

import com.tradingbot.models.Candle;
import com.tradingbot.services.BenchmarkFreshness;
import com.tradingbot.services.MarketCalendar;
import com.tradingbot.services.MarketTime;
import com.tradingbot.services.NyseSessionCalendar;
import com.tradingbot.services.SessionAssessment;
import com.tradingbot.services.SessionStatus;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.NavigableMap;
import java.util.TreeMap;

/**
 * Completed regular-session 5-minute bars for one symbol as of a point in time.
 *
 * <p>Expected slots come from {@link MarketCalendar}, which delegates to {@link NyseSessionCalendar}.
 * A holiday has zero slots. An early close has 42. Candle times are Eastern wall clock
 * ({@link MarketTime#toMarketZoned}). Only bars whose 5-minute window has fully ended count.</p>
 *
 * <p>{@link #lastClose()} is the last completed bar of the as-of session. It is the latest available
 * price, not the official close. {@link #officialSessionClose()} returns that close only when the
 * closing bar itself is present. A missing 15:55 (or 12:55 on a 13:00 close) yields null.</p>
 */
public record IntradaySessionBars(
        String symbol,
        NavigableMap<LocalDate, long[]> slotVolumes,
        List<Candle> completedRthBars,
        LocalDate asOfSession,
        int completedBars,
        SessionAssessment session
) {

    private static final NyseSessionCalendar CALENDAR = new NyseSessionCalendar();

    public static IntradaySessionBars empty(String symbol) {
        return new IntradaySessionBars(symbol, new TreeMap<>(), List.of(), null, 0,
                new SessionAssessment(null, null, false, List.of(), List.of(), List.of()));
    }

    public static IntradaySessionBars from(String symbol, List<Candle> candles, ZonedDateTime now) {
        if (candles == null || candles.isEmpty() || now == null) {
            return empty(symbol);
        }
        ZonedDateTime nowEt = now.withZoneSameInstant(MarketTime.MARKET_ZONE);
        List<Candle> rth = new ArrayList<>();
        NavigableMap<LocalDate, long[]> slots = new TreeMap<>();
        for (Candle c : candles) {
            if (c == null || c.getOpenTime() == null) {
                continue;
            }
            ZonedDateTime open = MarketTime.toMarketZoned(c.getOpenTime());
            int slot = MarketCalendar.slotOf(open);
            if (slot < 0 || open.plusMinutes(MarketCalendar.BAR_MINUTES).isAfter(nowEt)) {
                continue;
            }
            LocalDate d = open.toLocalDate();
            int expected = MarketCalendar.sessionBars(d);
            if (expected <= 0 || slot >= expected) {
                continue;
            }
            long[] arr = slots.computeIfAbsent(d, x -> {
                long[] a = new long[expected];
                Arrays.fill(a, -1L);
                return a;
            });
            if (arr[slot] < 0) {
                arr[slot] = c.getVolume() != null ? c.getVolume() : 0L;
                rth.add(c);
            }
        }
        if (slots.isEmpty()) {
            return empty(symbol);
        }
        LocalDate asOf = slots.lastKey();
        long[] last = slots.get(asOf);
        int highest = -1;
        for (int i = last.length - 1; i >= 0; i--) {
            if (last[i] >= 0) {
                highest = i;
                break;
            }
        }
        int k = highest + 1;
        LocalDate today = nowEt.toLocalDate();
        long minutes = Duration.between(today.atTime(MarketCalendar.RTH_OPEN), nowEt.toLocalDateTime()).toMinutes();
        int byClock = (int) Math.max(0, Math.min(MarketCalendar.sessionBars(today), minutes / MarketCalendar.BAR_MINUTES));
        if (asOf.equals(today)) {
            k = Math.min(k, byClock);
        } else if (asOf.isBefore(today) && MarketCalendar.isTradingDay(today) && minutes >= 0) {
            // A trading day has opened and nothing completed is stored for it. Do not keep scoring the prior session.
            // A holiday is not a trading day, so the prior session stays the as-of session.
            asOf = today;
            k = byClock;
        }
        rth.sort(Comparator.comparing(Candle::getOpenTime));
        List<LocalDateTime> opens = new ArrayList<>();
        for (Candle c : rth) {
            opens.add(MarketTime.toMarketZoned(c.getOpenTime()).toLocalDateTime());
        }
        SessionAssessment assessment = BenchmarkFreshness.assessEastern(opens, nowEt, CALENDAR);
        return new IntradaySessionBars(symbol, slots, Collections.unmodifiableList(rth), asOf, k, assessment);
    }

    /** COMPLETE, PARTIAL, or INCOMPLETE when the as-of session is that closed session. Null while it is in progress. */
    public SessionStatus sessionStatus() {
        if (session == null || asOfSession == null || !asOfSession.equals(session.sessionDate())) {
            return null;
        }
        return session.status();
    }

    /** Completed bars of the as-of session, ascending. */
    public List<Candle> sessionBars() {
        if (asOfSession == null) {
            return List.of();
        }
        List<Candle> out = new ArrayList<>();
        for (Candle c : completedRthBars) {
            if (MarketTime.toMarketZoned(c.getOpenTime()).toLocalDate().equals(asOfSession)) {
                out.add(c);
            }
        }
        return out;
    }

    /** Session VWAP from typical price x volume of the as-of session's completed bars, or null. */
    public Double sessionVwap() {
        double pv = 0;
        double vol = 0;
        for (Candle c : sessionBars()) {
            long v = c.getVolume() != null ? c.getVolume() : 0L;
            if (v <= 0 || c.getHigh() == null || c.getLow() == null || c.getClose() == null) {
                continue;
            }
            double typical = (c.getHigh().doubleValue() + c.getLow().doubleValue() + c.getClose().doubleValue()) / 3.0;
            pv += typical * v;
            vol += v;
        }
        return vol > 0 ? pv / vol : null;
    }

    /** Last completed bar of the as-of session, or null when that session has none. */
    public Candle lastCompletedBar() {
        List<Candle> sessionBars = sessionBars();
        return sessionBars.isEmpty() ? null : sessionBars.get(sessionBars.size() - 1);
    }

    /**
     * Close of the last completed bar of the as-of session. This is the latest available price.
     * It is not the official session close. Null when the as-of session has no completed bar.
     */
    public Double lastClose() {
        Candle c = lastCompletedBar();
        BigDecimal close = c != null ? c.getClose() : null;
        return close != null ? close.doubleValue() : null;
    }

    /**
     * Close of the official closing bar (15:55 ET, or 12:55 ET when the calendar close is 13:00).
     * Null when that bar is missing, when the session is still open, and when the session is INCOMPLETE.
     * An earlier bar is never returned in its place. A PARTIAL session still returns this close when the
     * closing bar itself is present.
     */
    public Double officialSessionClose() {
        if (asOfSession == null || session == null) {
            return null;
        }
        LocalTime close = MarketCalendar.closeTime(asOfSession);
        if (!asOfSession.equals(session.sessionDate()) || !session.hasOfficialCloseBar(close)) {
            return null;
        }
        LocalTime officialOpen = close.minusMinutes(MarketCalendar.BAR_MINUTES);
        for (Candle c : sessionBars()) {
            if (!MarketTime.toMarketZoned(c.getOpenTime()).toLocalTime().equals(officialOpen) || c.getClose() == null) {
                continue;
            }
            return c.getClose().doubleValue();
        }
        return null;
    }

    public LocalDateTime lastBarOpen() {
        Candle c = lastCompletedBar();
        return c != null ? c.getOpenTime() : null;
    }

    /** Newest {@code max} completed regular-session bars, ascending. Includes earlier sessions for indicator warm-up. */
    public List<Candle> tail(int max) {
        int n = completedRthBars.size();
        return completedRthBars.subList(Math.max(0, n - max), n);
    }
}
