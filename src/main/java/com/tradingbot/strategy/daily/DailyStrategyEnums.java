package com.tradingbot.strategy.daily;

/** Enums shared by daily-strategy signals, orders and positions. */
public final class DailyStrategyEnums {

    private DailyStrategyEnums() {
    }

    public enum SignalType { ENTRY, EXIT }

    public enum SignalStatus { QUEUED, SKIPPED_MAX_POSITIONS }

    public enum OrderSide { BUY, SELL }

    public enum OrderStatus { PENDING_NEXT_OPEN, FILLED, BLOCKED, CANCELLED }

    public enum PositionStatus { OPEN, CLOSED }
}