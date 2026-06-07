package com.tradingbot.paper;

import com.tradingbot.config.PaperExecutionProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Phase 239 — manual exit blocks scanner re-entry for a symbol. */
@Service
@RequiredArgsConstructor
public class ManualExitCooldownService {

    private final PaperExecutionProperties properties;
    private final Map<String, Instant> manualExitUntil = new ConcurrentHashMap<>();

    public void recordManualExit(String symbol) {
        if (symbol == null || symbol.isBlank()) {
            return;
        }
        String key = symbol.toUpperCase(Locale.US);
        manualExitUntil.put(key, Instant.now().plusSeconds(cooldownSeconds()));
    }

    public boolean isBlocked(String symbol) {
        if (symbol == null || symbol.isBlank()) {
            return false;
        }
        Instant until = manualExitUntil.get(symbol.toUpperCase(Locale.US));
        return until != null && Instant.now().isBefore(until);
    }

    public long remainingSeconds(String symbol) {
        if (symbol == null) {
            return 0;
        }
        Instant until = manualExitUntil.get(symbol.toUpperCase(Locale.US));
        if (until == null) {
            return 0;
        }
        long sec = until.getEpochSecond() - Instant.now().getEpochSecond();
        return Math.max(0, sec);
    }

    private long cooldownSeconds() {
        int minutes = properties.getManualExitCooldownMinutes();
        return Math.max(1, minutes) * 60L;
    }
}
