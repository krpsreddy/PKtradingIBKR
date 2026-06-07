package com.tradingbot.swing.dto;

import java.time.LocalDateTime;
import java.util.List;

public final class DailyHydrationDtos {

    private DailyHydrationDtos() {
    }

    public record DailyHydrationStatusDto(
            boolean enabled,
            int targetTradingDays,
            int discoveryReadyMinCandles,
            int watchlistSize,
            int symbolsReady,
            String loadingSymbol,
            boolean hydrationInProgress,
            LocalDateTime lastRefreshAt,
            DailyHydrationJobDto activeJob,
            List<DailyHydrationRowDto> rows
    ) {
    }

    public record DailyHydrationRowDto(
            String symbol,
            long candleCount,
            int targetDays,
            String historyLabel,
            boolean historyComplete,
            boolean dailyHistoryReady,
            String status,
            String statusDetail,
            String source,
            String lastError
    ) {
    }

    public record DailyHydrationLoadResultDto(
            String symbol,
            boolean accepted,
            String message,
            long candleCount,
            String status
    ) {
    }

    public record DailyHydrationJobDto(
            String jobId,
            String status,
            int totalSymbols,
            int completedSymbols,
            int failedSymbols,
            LocalDateTime startedAt,
            LocalDateTime completedAt,
            String currentSymbol,
            long currentSymbolCandleCount,
            int targetTradingDays,
            double progressPct,
            int remainingSymbols,
            boolean cancelRequested,
            String lastError
    ) {
    }

    public record DailyBulkStartResultDto(
            boolean started,
            String message,
            String jobId
    ) {
    }

    public record DailyBulkCancelResultDto(
            boolean cancelled,
            String message
    ) {
    }

    public record DailyDiscoveryReadinessDto(
            int symbolsReady,
            int symbolsPending,
            int totalSymbols,
            double readyPct,
            int minCandlesRequired
    ) {
    }
}
