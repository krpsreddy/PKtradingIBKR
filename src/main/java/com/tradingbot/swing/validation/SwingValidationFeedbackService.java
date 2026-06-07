package com.tradingbot.swing.validation;

import com.tradingbot.swing.intelligence.DailySymbolIntelligenceService;
import com.tradingbot.swing.intelligence.RegimeHistoricalEvidence;
import com.tradingbot.swing.discovery.DailyDiscoveryDirection;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Phase 228H — realized vs historical win-rate feedback for grade confidence.
 */
@Service
@RequiredArgsConstructor
public class SwingValidationFeedbackService {

    private static final double MIN_SAMPLES = 8;
    private static final double GAP_THRESHOLD = 15.0;

    private final SwingPredictionRegistryRepository registryRepository;
    private final DailySymbolIntelligenceService intelligenceService;
    private final SwingValidationAggregationService aggregationService;

    private final Map<String, Double> multiplierCache = new ConcurrentHashMap<>();
    private volatile Instant cacheLoadedAt = Instant.EPOCH;

    public double confidenceMultiplier(String regime) {
        refreshCacheIfStale();
        return multiplierCache.getOrDefault(regime, 1.0);
    }

    public List<SwingValidationDtos.SwingRegimeFeedbackDto> regimeFeedback(int lookbackDays) {
        List<SwingValidationDtos.SwingBucketStatsDto> realized = aggregationService.byRegime(lookbackDays);
        List<SwingValidationDtos.SwingRegimeFeedbackDto> out = new java.util.ArrayList<>();
        for (var bucket : realized) {
            RegimeHistoricalEvidence hist = intelligenceService.evidenceFor(
                    bucket.bucket(), DailyDiscoveryDirection.BULLISH);
            double mult = computeMultiplier(hist.winRate(), bucket.winRate(), bucket.predictions());
            out.add(new SwingValidationDtos.SwingRegimeFeedbackDto(
                    bucket.bucket(), round1(hist.winRate()), bucket.winRate(), mult));
        }
        return out;
    }

    public void refreshCacheIfStale() {
        if (cacheLoadedAt.isAfter(Instant.now().minus(6, ChronoUnit.HOURS))) {
            return;
        }
        synchronized (multiplierCache) {
            if (cacheLoadedAt.isAfter(Instant.now().minus(6, ChronoUnit.HOURS))) {
                return;
            }
            Map<String, Double> next = new HashMap<>();
            for (var bucket : aggregationService.byRegime(90)) {
                RegimeHistoricalEvidence hist = intelligenceService.evidenceFor(
                        bucket.bucket(), DailyDiscoveryDirection.BULLISH);
                next.put(bucket.bucket(), computeMultiplier(
                        hist.winRate(), bucket.winRate(), bucket.predictions()));
            }
            multiplierCache.clear();
            multiplierCache.putAll(next);
            cacheLoadedAt = Instant.now();
        }
    }

    static double computeMultiplier(double historicalWr, double realizedWr, long samples) {
        if (samples < MIN_SAMPLES) {
            return 1.0;
        }
        double gap = historicalWr - realizedWr;
        if (gap >= GAP_THRESHOLD) {
            return Math.max(0.75, 1.0 - (gap - GAP_THRESHOLD) / 100.0);
        }
        if (realizedWr >= historicalWr - 5) {
            return 1.0;
        }
        return 0.92;
    }

    private static double round1(double v) {
        return Math.round(v * 10.0) / 10.0;
    }
}
