package com.tradingbot.strategy.daily;

import com.tradingbot.config.PaperExecutionProperties;
import com.tradingbot.paper.BrokerOrderGate;
import org.springframework.stereotype.Component;

/**
 * Decides whether a daily-strategy order may be filled. Every decision goes through the existing
 * {@link BrokerOrderGate} (kill switch, LIVE runtime block). Fills happen only in the existing simulator,
 * i.e. when {@code paper-execution.simulated-fills-only=true}. This class has no broker client and cannot
 * place, modify or cancel a broker order; broker routing for daily strategies is not part of this build.
 */
@Component
public class DailyOrderRouter {

    public static final String SIMULATED = "SIMULATED";

    private final BrokerOrderGate gate;
    private final PaperExecutionProperties paperProperties;

    public DailyOrderRouter(BrokerOrderGate gate, PaperExecutionProperties paperProperties) {
        this.gate = gate;
        this.paperProperties = paperProperties;
    }

    public record RouteDecision(boolean simulatedFillAllowed, String reason) {
    }

    public RouteDecision decide() {
        BrokerOrderGate.Decision decision = gate.activationDecision();
        if (decision == null || !decision.allowed()) {
            return new RouteDecision(false, "BLOCKED by BrokerOrderGate: "
                    + (decision == null ? "no decision" : decision.reason()));
        }
        if (!paperProperties.isSimulatedFillsOnly()) {
            return new RouteDecision(false, "BLOCKED: daily strategies fill only in the existing simulator "
                    + "(paper-execution.simulated-fills-only=true); broker routing is not implemented");
        }
        return new RouteDecision(true, "SIMULATED fill admitted by BrokerOrderGate.activationDecision");
    }
}