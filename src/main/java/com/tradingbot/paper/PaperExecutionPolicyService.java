package com.tradingbot.paper;

import com.tradingbot.config.PaperExecutionProperties;
import com.tradingbot.models.PaperExecutionRecord;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** Phase 239 — IBKR paper-only execution policy (no simulated positions). */
@Service
@RequiredArgsConstructor
public class PaperExecutionPolicyService {

    private final PaperExecutionProperties properties;

    public boolean isSimulatedModeActive() {
        return properties.isSimulatedFillsOnly();
    }

    public boolean isIbkrPaperOnly() {
        return properties.isResearchEnabled() && !properties.isSimulatedFillsOnly();
    }

    public String executionModeLabel() {
        return isSimulatedModeActive() ? "SIMULATION_MODE" : "IBKR_PAPER_EXECUTION";
    }

    /** Reject creating or retaining non-IBKR-paper open positions when policy is active. */
    public boolean isEligibleOpenPosition(PaperExecutionRecord record) {
        if (record == null) {
            return false;
        }
        if (!isIbkrPaperOnly()) {
            return true;
        }
        if (Boolean.TRUE.equals(record.getSimulatedFill())) {
            return false;
        }
        return PositionLifecycleMapper.resolveExecutionSource(record) == ExecutionSource.IBKR_PAPER;
    }

    public String rejectSimulatedCreationReason() {
        return "Simulated fills disabled — positions require IBKR paper order fill (executionSource=IBKR_PAPER)";
    }
}
