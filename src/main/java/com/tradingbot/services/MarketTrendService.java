package com.tradingbot.services;

import com.tradingbot.api.dto.MarketTrendDto;
import com.tradingbot.config.TradingProperties;
import com.tradingbot.indicators.IndicatorCalculationService;
import com.tradingbot.indicators.IndicatorResult;
import com.tradingbot.models.Candle;
import com.tradingbot.repository.CandleRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZonedDateTime;
import java.util.Comparator;
import java.util.List;

@Service
public class MarketTrendService {

    /** Trend token when a benchmark has too few bars or invalid indicators (was "neutral"). */
    public static final String TREND_UNAVAILABLE = "unavailable";

    private final CandleRepository candleRepository;
    private final TradingProperties tradingProperties;
    private final IndicatorCalculationService indicatorCalculationService;
    private final SessionCalendar sessionCalendar;
    private final Clock clock;

    @Autowired
    public MarketTrendService(CandleRepository candleRepository, TradingProperties tradingProperties,
                              IndicatorCalculationService indicatorCalculationService, SessionCalendar sessionCalendar) {
        this(candleRepository, tradingProperties, indicatorCalculationService, sessionCalendar, Clock.systemUTC());
    }

    MarketTrendService(CandleRepository candleRepository, TradingProperties tradingProperties,
                       IndicatorCalculationService indicatorCalculationService, SessionCalendar sessionCalendar, Clock clock) {
        this.candleRepository = candleRepository;
        this.tradingProperties = tradingProperties;
        this.indicatorCalculationService = indicatorCalculationService;
        this.sessionCalendar = sessionCalendar;
        this.clock = clock;
    }

    public MarketTrendDto getMarketTrend() {
        TrendReading spy = resolveTrendFor("SPY");
        TrendReading qqq = resolveTrendFor("QQQ");
        String alignment = BenchmarkFreshness.sessionAlignmentReason(
                "SPY", spy.sessionDate(), "QQQ", qqq.sessionDate());
        if (alignment != null) {
            // Do not combine a stock/benchmark pair from two different trading dates.
            return MarketTrendDto.builder()
                    .spyTrend(TREND_UNAVAILABLE)
                    .qqqTrend(TREND_UNAVAILABLE)
                    .marketAligned(false)
                    .regimeSummary(alignment)
                    .build();
        }
        boolean aligned = "bullish".equals(spy.trend()) && "bullish".equals(qqq.trend());
        return MarketTrendDto.builder()
                .spyTrend(spy.trend())
                .qqqTrend(qqq.trend())
                .marketAligned(aligned)
                .build();
    }

    public boolean isMarketTrendBullish() {
        MarketTrendDto trend = getMarketTrend();
        return "bullish".equals(trend.getSpyTrend()) || "bullish".equals(trend.getQqqTrend());
    }

    private TrendReading resolveTrendFor(String symbol) {
        List<Candle> recent = candleRepository
                .findTop100BySymbolAndTimeframeOrderByOpenTimeDesc(symbol, tradingProperties.getTimeframe());
        if (recent == null || recent.isEmpty()) {
            return TrendReading.unavailable();
        }
        ZonedDateTime now = clock.instant().atZone(SessionCalendar.MARKET_ZONE);
        // JPA candle times are local to the JVM zone; normalise to explicit Eastern wall clock (see CandleTime).
        List<Candle> eastern = recent.stream().map(CandleTime::toEastern).toList();
        LocalDateTime latestOpen = eastern.stream().map(Candle::getOpenTime).max(Comparator.naturalOrder()).orElse(null);
        if (BenchmarkFreshness.staleReasonEastern(latestOpen, now, sessionCalendar) != null) {
            return TrendReading.unavailable();
        }
        LocalDate sessionDate = latestOpen.toLocalDate();
        SessionAssessment assessment = BenchmarkFreshness.assessEastern(
                eastern.stream().map(Candle::getOpenTime).toList(), now, sessionCalendar);
        if (assessment.status() == com.tradingbot.services.SessionStatus.INCOMPLETE) {
            return TrendReading.unavailable();
        }
        List<Candle> candles = eastern
                .stream()
                .sorted(Comparator.comparing(Candle::getOpenTime))
                .filter(c -> sessionCalendar.isRegularSessionBarOpen(MarketTime.toMarketZoned(c.getOpenTime())))
                .toList();
        if (candles.size() < 20) {
            return TrendReading.unavailable();
        }
        IndicatorResult result = indicatorCalculationService.calculateIndicators(candles);
        if (result == null || !result.isValid()) {
            return TrendReading.unavailable();
        }
        if (result.getEma9().compareTo(result.getEma20()) > 0
                && result.getEma20().compareTo(result.getEma50()) > 0) {
            return new TrendReading("bullish", sessionDate);
        }
        if (result.getEma9().compareTo(result.getEma20()) < 0
                && result.getEma20().compareTo(result.getEma50()) < 0) {
            return new TrendReading("bearish", sessionDate);
        }
        return new TrendReading("neutral", sessionDate);
    }

    private record TrendReading(String trend, LocalDate sessionDate) {
        static TrendReading unavailable() {
            return new TrendReading(TREND_UNAVAILABLE, null);
        }
    }
}
