package com.tradingbot.scanner.session;

import com.tradingbot.scanner.session.CandleFreshnessClassifier.CandleFreshness;
import com.tradingbot.scanner.session.SameTimeRvolCalculator.RvolResult;
import com.tradingbot.scanner.session.SessionVwapCalculator.VwapResult;

import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.util.List;

/**
 * Assembles scanner price, quote, VWAP, and RVOL facts.
 * Ranking weights are not inputs and are not outputs.
 */
public final class ScannerProvenance {

    private ScannerProvenance() {
    }

    public static Facts assess(List<ScannerBar> bars, QuoteObservation quote, ZonedDateTime now) {
        CandleFreshness candle = CandleFreshnessClassifier.classify(bars, quote, now);
        String quoteFreshness = QuoteFreshnessClassifier.classify(quote, now);
        LocalDate vwapSession = vwapSession(now);
        VwapResult vwap = SessionVwapCalculator.calculate(bars, vwapSession);
        RvolResult rvol = SameTimeRvolCalculator.calculate(bars, now);
        return new Facts(
                candle.dataFreshness(),
                candle.priceSource(),
                candle.priceAsOf(),
                candle.evaluationPrice(),
                candle.marketClosed(),
                quoteFreshness,
                vwap.vwap(),
                vwap.status(),
                vwap.reason(),
                rvol.rvol(),
                rvol.status()
        );
    }

    /** The open session, or the most recent completed session. Older sessions are not reused. */
    private static LocalDate vwapSession(ZonedDateTime now) {
        if (UsEquityCalendar.isSessionOpen(now)) {
            return UsEquityCalendar.toEastern(now).toLocalDate();
        }
        return UsEquityCalendar.mostRecentCompletedSession(now);
    }

    public record Facts(
            String dataFreshness,
            String priceSource,
            String priceAsOf,
            Double evaluationPrice,
            boolean marketClosed,
            String quoteFreshness,
            Double vwap,
            String vwapStatus,
            String vwapReason,
            Double rvol,
            String rvolStatus
    ) {
    }
}
