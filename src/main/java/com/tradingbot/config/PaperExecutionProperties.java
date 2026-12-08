package com.tradingbot.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.NestedConfigurationProperty;

import java.util.LinkedHashSet;
import java.util.Set;

@Data
@ConfigurationProperties(prefix = "paper-execution")
public class PaperExecutionProperties {

    @NestedConfigurationProperty
    private Research research = new Research();

    public boolean isResearchEnabled() {
        return research != null && research.isEnabled();
    }
    private int fixedQuantity = 1;
    private String orderType = "MKT";
    private int dedupeMinutes = 30;

    /** Phase 210 — adaptive limit + fill simulation (no IBKR placement when simulated-only). */
    private boolean intelligenceEnabled = false;
    private boolean simulatedFillsOnly = false;

    /** Phase 239 — block auto re-entry after manual exit (minutes). */
    private int manualExitCooldownMinutes = 30;

    private Set<String> qualifiedRegimes = new LinkedHashSet<>(Set.of(
            "EARLY_EXPANSION",
            "INSTITUTIONAL_PERSISTENCE",
            "SHALLOW_PULLBACK_CONTINUATION",
            "VWAP_ACCEPTANCE",
            "COMPRESSION_BREAKOUT",
            "HEALTHY_EXTENSION",
            "PERSISTENT_CONTINUATION"
    ));

    private Set<String> blockedRegimes = new LinkedHashSet<>(Set.of(
            "EXHAUSTION_DRIFT",
            "FAILED_EXPANSION",
            "DEGRADING"
    ));

    /** Round-trip cost model used for intraday realized dollar P&L. */
    private Costs costs = new Costs();

    @Data
    public static class Costs {
        /** Percent of notional charged on each side (entry and exit). Same default as the PKJ-025 simulator. */
        private double commissionPct = 0.04;
        /** Dollars per share charged on each side. */
        private double perShare = 0.0;
    }

    @Data
    public static class Research {
        private boolean enabled = false;
    }
}
