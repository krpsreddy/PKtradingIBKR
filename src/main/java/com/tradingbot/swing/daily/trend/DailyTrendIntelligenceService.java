package com.tradingbot.swing.daily.trend;

import com.tradingbot.config.SwingDailyProperties;
import com.tradingbot.services.TradingSymbolService;
import com.tradingbot.swing.daily.DailyCandle;
import com.tradingbot.swing.storage.DailyCandleRepository;
import com.tradingbot.swing.scanner.SwingScannerService;
import com.tradingbot.swing.storage.DailyRegimeRepository;
import com.tradingbot.swing.storage.DailyTrendScoreRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

@Slf4j
@Service
@RequiredArgsConstructor
public class DailyTrendIntelligenceService {

    private final SwingDailyProperties properties;
    private final TradingSymbolService tradingSymbolService;
    private final DailyCandleRepository dailyCandleRepository;
    private final DailyTrendComputationEngine computationEngine;
    private final DailyTrendPersistenceService persistenceService;
    private final DailyTrendScoreRepository trendScoreRepository;
    private final DailyRegimeRepository regimeRepository;
    private final ObjectProvider<SwingScannerService> swingScannerProvider;

    public int refreshAll() {
        if (!properties.isEnabled()) {
            return 0;
        }
        List<DailyCandle> spy = dailyCandleRepository.findBySymbolOrderByDateAsc("SPY");
        List<DailyCandle> qqq = dailyCandleRepository.findBySymbolOrderByDateAsc("QQQ");
        List<String> symbols = tradingSymbolService.findScanEnabled().stream()
                .map(s -> s.getSymbol().toUpperCase())
                .distinct()
                .toList();

        AtomicInteger updated = new AtomicInteger();
        for (String sym : symbols) {
            if ("SPY".equals(sym) || "QQQ".equals(sym)) {
                continue;
            }
            DailyTrendMetrics metrics = computationEngine.compute(sym, spy, qqq);
            if (metrics.valid()) {
                persistenceService.persist(metrics);
                updated.incrementAndGet();
            } else if (metrics.stockMetricsAvailable()) {
                persistenceService.persist(metrics); // regime label + warning only
                log.warn("Daily trend for {} partial: {}", sym, metrics.warnings());
            } else {
                log.debug("Skip daily trend for {} — {}", sym, metrics.regimeSummary());
            }
        }
        log.info("Daily trend intelligence refreshed for {}/{} symbols", updated.get(), symbols.size());
        swingScannerProvider.ifAvailable(SwingScannerService::refresh);
        return updated.get();
    }

    public boolean refreshSymbol(String symbol) {
        if (!properties.isEnabled()) {
            return false;
        }
        String sym = symbol.toUpperCase();
        List<DailyCandle> spy = dailyCandleRepository.findBySymbolOrderByDateAsc("SPY");
        List<DailyCandle> qqq = dailyCandleRepository.findBySymbolOrderByDateAsc("QQQ");
        DailyTrendMetrics metrics = computationEngine.compute(sym, spy, qqq);
        if (!metrics.valid()) {
            if (metrics.stockMetricsAvailable()) {
                persistenceService.persist(metrics); // regime label + warning only
                log.warn("Daily trend for {} partial: {}", sym, metrics.warnings());
            } else {
                log.debug("Skip daily trend for {} — {}", sym, metrics.regimeSummary());
            }
            return false;
        }
        persistenceService.persist(metrics);
        return true;
    }

    public LocalDate latestAsOfDate() {
        return trendScoreRepository.findLatestAsOfDate()
                .or(() -> regimeRepository.findLatestAsOfDate())
                .orElse(null);
    }
}
