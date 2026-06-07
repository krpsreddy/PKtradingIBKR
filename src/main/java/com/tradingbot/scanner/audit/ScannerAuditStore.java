package com.tradingbot.scanner.audit;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

@Component
public class ScannerAuditStore {

    private static final int MAX_CYCLES = 30;

    private final Map<String, ScannerSymbolAuditEntry> bySymbol = new ConcurrentHashMap<>();
    private final CopyOnWriteArrayList<ScannerCycleTelemetry> cycles = new CopyOnWriteArrayList<>();
    private volatile Map<String, Integer> previousScannerRanks = Map.of();

    public void put(ScannerSymbolAuditEntry entry) {
        if (entry != null && entry.getSymbol() != null) {
            bySymbol.put(entry.getSymbol().toUpperCase(), entry);
        }
    }

    public ScannerSymbolAuditEntry get(String symbol) {
        if (symbol == null) {
            return null;
        }
        return bySymbol.get(symbol.toUpperCase());
    }

    public List<ScannerSymbolAuditEntry> all() {
        return new ArrayList<>(bySymbol.values());
    }

    public void recordCycle(ScannerCycleTelemetry telemetry, Map<String, Integer> newRanks) {
        cycles.add(telemetry);
        while (cycles.size() > MAX_CYCLES) {
            cycles.remove(0);
        }
        previousScannerRanks = Map.copyOf(newRanks);
    }

    public Map<String, Integer> previousScannerRanks() {
        return previousScannerRanks;
    }

    public List<ScannerCycleTelemetry> recentCycles() {
        return Collections.unmodifiableList(new ArrayList<>(cycles));
    }

    public ScannerCycleTelemetry lastCycle() {
        return cycles.isEmpty() ? null : cycles.get(cycles.size() - 1);
    }
}
