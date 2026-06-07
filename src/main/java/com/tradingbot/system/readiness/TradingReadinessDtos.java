package com.tradingbot.system.readiness;

import java.util.List;

/** Phase 241 — unified trading readiness API. */
public final class TradingReadinessDtos {

    private TradingReadinessDtos() {
    }

    public record TradingReadinessSnapshot(
            boolean tradingReady,
            boolean ibkrConnected,
            boolean ibkrReady,
            boolean ibkrStreaming,
            boolean scannerRunning,
            boolean scanningEnabled,
            String integrityState,
            boolean allowsExecution,
            String rvolHealthState,
            boolean rvolDataFailure,
            boolean paperExecutionEnabled,
            String executionMode,
            int qualifiedOpportunityCount,
            int activePositions,
            int maxPositions,
            int verifiedStreams,
            int maxStreams,
            List<String> blockingReasons,
            List<String> satisfiedChecks,
            String generatedAt
    ) {
    }
}
