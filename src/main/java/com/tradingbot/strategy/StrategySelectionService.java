package com.tradingbot.strategy;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/**
 * Persists which algorithm is active. The default is the existing intraday engine, so a fresh database
 * keeps today's behaviour. Switching notifies {@link StrategySwitchListener}s so the old strategy stops
 * queuing new entries; open positions of every strategy keep being managed by their own strategy.
 */
@Slf4j
@Service
public class StrategySelectionService {

    public static final long SINGLETON_ID = 1L;

    private final StrategySelectionRepository repository;
    private final StrategyRegistry registry;
    private final ObjectProvider<StrategySwitchListener> listeners;
    private final String defaultStrategyId;
    private volatile String cached;

    public StrategySelectionService(StrategySelectionRepository repository,
                                    StrategyRegistry registry,
                                    ObjectProvider<StrategySwitchListener> listeners,
                                    @Value("${strategy.selection.default:" + StrategyIds.INTRADAY + "}") String defaultStrategyId) {
        this.repository = repository;
        this.registry = registry;
        this.listeners = listeners;
        this.defaultStrategyId = registry.contains(defaultStrategyId) ? defaultStrategyId : StrategyIds.INTRADAY;
    }

    public String activeStrategyId() {
        String c = cached;
        if (c != null) {
            return c;
        }
        try {
            String id = repository.findById(SINGLETON_ID)
                    .map(StrategySelectionState::getActiveStrategyId)
                    .filter(registry::contains)
                    .orElse(defaultStrategyId);
            cached = id;
            return id;
        } catch (RuntimeException ex) {
            log.warn("Strategy selection unreadable, using default {}: {}", defaultStrategyId, ex.getMessage());
            return defaultStrategyId;
        }
    }

    public boolean isActive(String strategyId) {
        return strategyId != null && strategyId.equals(activeStrategyId());
    }

    public boolean isIntradayActive() {
        return isActive(StrategyIds.INTRADAY);
    }

    @Transactional
    public synchronized StrategySelectionState select(String strategyId, String changedBy) {
        if (!registry.contains(strategyId)) {
            throw new IllegalArgumentException("Unknown strategy: " + strategyId);
        }
        String from = activeStrategyId();
        StrategySelectionState state = repository.findById(SINGLETON_ID).orElseGet(() -> {
            StrategySelectionState fresh = new StrategySelectionState();
            fresh.setId(SINGLETON_ID);
            return fresh;
        });
        if (strategyId.equals(state.getActiveStrategyId())) {
            cached = strategyId;
            return state;
        }
        state.setPreviousStrategyId(from);
        state.setActiveStrategyId(strategyId);
        state.setChangedAt(Instant.now());
        state.setChangedBy(changedBy == null ? "api" : changedBy);
        repository.save(state);
        cached = strategyId;
        log.info("Active strategy switched {} -> {} by {}", from, strategyId, state.getChangedBy());
        if (!strategyId.equals(from)) {
            listeners.orderedStream().forEach(l -> l.onStrategySwitch(from, strategyId));
        }
        return state;
    }
}