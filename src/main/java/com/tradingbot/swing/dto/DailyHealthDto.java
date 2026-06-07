package com.tradingbot.swing.dto;

import java.time.LocalDateTime;
import java.util.List;

public record DailyHealthDto(
        boolean enabled,
        int targetTradingDays,
        int watchlistSize,
        int symbolsLoaded,
        List<String> loadedSymbols,
        List<String> missingSymbols,
        LocalDateTime lastRefreshAt,
        long totalCandles,
        String primaryProvider,
        boolean finnhubConfigured,
        boolean ibkrConnected,
        boolean hydrationInProgress
) {
}
