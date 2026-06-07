package com.tradingbot.scanner.regime;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;

@Component
public class RegimeDecisionAuditStore {

    private static final int MAX_PER_SYMBOL = 240;

    private final Map<String, Deque<RegimeDecisionSnapshot>> bySymbol = new ConcurrentHashMap<>();

    public void append(RegimeDecisionSnapshot row) {
        if (row == null || row.getSymbol() == null) {
            return;
        }
        String key = row.getSymbol().toUpperCase();
        Deque<RegimeDecisionSnapshot> deque = bySymbol.computeIfAbsent(key, k -> new ConcurrentLinkedDeque<>());
        deque.addLast(row);
        while (deque.size() > MAX_PER_SYMBOL) {
            deque.pollFirst();
        }
    }

    public RegimeDecisionSnapshot latest(String symbol) {
        if (symbol == null) {
            return null;
        }
        Deque<RegimeDecisionSnapshot> deque = bySymbol.get(symbol.toUpperCase());
        return deque == null || deque.isEmpty() ? null : deque.peekLast();
    }

    public List<RegimeDecisionSnapshot> timeline(String symbol) {
        if (symbol == null) {
            return List.of();
        }
        Deque<RegimeDecisionSnapshot> deque = bySymbol.get(symbol.toUpperCase());
        if (deque == null || deque.isEmpty()) {
            return List.of();
        }
        return Collections.unmodifiableList(new ArrayList<>(deque));
    }

    public List<RegimeDecisionSnapshot> latestPerSymbol() {
        List<RegimeDecisionSnapshot> out = new ArrayList<>();
        for (Deque<RegimeDecisionSnapshot> deque : bySymbol.values()) {
            if (!deque.isEmpty()) {
                out.add(deque.peekLast());
            }
        }
        return out;
    }

    /** All buffered ticks (for session-day aggregates). */
    public List<RegimeDecisionSnapshot> allEntries() {
        List<RegimeDecisionSnapshot> out = new ArrayList<>();
        for (Deque<RegimeDecisionSnapshot> deque : bySymbol.values()) {
            out.addAll(deque);
        }
        return out;
    }
}
