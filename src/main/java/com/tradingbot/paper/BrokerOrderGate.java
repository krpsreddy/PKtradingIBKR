package com.tradingbot.paper;

import com.tradingbot.config.PaperExecutionProperties;
import com.tradingbot.ibkr.IBKRClientService;
import com.tradingbot.livetrader.LiveTraderRuntimeState;
import com.tradingbot.runtime.RuntimeProfileService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Final admission check for every broker order. Port numbers are not account proof.
 * A simulated-fill configuration cannot pass this gate.
 */
@Component
@RequiredArgsConstructor
public class BrokerOrderGate {

    private final LiveTraderRuntimeState runtimeState;
    private final PaperExecutionStateService paperState;
    private final PaperExecutionProperties properties;
    private final RuntimeProfileService runtimeProfile;
    private final IBKRClientService ibkrClientService;
    private final IbkrGatewaySafetyService gatewaySafety;

    private final Set<Integer> submittedOrderIds = ConcurrentHashMap.newKeySet();
    /**
     * Shared by kill activation and ordinary execution disable. Admission and the
     * in-flight count change only while this lock is held. {@code placeOrder}
     * itself runs after the count is raised, and the closer waits until that
     * count returns to zero before draining the sent order ids.
     */
    private final Object boundaryLock = new Object();
    private int placementsInFlight = 0;

    public Decision executionOpen() {
        if (runtimeState.isKillSwitchActive()) {
            return Decision.reject("Kill switch is active");
        }
        if (runtimeProfile.isLiveRuntime()) {
            return Decision.reject("Paper execution is blocked on LIVE runtime");
        }
        if (runtimeState.getExecutionMode() != PaperExecutionMode.PAPER_RESEARCH
                || !runtimeState.isAutoExecutionEnabled()) {
            return Decision.reject("Execution is not explicitly enabled");
        }
        if (paperState.getMode() != PaperExecutionMode.PAPER_RESEARCH) {
            return Decision.reject("Paper execution state is " + paperState.getMode());
        }
        return Decision.allow();
    }

    /**
     * Used before enabling broker-routed paper execution.
     * Simulated fills do not require a broker account because they cannot place broker orders.
     */
    public Decision activationDecision() {
        if (runtimeProfile.isLiveRuntime()) {
            return Decision.reject("Paper execution is blocked on LIVE runtime");
        }
        if (runtimeState.isKillSwitchActive()) {
            return Decision.reject("Kill switch is active");
        }
        if (properties.isSimulatedFillsOnly()) {
            return Decision.allow();
        }
        return brokerEnvironment();
    }

    /** Last check before {@code EClientSocket.placeOrder}. */
    public Decision admitBrokerOrder() {
        Decision open = executionOpen();
        if (!open.allowed()) {
            return open;
        }
        if (properties.isSimulatedFillsOnly()) {
            return Decision.reject("Simulated fills cannot submit a broker order");
        }
        return brokerEnvironment();
    }

    /**
     * Atomically admits one broker submission and counts it in flight.
     * A kill switch that starts after this returns waits for
     * {@link #finishBrokerSubmission(Integer, boolean)} before it finishes.
     */
    public Decision beginBrokerSubmission() {
        synchronized (boundaryLock) {
            Decision decision = admitBrokerOrder();
            if (!decision.allowed()) {
                return decision;
            }
            placementsInFlight++;
            return decision;
        }
    }

    /** Pairs with {@link #beginBrokerSubmission()}. Call this from a finally block. */
    public void finishBrokerSubmission(Integer orderId, boolean sent) {
        synchronized (boundaryLock) {
            if (placementsInFlight > 0) {
                placementsInFlight--;
            }
            if (sent && orderId != null) {
                submittedOrderIds.add(orderId);
            }
            boundaryLock.notifyAll();
        }
    }

    /**
     * Runs {@code transition} (kill or ordinary disable), waits until every admitted
     * submission has left {@code placeOrder}, then returns the sent ids.
     * Waiting does not undo a fill IBKR has already accepted.
     */
    public Set<Integer> closeBoundary(Runnable transition) {
        synchronized (boundaryLock) {
            transition.run();
            while (placementsInFlight > 0) {
                try {
                    boundaryLock.wait();
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
            return drainSubmittedOrderIds();
        }
    }

    public void runExclusive(Runnable work) {
        synchronized (boundaryLock) {
            work.run();
        }
    }

    public void markSubmitted(int orderId) {
        synchronized (boundaryLock) {
            submittedOrderIds.add(orderId);
        }
    }

    public Set<Integer> drainSubmittedOrderIds() {
        synchronized (boundaryLock) {
            Set<Integer> copy = Set.copyOf(submittedOrderIds);
            submittedOrderIds.removeAll(copy);
            return copy;
        }
    }

    private Decision brokerEnvironment() {
        IbkrAccountIdentity.Environment account =
                IbkrAccountIdentity.classify(ibkrClientService.managedAccountList());
        if (account == IbkrAccountIdentity.Environment.UNVERIFIED) {
            return Decision.reject(
                    "IBKR account identity is unverified. managedAccounts has not been received");
        }
        if (account == IbkrAccountIdentity.Environment.LIVE_ACCOUNT) {
            return Decision.reject(
                    "Connected IBKR account is live (" + ibkrClientService.managedAccountList()
                            + "). Paper orders are blocked");
        }
        IbkrGatewaySafetyService.SafetyValidation gateway =
                gatewaySafety.validate(PaperExecutionMode.PAPER_RESEARCH);
        if (!gateway.allowed()) {
            return Decision.reject(gateway.reason() != null
                    ? gateway.reason()
                    : "IBKR gateway rejected paper execution");
        }
        return Decision.allow();
    }

    public record Decision(boolean allowed, String reason) {
        public static Decision allow() {
            return new Decision(true, null);
        }

        public static Decision reject(String reason) {
            return new Decision(false, reason);
        }
    }
}
