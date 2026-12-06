package com.tradingbot.scanner.session;

import com.tradingbot.services.MarketTime;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZonedDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/** Session-aware candle freshness. Does not look at quotes. */
public final class CandleFreshnessClassifier {

    public static final Duration OPEN_SESSION_MAX_AGE = Duration.ofMinutes(10);

    public static final String LAST_SESSION_CLOSE = "LAST_SESSION_CLOSE";
    public static final String CURRENT = "CURRENT";
    public static final String DELAYED = "DELAYED";
    public static final String STALE = "STALE";
    public static final String MISSING = "MISSING";
    public static final String LAST_COMPLETED_BAR = "LAST_COMPLETED_BAR";
    public static final String LIVE_TICK = "LIVE_TICK";
    public static final String NONE = "NONE";

    private CandleFreshnessClassifier() {
    }

    public static CandleFreshness classify(List<ScannerBar> bars, QuoteObservation quote, ZonedDateTime now) {
        Optional<ScannerBar> latest = latestRegularBar(bars);
        boolean open = UsEquityCalendar.isSessionOpen(now);
        if (quote != null && isGenuineLiveTick(quote, now)) {
            String asOf = MarketTime.ISO.format(quote.timestamp().atZone(UsEquityCalendar.ET));
            return new CandleFreshness(CURRENT, LIVE_TICK, asOf, quote.price(), false);
        }
        if (latest.isEmpty()) {
            return new CandleFreshness(MISSING, NONE, null, null, !open);
        }
        ScannerBar bar = latest.get();
        ZonedDateTime openAt = MarketTime.toMarketZoned(bar.openTime());
        String asOf = openAt.format(MarketTime.ISO);
        LocalDate session = openAt.toLocalDate();
        if (open) {
            ZonedDateTime barClose = openAt.plusMinutes(5);
            boolean fromToday = session.equals(UsEquityCalendar.toEastern(now).toLocalDate());
            boolean recent = fromToday && !barClose.isAfter(UsEquityCalendar.toEastern(now))
                    && Duration.between(barClose, UsEquityCalendar.toEastern(now)).compareTo(OPEN_SESSION_MAX_AGE) <= 0;
            String freshness = recent ? CURRENT : DELAYED;
            return new CandleFreshness(freshness, LAST_COMPLETED_BAR, asOf, bar.close(), false);
        }
        LocalDate completed = UsEquityCalendar.mostRecentCompletedSession(now);
        String freshness = session.equals(completed) ? LAST_SESSION_CLOSE : STALE;
        return new CandleFreshness(freshness, LAST_COMPLETED_BAR, asOf, bar.close(), true);
    }

    static boolean isGenuineLiveTick(QuoteObservation quote, ZonedDateTime now) {
        if (quote == null || !quote.liveProvenance() || quote.delayed() || quote.price() == null || quote.timestamp() == null) {
            return false;
        }
        if (!UsEquityCalendar.isSessionOpen(now)) {
            return false;
        }
        Duration age = Duration.between(quote.timestamp(), now.toInstant());
        return !age.isNegative() && age.compareTo(QuoteFreshnessClassifier.LIVE_MAX_AGE) <= 0;
    }

    static Optional<ScannerBar> latestRegularBar(List<ScannerBar> bars) {
        if (bars == null || bars.isEmpty()) {
            return Optional.empty();
        }
        return bars.stream()
                .filter(CandleFreshnessClassifier::isRegular)
                .max(Comparator.comparing(ScannerBar::openTime));
    }

    static boolean isRegular(ScannerBar bar) {
        if (bar == null || bar.openTime() == null) {
            return false;
        }
        LocalDateTime open = bar.openTime();
        return UsEquityCalendar.isRegularHoursBar(open.toLocalDate(), open.toLocalTime());
    }

    public record CandleFreshness(
            String dataFreshness,
            String priceSource,
            String priceAsOf,
            Double evaluationPrice,
            boolean marketClosed
    ) {
    }
}
