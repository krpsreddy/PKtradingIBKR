package com.tradingbot.scanner.pattern;

import com.tradingbot.scanner.contract.PatternDefinition;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Patterns register themselves. Adding one does not edit the others. */
@Component
public class PatternRegistry {

    private final Map<String, PatternDefinition> patterns = new ConcurrentHashMap<>();

    public PatternRegistry() {
        register(new ContinuationPatternV1());
    }

    public void register(PatternDefinition pattern) {
        patterns.put(pattern.id(), pattern);
    }

    public PatternDefinition get(String id) {
        PatternDefinition pattern = patterns.get(id);
        if (pattern == null) {
            throw new IllegalArgumentException("Unknown pattern: " + id);
        }
        return pattern;
    }

    public Map<String, PatternDefinition> patterns() {
        return Collections.unmodifiableMap(patterns);
    }
}
