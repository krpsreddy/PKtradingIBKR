package com.tradingbot.strategy;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** All selectable algorithms, keyed by id. Ids must be unique. */
@Component
public class StrategyRegistry {

    private final Map<String, TradingStrategy> byId = new LinkedHashMap<>();

    public StrategyRegistry(List<TradingStrategy> strategies) {
        List<TradingStrategy> sorted = new ArrayList<>(strategies);
        sorted.sort(Comparator.comparing((TradingStrategy s) -> !StrategyIds.INTRADAY.equals(s.id()))
                .thenComparing(TradingStrategy::id));
        for (TradingStrategy s : sorted) {
            if (byId.putIfAbsent(s.id(), s) != null) {
                throw new IllegalStateException("Duplicate strategy id " + s.id());
            }
        }
    }

    public boolean contains(String id) {
        return id != null && byId.containsKey(id);
    }

    public Optional<TradingStrategy> find(String id) {
        return Optional.ofNullable(id == null ? null : byId.get(id));
    }

    public List<StrategyDescriptor> descriptors() {
        return byId.values().stream().map(TradingStrategy::descriptor).toList();
    }
}