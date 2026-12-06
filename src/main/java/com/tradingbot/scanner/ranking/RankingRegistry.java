package com.tradingbot.scanner.ranking;

import com.tradingbot.scanner.contract.RankingAlgorithm;
import com.tradingbot.scanner.contract.RankingInput;
import com.tradingbot.scanner.contract.RankingResult;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Selects a ranking implementation by id. Production scan state stays on dominance-v1. */
@Component
public class RankingRegistry {

    private final Map<String, RankingAlgorithm> algorithms = new ConcurrentHashMap<>();

    public RankingRegistry() {
        register(new DominanceRankingV1());
    }

    public void register(RankingAlgorithm algorithm) {
        algorithms.put(algorithm.id(), algorithm);
    }

    public RankingAlgorithm get(String id) {
        RankingAlgorithm algorithm = algorithms.get(id);
        if (algorithm == null) {
            throw new IllegalArgumentException("Unknown ranking algorithm: " + id);
        }
        return algorithm;
    }

    public RankingResult score(String id, RankingInput input) {
        return get(id).score(input);
    }

    public Map<String, RankingAlgorithm> algorithms() {
        return Collections.unmodifiableMap(algorithms);
    }
}
