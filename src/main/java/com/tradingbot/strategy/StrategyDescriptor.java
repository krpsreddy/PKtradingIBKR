package com.tradingbot.strategy;

import java.util.List;
import java.util.Map;

/** Read-only description of an interchangeable trading algorithm, shown by the selector UIs. */
public record StrategyDescriptor(
        String id,
        String name,
        String category,
        String timeframe,
        String executionSemantics,
        String description,
        String positionBook,
        Map<String, Object> config,
        List<String> notes) {
}