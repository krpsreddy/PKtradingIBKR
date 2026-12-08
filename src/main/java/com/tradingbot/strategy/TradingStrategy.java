package com.tradingbot.strategy;

/** Common contract for every algorithm that can be chosen in the strategy selector. */
public interface TradingStrategy {

    StrategyDescriptor descriptor();

    default String id() {
        return descriptor().id();
    }
}