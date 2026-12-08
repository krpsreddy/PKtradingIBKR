package com.tradingbot.portfolio;

import java.time.Instant;
import java.util.List;

/**
 * Read-only, strategy-labelled views over the existing position stores. Nothing here is persisted:
 * intraday rows come from paper_execution_records, daily-strategy rows from strategy_position.
 */
public final class PortfolioDtos {

    private PortfolioDtos() {
    }

    /** One open position, labelled with the strategy that owns it. {@code key} is unique across strategies. */
    public record PositionRow(String key, String strategyId, String strategyName, String timeframe, String source,
                              Long sourceId, String symbol, String side, int quantity, Double entryPrice, Double mark,
                              String markAsOf, Double marketValue, Double unrealizedPnl, Double unrealizedPct,
                              String openedAt, Integer heldFor, String heldUnit, boolean exitCandidate, String exitOn,
                              String exitReason, String status, boolean actionsAllowed) {
    }

    public record StrategyCount(String strategyId, String name, String timeframe, boolean active, int openPositions) {
    }

    public record PositionsResponse(Instant asOf, String activeStrategyId, String filter, List<StrategyCount> strategies,
                                    int count, List<PositionRow> positions, List<String> warnings) {
    }

    /**
     * Per-strategy P&L. Dollar fields are null when the strategy's store does not record them.
     * {@code realizedPnl} for intraday covers only closed trades with a recorded exit price; see {@code dollarCoverage}.
     */
    public record StrategyPnl(String strategyId, String name, String timeframe, boolean active, String basis,
                              int openPositions, int closedTrades, int wins, int losses, Double winRatePct,
                              Double profitFactor, String profitFactorUnit, Double realizedPnl, Double unrealizedPnl,
                              Double totalPnl, Double realizedR, Double equity, Double initialEquity, Double returnPct,
                              boolean realizedDollarsAvailable, String note, DollarCoverage dollarCoverage) {
    }

    /**
     * How many closed trades have known realized dollars. {@code withoutDollars} trades were closed before
     * exit prices were recorded (or lack a fill price/quantity) and are not reconstructable.
     */
    public record DollarCoverage(int closedTrades, int withDollars, int withoutDollars, Double coveragePct,
                                 Double knownRealizedPnl, Double knownTransactionCosts, String note) {
    }

    /** Sum of the per-strategy dollar figures that exist. Equity bases are not summed. */
    public record CombinedPnl(int openPositions, int closedTrades, double realizedPnl, double unrealizedPnl,
                              double totalPnl, List<String> realizedIncludes, List<String> unrealizedIncludes,
                              String note) {
    }

    public record PnlResponse(Instant asOf, String activeStrategyId, CombinedPnl combined, List<StrategyPnl> byStrategy,
                              List<String> warnings) {
    }
}