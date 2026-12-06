package com.tradingbot.paper;

import com.tradingbot.bearishassist.BearishAssistMode;
import com.tradingbot.bearishassist.BearishAssistService;
import com.tradingbot.livetrader.LiveTraderRuntimeState;
import com.tradingbot.runtime.RuntimeExecutionSafetyGuard;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Set;

/**
 * Single writer for runtime execution mode and {@link PaperExecutionStateService}.
 * Kill-switch release does not turn execution back on.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ExecutionControlService {

    private final LiveTraderRuntimeState runtimeState;
    private final PaperExecutionStateService paperState;
    private final BearishAssistService bearishAssistService;
    private final RuntimeExecutionSafetyGuard safetyGuard;
    private final BrokerOrderGate brokerOrderGate;
    private final PaperOrderPlacementService orderPlacementService;

    private final Object transitionLock = new Object();

    public void enablePaperResearch() {
        brokerOrderGate.runExclusive(() -> {
            synchronized (transitionLock) {
                if (runtimeState.isKillSwitchActive()) {
                    throw new IllegalStateException("Kill switch is active; execution stays off");
                }
                safetyGuard.explicitExecutionMode(PaperExecutionMode.PAPER_RESEARCH);
                BrokerOrderGate.Decision activation = brokerOrderGate.activationDecision();
                if (!activation.allowed()) {
                    throw new IllegalStateException(activation.reason());
                }
                runtimeState.applyExplicitExecution(PaperExecutionMode.PAPER_RESEARCH);
                try {
                    paperState.setMode(PaperExecutionMode.PAPER_RESEARCH);
                } catch (RuntimeException ex) {
                    forceOff();
                    throw ex;
                }
                if (runtimeState.getExecutionMode() != PaperExecutionMode.PAPER_RESEARCH
                        || !runtimeState.isAutoExecutionEnabled()
                        || paperState.getMode() != PaperExecutionMode.PAPER_RESEARCH) {
                    forceOff();
                    throw new IllegalStateException("Execution activation did not apply to both stores");
                }
            }
        });
    }

    /**
     * Turns execution off, waits for a {@code placeOrder} already inside the socket,
     * and cancels only those sent ids. Does not set the kill flag or change PUT ASSIST.
     * A later fill is not reversed.
     */
    public Set<Integer> disable() {
        Set<Integer> sent = brokerOrderGate.closeBoundary(() -> {
            synchronized (transitionLock) {
                forceOff();
            }
        });
        cancelTracked(sent);
        return sent == null ? Set.of() : sent;
    }

    /**
     * Turns execution off and returns order ids this process has already passed
     * to the broker socket. The caller cancels those ids and any working rows.
     * A later fill is not reversed.
     */
    public Set<Integer> engageKillSwitch() {
        return brokerOrderGate.closeBoundary(() -> {
            synchronized (transitionLock) {
                runtimeState.activateKillSwitch();
                paperState.setMode(PaperExecutionMode.OFF);
                bearishAssistService.setMode(BearishAssistMode.LONG_ONLY);
            }
        });
    }

    /** Clears the kill flag only. Execution stays off. */
    public void releaseKillSwitch() {
        synchronized (transitionLock) {
            runtimeState.resetKillSwitch();
        }
    }

    /**
     * Mode reported by both status endpoints. Anything other than an explicit,
     * consistent paper-research enable is reported as OFF.
     */
    public PaperExecutionMode sharedMode() {
        synchronized (transitionLock) {
            if (runtimeState.isKillSwitchActive()) {
                return PaperExecutionMode.OFF;
            }
            if (runtimeState.getExecutionMode() != PaperExecutionMode.PAPER_RESEARCH
                    || !runtimeState.isAutoExecutionEnabled()
                    || paperState.getMode() != PaperExecutionMode.PAPER_RESEARCH) {
                return PaperExecutionMode.OFF;
            }
            return PaperExecutionMode.PAPER_RESEARCH;
        }
    }

    private void forceOff() {
        runtimeState.applyExplicitExecution(PaperExecutionMode.OFF);
        paperState.setMode(PaperExecutionMode.OFF);
    }

    private void cancelTracked(Set<Integer> sent) {
        if (sent == null || sent.isEmpty()) {
            return;
        }
        for (Integer orderId : sent) {
            if (orderId == null) {
                continue;
            }
            try {
                orderPlacementService.cancelOrder(orderId);
            } catch (RuntimeException ex) {
                log.warn("In-flight cancel failed for {}: {}", orderId, ex.getMessage());
            }
        }
    }
}
