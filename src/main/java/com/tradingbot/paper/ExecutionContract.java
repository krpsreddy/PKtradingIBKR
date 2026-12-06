package com.tradingbot.paper;

/**
 * Names broker profile, execution mode, and mark provenance separately.
 * A PAPER profile does not mean paper execution is enabled.
 * A candle close is not a live IBKR mark.
 */
public final class ExecutionContract {

    private ExecutionContract() {
    }

    public static String brokerProfile(boolean liveRuntime) {
        return liveRuntime ? "LIVE" : "PAPER";
    }

    /**
     * Profile and gateway allow paper execution. This is not the current execution mode.
     */
    public static boolean paperSafetyEligible(
            boolean paperRuntime,
            boolean allowsAutoPaper,
            boolean gatewayAllowed
    ) {
        return paperRuntime && allowsAutoPaper && gatewayAllowed;
    }

    public static String executionBlockReason(
            PaperExecutionMode mode,
            boolean gatewayAllowed,
            String gatewayReason,
            boolean simulatedFillsOnly,
            boolean ibkrConnected
    ) {
        if (mode == null || mode == PaperExecutionMode.OFF) {
            return "Execution mode is OFF";
        }
        if (!gatewayAllowed) {
            return gatewayReason != null && !gatewayReason.isBlank()
                    ? gatewayReason
                    : "Execution guard blocked";
        }
        if (!simulatedFillsOnly && !ibkrConnected) {
            return "IBKR disconnected";
        }
        return null;
    }

    public static boolean liveIbkrMarksAvailable(boolean ibkrConnected, boolean ibkrStreaming) {
        return ibkrConnected && ibkrStreaming;
    }

    /**
     * The phone text claims internal simulation and live IBKR marks together.
     * That claim is true only when both are actually present.
     */
    public static boolean liveIbkrMarksStatementSupported(
            boolean simulatedFillsOnly,
            boolean ibkrConnected,
            boolean ibkrStreaming
    ) {
        return simulatedFillsOnly && liveIbkrMarksAvailable(ibkrConnected, ibkrStreaming);
    }
}
