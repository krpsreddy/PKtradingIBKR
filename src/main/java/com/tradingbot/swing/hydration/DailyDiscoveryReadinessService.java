package com.tradingbot.swing.hydration;

import com.tradingbot.config.SwingDailyProperties;
import com.tradingbot.services.TradingSymbolService;
import com.tradingbot.swing.dto.DailyHydrationDtos;
import com.tradingbot.swing.storage.DailyCandleStorageService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class DailyDiscoveryReadinessService {

    private final SwingDailyProperties properties;
    private final TradingSymbolService tradingSymbolService;
    private final DailyCandleStorageService storageService;

    public DailyHydrationDtos.DailyDiscoveryReadinessDto readiness() {
        int minCandles = properties.getDiscoveryReadyMinCandles();
        List<String> symbols = watchlistSymbols();
        int ready = 0;
        for (String sym : symbols) {
            if (storageService.countForSymbol(sym) >= minCandles) {
                ready++;
            }
        }
        int total = symbols.size();
        int pending = Math.max(0, total - ready);
        double pct = total == 0 ? 0.0 : round1(100.0 * ready / total);
        return new DailyHydrationDtos.DailyDiscoveryReadinessDto(ready, pending, total, pct, minCandles);
    }

    public boolean isHistoryReady(String symbol) {
        return storageService.countForSymbol(symbol.toUpperCase()) >= properties.getDiscoveryReadyMinCandles();
    }

    private List<String> watchlistSymbols() {
        return tradingSymbolService.findScanEnabled().stream()
                .map(s -> s.getSymbol().toUpperCase())
                .distinct()
                .toList();
    }

    private static double round1(double v) {
        return Math.round(v * 10.0) / 10.0;
    }
}
