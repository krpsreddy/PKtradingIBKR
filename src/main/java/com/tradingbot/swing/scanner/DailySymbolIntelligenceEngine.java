package com.tradingbot.swing.scanner;

import com.tradingbot.models.TradingSymbol;
import com.tradingbot.services.TradingSymbolService;
import com.tradingbot.swing.daily.DailyCandle;
import com.tradingbot.swing.daily.trend.DailyBarMath;
import com.tradingbot.swing.daily.trend.DailyRegimeClassifier;
import com.tradingbot.swing.daily.trend.DailySwingRegime;
import com.tradingbot.swing.daily.trend.DailyTrendComputationEngine;
import com.tradingbot.swing.daily.trend.DailyTrendMetrics;
import com.tradingbot.swing.discovery.DailyDiscoveryDirection;
import com.tradingbot.swing.discovery.intelligence.DailyBearishSubRegimeClassifier;
import com.tradingbot.swing.discovery.intelligence.DailyDiscoverySampleMiner;
import com.tradingbot.swing.intelligence.DailySymbolIntelligenceService;
import com.tradingbot.swing.intelligence.RegimeHistoricalEvidence;
import com.tradingbot.swing.intelligence.SwingGradeEngine;
import com.tradingbot.swing.storage.DailyCandleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.ta4j.core.BarSeries;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Component
@RequiredArgsConstructor
public class DailySymbolIntelligenceEngine {

    private static final int MIN_CANDLES = 60;

    private final TradingSymbolService tradingSymbolService;
    private final DailyCandleRepository candleRepository;
    private final DailyTrendComputationEngine trendComputationEngine;
    private final DailyRegimeClassifier regimeClassifier;
    private final DailySymbolIntelligenceService symbolIntelligenceService;
    private final DailySwingRankingEngine rankingEngine;
    private final DailyLongGradeEngine longGradeEngine;
    private final DailyShortGradeEngine shortGradeEngine;
    private final EntryIntelligenceEngine entryIntelligenceEngine;
    private final EntryGradeEngine entryGradeEngine;
    private final EntryZoneEngine entryZoneEngine;
    private final PutEntryZoneEngine putEntryZoneEngine;

    public List<DailySwingOpportunity> evaluateAll() {
        List<DailySwingOpportunity> rows = new ArrayList<>();
        for (TradingSymbol ts : tradingSymbolService.findScanEnabled()) {
            if (ts.getSymbol() == null || ts.getSymbol().isBlank()) {
                continue;
            }
            String sym = ts.getSymbol().toUpperCase();
            if ("SPY".equals(sym) || "QQQ".equals(sym)) {
                continue;
            }
            evaluate(sym, ts.getSector()).ifPresent(rows::add);
        }
        return rows;
    }

    public java.util.Optional<DailySwingOpportunity> evaluate(String symbol, String sector) {
        String sym = symbol.toUpperCase();
        List<DailyCandle> candles = candleRepository.findBySymbolOrderByDateAsc(sym);
        if (candles.size() < MIN_CANDLES) {
            return java.util.Optional.empty();
        }

        DailyTrendMetrics m = trendComputationEngine.compute(sym, null, null);
        if (!m.valid()) {
            return java.util.Optional.empty();
        }

        BarSeries series = DailyBarMath.toSeries(candles);
        double ema50Slope = DailyBarMath.emaSlopePct(series, 50, 10).doubleValue();
        double volExp = DailyBarMath.volumeExpansionRatio(series).doubleValue();
        double pullbackFrac = DailyBarMath.pullbackToEma20Pct(m.close(), m.ema20()).doubleValue();
        double distEma20Pct = pctDistance(m.close(), m.ema20());
        double distEma50Pct = pctDistance(m.close(), m.ema50());
        boolean belowEma50 = m.close().compareTo(m.ema50()) < 0;
        String maturity = DailyDiscoverySampleMiner.maturityBucket(m.week52Position());

        int distScore = DailyBearishSubRegimeClassifier.distributionScore(
                m.week52Position().doubleValue(),
                m.rsVsSpy().doubleValue(),
                volExp
        );
        int reclaim = DailyBearishSubRegimeClassifier.reclaimFailureScore(
                m.week52Position().doubleValue(),
                pullbackFrac,
                m.persistenceScore()
        );
        int breakdown = DailyBearishSubRegimeClassifier.breakdownPersistenceScore(
                ema50Slope,
                m.persistenceScore()
        );
        int persistDecay = Math.max(0, 100 - m.persistenceScore());

        DailySwingRegime regime = regimeClassifier.applyExtensionOverrides(
                m.regime(), distEma20Pct, m.persistenceScore(), m.rsScore());
        boolean bullish = !DailyDiscoveryDirection.isBearishRegime(regime.name());
        DailyDiscoveryDirection histDir = bullish ? DailyDiscoveryDirection.BULLISH : DailyDiscoveryDirection.BEARISH;
        RegimeHistoricalEvidence hist = symbolIntelligenceService.evidenceFor(regime.name(), histDir);

        int longRank = rankingEngine.longRankScore(
                hist.winRate(), hist.avgReturnPct(), m.rsScore(), m.persistenceScore());
        int shortRank = rankingEngine.shortRankScore(breakdown, reclaim, distScore, persistDecay);

        DailyLongGrade longGrade = longGradeEngine.grade(
                regime, hist, m.rsScore(), m.persistenceScore(), m.trendScore(), longRank);
        DailyShortGrade shortGrade = shortGradeEngine.grade(regime, hist.winRate(), shortRank, breakdown, reclaim);

        var conflict = SwingGradeEngine.bearishConflict(regime, m.rsScore(), m.persistenceScore());
        double contProb = bullish ? hist.winRate() : hist.winRate();
        EntryAnalysisInput entryIn = new EntryAnalysisInput(
                regime,
                m.trendScore(),
                m.persistenceScore(),
                m.rsScore(),
                maturity,
                contProb,
                distEma20Pct,
                distEma50Pct,
                volExp,
                persistDecay,
                distScore,
                breakdown,
                reclaim,
                conflict,
                belowEma50,
                hist.winRate(),
                hist.avgReturnPct()
        );
        EntryQualityResult entry = entryIntelligenceEngine.analyze(entryIn, bullish);
        String riskLevel = EntryIntelligenceEngine.riskLevel(entry.riskQualityScore());
        EntryGrade longEntryGrade = bullish
                ? entryGradeEngine.gradeLong(
                entry.longEntryState(), entry.entryQualityScore(), distEma20Pct, riskLevel)
                : EntryGrade.ENTRY_D;
        EntryGrade putEntryGrade = bullish
                ? EntryGrade.ENTRY_D
                : entryGradeEngine.gradePut(entry.putEntryState(), entry.entryQualityScore());
        int confidence = confidenceScore(hist.sampleCount(), hist.winRate());

        double atrPct = m.atrPct() != null ? m.atrPct().doubleValue() : 2.5;
        EntryZoneInput zoneIn = new EntryZoneInput(
                m.close(), m.ema20(), m.ema50(), m.atr(), atrPct,
                regime, entry.longEntryState(), m.persistenceScore(), m.rsScore(),
                entry.trendQualityScore(), entry.entryQualityScore(),
                distEma20Pct, hist.avgReturnPct(), hist.avgHoldDays(), hist.winRate()
        );
        PutEntryZoneInput putZoneIn = new PutEntryZoneInput(
                m.close(), m.ema20(), m.ema50(), m.atr(), atrPct,
                regime, entry.putEntryState(), breakdown,
                distEma20Pct, hist.avgReturnPct(), hist.avgHoldDays(), hist.winRate()
        );
        SwingTradePlan longPlan = bullish
                ? entryZoneEngine.plan(zoneIn)
                : SwingTradePlan.empty();
        SwingTradePlan putPlan = bullish
                ? SwingTradePlan.empty()
                : putEntryZoneEngine.plan(putZoneIn);

        return java.util.Optional.of(new DailySwingOpportunity(
                sym,
                regime.name(),
                lifecycleFor(regime, bullish),
                longGrade,
                shortGrade,
                m.rsScore(),
                m.persistenceScore(),
                maturity,
                round1(hist.winRate()),
                round1(hist.avgReturnPct()),
                round1(hist.avgHoldDays()),
                round1(contProb),
                confidence,
                longRank,
                shortRank,
                breakdown,
                reclaim,
                distScore,
                persistDecay,
                regimeClassifier.summarize(regime, m),
                sector != null ? sector : "—",
                m.asOfDate(),
                entry.longEntryState(),
                longEntryGrade,
                entry.putEntryState(),
                putEntryGrade,
                entry.trendQualityScore(),
                entry.entryQualityScore(),
                entry.riskQualityScore(),
                entry.finalRankScore(),
                round1(distEma20Pct),
                round1(distEma50Pct),
                riskLevel,
                round1(hist.avgReturnPct()),
                longPlan,
                putPlan
        ));
    }

    private static double pctDistance(BigDecimal close, BigDecimal ema) {
        if (close == null || ema == null || ema.compareTo(BigDecimal.ZERO) <= 0) {
            return 0;
        }
        return close.subtract(ema).abs()
                .divide(ema, 6, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100))
                .doubleValue();
    }

    private static String lifecycleFor(DailySwingRegime regime, boolean bullish) {
        if (!bullish) {
            return switch (regime) {
                case ROLL_OVER -> "ROLL_OVER → breakdown";
                case FAILED_TREND -> "FAILED_TREND → defensive";
                case DISTRIBUTION -> "DISTRIBUTION → weakness";
                case EXHAUSTION -> "EXHAUSTION → fade";
                case CLIMAX_TOP -> "CLIMAX_TOP → reversal risk";
                case LATE_STAGE_FAILURE -> "LATE_FAILURE → exit rallies";
                default -> "BEARISH_MONITOR";
            };
        }
        return switch (regime) {
            case EARLY_TREND -> "EARLY_TREND → base building";
            case HEALTHY_CONTINUATION -> "HEALTHY → hold 2–6 weeks";
            case PULLBACK_CONTINUATION -> "PULLBACK → add on strength";
            case SECOND_LEG -> "SECOND_LEG → acceleration";
            case SWING_BREAKOUT -> "BREAKOUT → 2–6 weeks";
            case EXTENDED -> "EXTENDED → trail stops";
            case PARABOLIC -> "PARABOLIC → avoid chase";
            default -> "SWING_HOLD";
        };
    }

    private static double round1(double v) {
        return Math.round(v * 10.0) / 10.0;
    }

    private static int confidenceScore(int n, double winRate) {
        if (n < 5) {
            return Math.min(40, (int) winRate / 2);
        }
        int base = (int) Math.round(winRate * 0.7 + Math.min(n, 50));
        return Math.max(0, Math.min(100, base));
    }
}
