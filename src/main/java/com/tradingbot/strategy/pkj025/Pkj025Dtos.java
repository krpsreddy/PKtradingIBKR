package com.tradingbot.strategy.pkj025;

import com.tradingbot.strategy.StrategyDescriptor;
import com.tradingbot.strategy.daily.StrategyOrder;
import com.tradingbot.strategy.daily.StrategyRunState;
import com.tradingbot.strategy.daily.StrategySignal;

import java.time.LocalDate;
import java.util.List;

/** API shapes for the PKJ-025 dashboard and run endpoints. */
public final class Pkj025Dtos {

    private Pkj025Dtos() {
    }

    public record RunReport(String status, String message, List<LocalDate> sessions, int fills, int entriesQueued,
                            int exitsQueued, int skippedMaxPositions, int blocked, List<String> missingCandles,
                            String benchmarkStatus, LocalDate lastEvaluatedSession) {
    }

    public record OpenPositionDto(Long id, String symbol, LocalDate entryDate, double entryPrice, int quantity,
                                  Double lastClose, LocalDate lastMarkDate, double marketValue, double unrealizedPnl,
                                  double unrealizedPct, int sessionsHeld, boolean exitCandidate, String exitReason,
                                  LocalDate exitOn) {
    }

    public record ClosedTradeDto(Long id, String symbol, LocalDate entryDate, double entryPrice, LocalDate exitDate,
                                 double exitPrice, int quantity, String exitReason, double realizedPnl,
                                 double returnPct, Long entryOrderId, Long exitOrderId) {
    }

    public record PerformanceDto(int closedTrades, int wins, int losses, double winRatePct, Double profitFactor,
                                 double realizedPnl, double unrealizedPnl, double expectancy, double equity,
                                 double initialEquity, double returnPct) {
    }

    public record ExposureDto(int openPositions, int maxPositions, double grossMarketValue, double exposurePct,
                              double cash, int pendingEntries, int pendingExits) {
    }

    public record Dashboard(StrategyDescriptor strategy, boolean active, String activeStrategyId,
                            String timeframe, String executionMode, StrategyRunState runState,
                            LocalDate lastSignalSession, List<StrategySignal> currentSignals,
                            List<StrategyOrder> pendingOrders, List<OpenPositionDto> openPositions,
                            List<OpenPositionDto> exitCandidates, List<ClosedTradeDto> closedTrades,
                            PerformanceDto performance, ExposureDto exposure, List<StrategyOrder> recentOrders) {
    }

    public record Evidence(long signals, long orders, long ordersPending, long ordersFilled, long ordersBlocked,
                           long ordersCancelled, long positions, long positionsOpen, long positionsClosed,
                           StrategyRunState runState, String activeStrategyId) {
    }

    /** Benchmark (SPY SMA rising) filter outcome for one session. passed=null when it could not be evaluated. */
    public record BenchmarkSessionDto(LocalDate sessionDate, String benchmarkSymbol, String status, Boolean passed,
                                      Double benchmarkClose, Double sma, Double smaLookback, Integer smaLength,
                                      Integer lookbackSessions, Boolean strategyActive, int blockedSetups,
                                      List<BlockedSetupDto> blocked) {
    }

    /** An eligible entry setup that the benchmark filter blocked (never queued or traded). */
    public record BlockedSetupDto(LocalDate sessionDate, String symbol, Double close, Double rsi, Double smaTrend,
                                  String reason) {
    }
}
