package com.tradingbot.swing.discovery.intelligence;

import com.tradingbot.models.TradingSymbol;
import com.tradingbot.services.TradingSymbolService;
import com.tradingbot.swing.daily.DailyCandle;
import com.tradingbot.swing.daily.trend.DailyBarMath;
import com.tradingbot.swing.daily.trend.DailyTrendComputationEngine;
import com.tradingbot.swing.daily.trend.DailyTrendMetrics;
import com.tradingbot.swing.discovery.DailyDiscoveryDirection;
import com.tradingbot.swing.discovery.DailyForwardReturnEngine;
import com.tradingbot.swing.storage.DailyCandleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.ta4j.core.BarSeries;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class DailyDiscoverySampleMiner {

    private static final int DEFAULT_LOOKBACK = 252;

    private final TradingSymbolService tradingSymbolService;
    private final DailyCandleRepository candleRepository;
    private final DailyTrendComputationEngine trendComputationEngine;
    private final DailyForwardReturnEngine forwardReturnEngine;
    private final DailyBearishSubRegimeClassifier bearishSubRegimeClassifier;

    public List<DailyDiscoverySample> mine(int lookbackDays, DailyDiscoveryDirection direction) {
        int lookback = normalizeDays(lookbackDays);
        LocalDate cutoff = LocalDate.now().minusDays(lookback + 30L);
        Map<String, String> sectorBySymbol = tradingSymbolService.findScanEnabled().stream()
                .collect(Collectors.toMap(s -> s.getSymbol().toUpperCase(),
                        s -> s.getSector() != null ? s.getSector() : "UNKNOWN",
                        (a, b) -> a));

        List<DailyCandle> spyCandles = candleRepository.findBySymbolOrderByDateAsc("SPY");
        List<DailyCandle> qqqCandles = candleRepository.findBySymbolOrderByDateAsc("QQQ");

        List<DailyDiscoverySample> samples = new ArrayList<>();
        for (TradingSymbol ts : tradingSymbolService.findScanEnabled()) {
            String sym = ts.getSymbol().toUpperCase();
            if ("SPY".equals(sym) || "QQQ".equals(sym)) {
                continue;
            }
            List<DailyCandle> candles = candleRepository.findBySymbolOrderByDateAsc(sym);
            if (candles.size() < 60) {
                continue;
            }
            LocalDate lastEval = candles.get(candles.size() - 1).getDate()
                    .minusDays(DailyForwardReturnEngine.DEFAULT_HOLD_DAYS + 5L);
            for (DailyCandle bar : candles) {
                LocalDate asOf = bar.getDate();
                if (asOf.isBefore(cutoff) || asOf.isAfter(lastEval)) {
                    continue;
                }
                List<DailyCandle> through = candles.stream()
                        .filter(c -> !c.getDate().isAfter(asOf))
                        .toList();
                DailyTrendMetrics metrics = trendComputationEngine.computeAsOf(sym, candles, spyCandles, qqqCandles, asOf);
                if (!metrics.valid()) {
                    continue;
                }
                String baseRegime = metrics.regime().name();
                BarSeries series = DailyBarMath.toSeries(through);
                BigDecimal ema50Slope = DailyBarMath.emaSlopePct(series, 50, 10);
                BigDecimal ema200Slope = DailyBarMath.emaSlopePct(series, 200, 20);
                BigDecimal volExp = DailyBarMath.volumeExpansionRatio(series);
                BigDecimal pullback = DailyBarMath.pullbackToEma20Pct(metrics.close(), metrics.ema20())
                        .multiply(BigDecimal.valueOf(100))
                        .setScale(2, RoundingMode.HALF_UP);
                String maturity = maturityBucket(metrics.week52Position());
                int distScore = DailyBearishSubRegimeClassifier.distributionScore(
                        metrics.week52Position().doubleValue(),
                        metrics.rsVsSpy().doubleValue(),
                        volExp.doubleValue()
                );
                int reclaim = DailyBearishSubRegimeClassifier.reclaimFailureScore(
                        metrics.week52Position().doubleValue(),
                        pullback.doubleValue() / 100.0,
                        metrics.persistenceScore()
                );
                int breakdown = DailyBearishSubRegimeClassifier.breakdownPersistenceScore(
                        ema50Slope.doubleValue(),
                        metrics.persistenceScore()
                );

                String regime = baseRegime;
                if (direction == DailyDiscoveryDirection.BEARISH) {
                    regime = bearishSubRegimeClassifier.refineBearishFamily(
                            baseRegime,
                            metrics.week52Position(),
                            metrics.rsVsSpy(),
                            ema50Slope,
                            volExp,
                            pullback,
                            metrics.atrPct(),
                            metrics.persistenceScore(),
                            maturity
                    );
                }

                if (!direction.matchesRegime(regime)) {
                    continue;
                }

                DailyForwardReturnEngine.ForwardOutcome outcome = forwardReturnEngine.forwardOutcome(
                        candles, asOf, DailyForwardReturnEngine.DEFAULT_HOLD_DAYS);
                if (!outcome.valid()) {
                    continue;
                }
                boolean win = direction == DailyDiscoveryDirection.BULLISH
                        ? outcome.bullishWin()
                        : outcome.bearishWin();

                samples.add(new DailyDiscoverySample(
                        sym,
                        asOf,
                        regime,
                        regime + "_CLUSTER_01",
                        sectorBySymbol.getOrDefault(sym, "UNKNOWN"),
                        maturity,
                        metrics.trendScore(),
                        metrics.persistenceScore(),
                        metrics.rsScore(),
                        metrics.emaAlignmentScore(),
                        metrics.atrPct(),
                        metrics.rsVsSpy(),
                        metrics.rsVsQqq(),
                        metrics.week52Position(),
                        pullback,
                        ema50Slope,
                        ema200Slope,
                        volExp,
                        distScore,
                        reclaim,
                        breakdown,
                        outcome.returnPct().doubleValue() * 100,
                        outcome.holdDays(),
                        win
                ));
            }
        }
        return samples;
    }

    public static String maturityBucket(BigDecimal week52) {
        double p = week52.doubleValue();
        if (p < 35) return "EARLY";
        if (p > 80) return "LATE";
        if (p > 55) return "MATURE";
        return "MID";
    }

    private static int normalizeDays(int days) {
        if (days <= 7) return 7;
        if (days <= 30) return 30;
        if (days <= 90) return 90;
        return DEFAULT_LOOKBACK;
    }
}
