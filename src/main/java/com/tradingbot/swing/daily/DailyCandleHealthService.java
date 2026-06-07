package com.tradingbot.swing.daily;

import com.tradingbot.config.SwingDailyProperties;
import com.tradingbot.ibkr.IBKRClientService;
import com.tradingbot.swing.dto.DailyHealthDto;
import com.tradingbot.swing.loader.DailyHistoryHydrationService;
import com.tradingbot.swing.storage.DailyCandleRepository;
import com.tradingbot.swing.storage.DailyCandleStorageService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class DailyCandleHealthService {

    private final SwingDailyProperties properties;
    private final DailyHistoryHydrationService hydrationService;
    private final DailyCandleStorageService storageService;
    private final DailyCandleRepository repository;
    private final IBKRClientService ibkrClientService;

    public DailyHealthDto health() {
        int target = properties.getTargetTradingDays();
        List<String> watchlist = hydrationService.watchlistSymbols();
        Set<String> loadedSet = new HashSet<>(storageService.symbolsMeetingTarget(target));
        List<String> loaded = watchlist.stream().filter(loadedSet::contains).toList();
        List<String> missing = new ArrayList<>();
        for (String sym : watchlist) {
            if (!loadedSet.contains(sym)) {
                missing.add(sym);
            }
        }
        return new DailyHealthDto(
                properties.isEnabled(),
                target,
                watchlist.size(),
                loaded.size(),
                loaded,
                missing,
                hydrationService.lastRefreshAt() != null
                        ? hydrationService.lastRefreshAt()
                        : repository.findLatestCreatedAt().orElse(null),
                storageService.totalCandles(),
                "IBKR",
                properties.isFinnhubUsable(),
                ibkrClientService.isConnected(),
                hydrationService.isHydrationInProgress()
        );
    }
}
