package com.tradingbot.strategy;

import com.tradingbot.broker.connection.BrokerConnectionManager;
import com.tradingbot.broker.model.BrokerConnectionStatusDto;
import com.tradingbot.config.PaperExecutionProperties;
import com.tradingbot.livetrader.LiveTraderRuntimeState;
import com.tradingbot.paper.PaperExecutionResearchService;
import com.tradingbot.strategy.pkj025.Pkj025ReadModel;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Read-only health of every registered strategy plus the platform, for the Monitor screen. */
@Service
public class StrategyHealthService {

    private final StrategyRegistry registry;
    private final StrategySelectionService selection;
    private final Pkj025ReadModel pkj025;
    private final LiveTraderRuntimeState runtime;
    private final PaperExecutionResearchService research;
    private final PaperExecutionProperties paperProperties;
    private final BrokerConnectionManager broker;

    public StrategyHealthService(StrategyRegistry registry, StrategySelectionService selection,
                                 Pkj025ReadModel pkj025, LiveTraderRuntimeState runtime,
                                 PaperExecutionResearchService research, PaperExecutionProperties paperProperties,
                                 BrokerConnectionManager broker) {
        this.registry = registry;
        this.selection = selection;
        this.pkj025 = pkj025;
        this.runtime = runtime;
        this.research = research;
        this.paperProperties = paperProperties;
        this.broker = broker;
    }

    public Map<String, Object> health() {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("asOf", Instant.now());
        out.put("activeStrategyId", selection.activeStrategyId());
        List<Map<String, Object>> strategies = new ArrayList<>();
        for (StrategyDescriptor d : registry.descriptors()) {
            Map<String, Object> s = new LinkedHashMap<>();
            s.put("strategyId", d.id());
            s.put("name", d.name());
            s.put("timeframe", d.timeframe());
            s.put("active", selection.isActive(d.id()));
            if (StrategyIds.INTRADAY.equals(d.id())) {
                s.putAll(intraday());
            } else if (StrategyIds.PKJ_025.equals(d.id())) {
                try {
                    s.putAll(pkj025.health());
                } catch (RuntimeException ex) {
                    s.put("status", "ERROR");
                    s.put("issues", List.of("Health unavailable: " + ex.getMessage()));
                }
            } else {
                s.put("status", "UNKNOWN");
            }
            strategies.add(s);
        }
        out.put("strategies", strategies);
        out.put("platform", platform());
        return out;
    }

    private Map<String, Object> intraday() {
        Map<String, Object> s = new LinkedHashMap<>();
        boolean active = selection.isIntradayActive();
        List<String> issues = new ArrayList<>();
        if (!active) {
            issues.add("Auto-paper entries paused: " + selection.activeStrategyId() + " is the active strategy");
        }
        if (runtime.isKillSwitchActive()) {
            issues.add("Kill switch active");
        }
        s.put("status", runtime.isKillSwitchActive() ? "WARN" : active ? "OK" : "PAUSED");
        s.put("issues", issues);
        s.put("entriesPaused", !active);
        s.put("scanningEnabled", runtime.isScanningEnabled());
        s.put("autoExecutionEnabled", runtime.isAutoExecutionEnabled());
        s.put("executionMode", runtime.getExecutionMode() == null ? null : runtime.getExecutionMode().name());
        s.put("killSwitch", runtime.isKillSwitchActive());
        int open;
        try {
            open = research.activeRecords().size();
        } catch (RuntimeException ex) {
            open = -1;
        }
        s.put("positions", Map.of("open", open));
        return s;
    }

    private Map<String, Object> platform() {
        Map<String, Object> p = new LinkedHashMap<>();
        p.put("backend", "UP");
        p.put("simulatedFillsOnly", paperProperties.isSimulatedFillsOnly());
        try {
            BrokerConnectionStatusDto b = broker.status();
            Map<String, Object> bm = new LinkedHashMap<>();
            bm.put("status", b.status());
            bm.put("connected", b.connected());
            bm.put("ready", b.ready());
            bm.put("mode", b.mode());
            bm.put("port", b.port());
            bm.put("message", b.message());
            p.put("broker", bm);
        } catch (RuntimeException ex) {
            p.put("broker", Map.of("status", "UNKNOWN", "message", String.valueOf(ex.getMessage())));
        }
        return p;
    }
}