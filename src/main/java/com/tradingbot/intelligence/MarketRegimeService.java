package com.tradingbot.intelligence;

import com.tradingbot.config.TradingProperties;
import com.tradingbot.indicators.IndicatorCalculationService;
import com.tradingbot.indicators.IndicatorResult;
import com.tradingbot.intelligence.dto.MarketRegimeDto;
import com.tradingbot.models.Candle;
import com.tradingbot.repository.CandleRepository;
import com.tradingbot.services.BenchmarkFreshness;
import com.tradingbot.services.CandleTime;
import com.tradingbot.services.MarketTime;
import com.tradingbot.services.SessionAssessment;
import com.tradingbot.services.SessionCalendar;
import com.tradingbot.services.SessionStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

@Service
@RequiredArgsConstructor
public class MarketRegimeService {

    static final int MIN_RTH_BARS = 20;

    private final CandleRepository candleRepository;
    private final TradingProperties tradingProperties;
    private final IndicatorCalculationService indicatorCalculationService;
    private final SessionCalendar sessionCalendar;

    private final AtomicReference<CachedRegime> cache = new AtomicReference<>();

    public MarketRegimeDto getRegime() {
        CachedRegime cached = cache.get();
        if (cached != null && !cached.isExpired()) {
            return cached.dto();
        }
        MarketRegimeDto dto = compute();
        cache.set(new CachedRegime(dto, System.currentTimeMillis()));
        return dto;
    }

    public boolean isChoppy() {
        return getRegime().isChoppy();
    }

    public boolean supportsBullishBreakouts() {
        String regime = getRegime().getRegime();
        return "TRENDING_BULL".equals(regime) || "RISK_ON".equals(regime);
    }

    public boolean supportsBearishBreakdowns() {
        String regime = getRegime().getRegime();
        return "TRENDING_BEAR".equals(regime) || "RISK_OFF".equals(regime);
    }

    private MarketRegimeDto compute() {
        return compute(MarketTime.now());
    }

    /** Package-private for tests. */
    MarketRegimeDto compute(ZonedDateTime now) {
        IndexSnapshot spy = indexSnapshot("SPY", now);
        IndexSnapshot qqq = indexSnapshot("QQQ", now);

        List<String> unavailable = new ArrayList<>();
        if (!spy.available()) unavailable.add("SPY: " + spy.reason());
        if (!qqq.available()) unavailable.add("QQQ: " + qqq.reason());
        if (!unavailable.isEmpty()) {
            // Never fall back to a neutral/risk-off reading when a required benchmark is missing, stale, or INCOMPLETE.
            return unavailable(spy, qqq, unavailable);
        }
        String alignment = BenchmarkFreshness.sessionAlignmentReason(
                "SPY", spy.sessionDate(), "QQQ", qqq.sessionDate());
        if (alignment != null) {
            // A benchmark pair used together must be the same trading date. Do not mix Friday's QQQ with Monday's SPY.
            return unavailable(spy, qqq, List.of(alignment));
        }

        String spyTrend = spy.trend();
        String qqqTrend = qqq.trend();
        boolean riskOn = spy.aboveVwap && qqq.aboveVwap && spy.rvol >= 1.0;
        boolean riskOff = !spy.aboveVwap && !qqq.aboveVwap;
        boolean choppy = spy.chop || qqq.chop;
        boolean lowMom = spy.rvol < 0.9 && qqq.rvol < 0.9;

        String regime;
        if (choppy) {
            regime = "CHOPPY";
        } else if ("bullish".equals(spyTrend) && "bullish".equals(qqqTrend) && riskOn) {
            regime = "TRENDING_BULL";
        } else if ("bearish".equals(spyTrend) && "bearish".equals(qqqTrend)) {
            regime = "TRENDING_BEAR";
        } else if (riskOn) {
            regime = "RISK_ON";
        } else if (riskOff) {
            regime = "RISK_OFF";
        } else if (lowMom) {
            regime = "LOW_MOMENTUM";
        } else {
            regime = "CHOPPY";
        }

        List<String> missing = new ArrayList<>();
        String sessionStatus = closedSessionStatus(spy.assessment(), qqq.assessment(), missing);
        return MarketRegimeDto.builder()
                .regime(regime)
                .spyTrend(spyTrend)
                .qqqTrend(qqqTrend)
                .riskOn(riskOn)
                .choppy(choppy)
                .summary(regime.replace('_', ' '))
                .sessionDate(spy.sessionDate())
                .sessionStatus(sessionStatus)
                .missingSlots(List.copyOf(missing))
                .officialCloseAvailable(officialCloseAvailable(spy.assessment(), qqq.assessment()))
                .build();
    }

    private static MarketRegimeDto unavailable(IndexSnapshot spy, IndexSnapshot qqq, List<String> unavailable) {
        return MarketRegimeDto.builder()
                .regime(MarketRegimeDto.MARKET_DATA_UNAVAILABLE)
                .spyTrend(spy.trend())
                .qqqTrend(qqq.trend())
                .riskOn(false)
                .choppy(false)
                .summary("Market data unavailable - " + String.join("; ", unavailable))
                .dataStatus(MarketRegimeDto.MARKET_DATA_UNAVAILABLE)
                .unavailableBenchmarks(List.copyOf(unavailable))
                .build();
    }

    /**
     * COMPLETE or PARTIAL only when both benchmarks describe the same already-closed session.
     * In progress returns null so the open session is never called COMPLETE.
     * PARTIAL if either side has interior gaps. A COMPLETE result can still list missing final slots.
     * INCOMPLETE never arrives here.
     */
    private static String closedSessionStatus(SessionAssessment spy, SessionAssessment qqq, List<String> missing) {
        if (spy == null || qqq == null || spy.inProgress() || qqq.inProgress()) {
            return null;
        }
        if (spy.status() == null || qqq.status() == null) {
            return null;
        }
        appendMissing(missing, "SPY", spy.missingSlots());
        appendMissing(missing, "QQQ", qqq.missingSlots());
        if (spy.status() == SessionStatus.PARTIAL || qqq.status() == SessionStatus.PARTIAL) {
            return SessionStatus.PARTIAL.name();
        }
        return SessionStatus.COMPLETE.name();
    }

    /**
     * The official close exists only when both sides have the closing bar. Trend may still be computed
     * from the bars that are present. The last present bar is not a substitute for this close.
     */
    private boolean officialCloseAvailable(SessionAssessment spy, SessionAssessment qqq) {
        if (spy == null || qqq == null || spy.inProgress() || qqq.inProgress() || spy.sessionDate() == null) {
            return false;
        }
        if (!spy.sessionDate().equals(qqq.sessionDate())) {
            return false;
        }
        java.time.LocalTime close = sessionCalendar.closeTime(spy.sessionDate());
        return spy.hasOfficialCloseBar(close) && qqq.hasOfficialCloseBar(close);
    }

    private static void appendMissing(List<String> out, String symbol, List<LocalTime> slots) {
        for (LocalTime slot : slots) {
            out.add(symbol + " " + slot);
        }
    }

    private IndexSnapshot indexSnapshot(String symbol, ZonedDateTime now) {
        List<Candle> recent = candleRepository
                .findTop100BySymbolAndTimeframeOrderByOpenTimeDesc(symbol, tradingProperties.getTimeframe());
        if (recent == null || recent.isEmpty()) {
            return IndexSnapshot.unavailable("no 5-min bars");
        }
        // Candle times from JPA are local to the JVM zone; normalise once to explicit Eastern wall clock
        // (also what IndicatorCalculationService expects), so nothing below depends on the JVM/OS zone.
        List<Candle> eastern = recent.stream().map(CandleTime::toEastern).toList();
        LocalDateTime latestOpen = eastern.stream()
                .map(Candle::getOpenTime)
                .max(Comparator.naturalOrder())
                .orElse(null);
        String stale = BenchmarkFreshness.staleReasonEastern(latestOpen, now, sessionCalendar);
        if (stale != null) {
            return IndexSnapshot.unavailable(stale);
        }
        List<LocalDateTime> opens = eastern.stream().map(Candle::getOpenTime).toList();
        SessionAssessment assessment = BenchmarkFreshness.assessEastern(opens, now, sessionCalendar);
        if (assessment.status() == SessionStatus.INCOMPLETE) {
            return IndexSnapshot.unavailable("incomplete session " + assessment.sessionDate()
                    + (assessment.missingSlots().isEmpty() ? "" : " missing " + assessment.missingSlots()));
        }
        LocalDate sessionDate = latestOpen.toLocalDate();
        List<Candle> candles = eastern
                .stream()
                .filter(c -> sessionCalendar.isRegularSessionBarOpen(MarketTime.toMarketZoned(c.getOpenTime())))
                .sorted(Comparator.comparing(Candle::getOpenTime))
                .toList();
        if (candles.size() < MIN_RTH_BARS) {
            return IndexSnapshot.unavailable(candles.size() + " RTH 5-min bars (need " + MIN_RTH_BARS + ")");
        }
        IndicatorResult ind = indicatorCalculationService.calculateIndicators(candles, 20);
        if (ind == null || !ind.isValid()) {
            return IndexSnapshot.unavailable("indicators invalid");
        }
        String trend = "neutral";
        if (ind.getEma9().compareTo(ind.getEma20()) > 0 && ind.getEma20().compareTo(ind.getEma50()) > 0) {
            trend = "bullish";
        } else if (ind.getEma9().compareTo(ind.getEma20()) < 0 && ind.getEma20().compareTo(ind.getEma50()) < 0) {
            trend = "bearish";
        }
        boolean aboveVwap = ind.getClose().compareTo(ind.getVwap()) > 0;
        double rvol = ind.getRelativeVolume() != null ? ind.getRelativeVolume().doubleValue() : 0;
        boolean chop = isChopRange(candles, ind.getClose());
        return new IndexSnapshot(true, null, trend, aboveVwap, rvol, chop, sessionDate, assessment);
    }

    private boolean isChopRange(List<Candle> candles, BigDecimal close) {
        if (candles.size() < 6 || close.compareTo(BigDecimal.ZERO) <= 0) {
            return false;
        }
        int end = candles.size() - 1;
        int start = Math.max(0, end - 5);
        BigDecimal maxHigh = null;
        BigDecimal minLow = null;
        for (int idx = start; idx <= end; idx++) {
            Candle c = candles.get(idx);
            maxHigh = maxHigh == null ? c.getHigh() : maxHigh.max(c.getHigh());
            minLow = minLow == null ? c.getLow() : minLow.min(c.getLow());
        }
        if (maxHigh == null || minLow == null) {
            return false;
        }
        BigDecimal rangePct = maxHigh.subtract(minLow).divide(close, 4, RoundingMode.HALF_UP);
        return rangePct.compareTo(BigDecimal.valueOf(tradingProperties.getRegimeChopRangePct())) < 0;
    }

    private record IndexSnapshot(boolean available, String reason, String trend, boolean aboveVwap, double rvol,
                                 boolean chop, LocalDate sessionDate, SessionAssessment assessment) {
        static IndexSnapshot unavailable(String reason) {
            return new IndexSnapshot(false, reason, "unavailable", false, 0, false, null, null);
        }
    }

    private record CachedRegime(MarketRegimeDto dto, long fetchedAt) {
        boolean isExpired() {
            return System.currentTimeMillis() - fetchedAt > 30_000L;
        }
    }
}
