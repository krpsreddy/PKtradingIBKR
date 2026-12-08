package com.tradingbot.strategy;

import com.tradingbot.strategy.pkj025.Pkj025DailyService;
import com.tradingbot.strategy.pkj025.Pkj025Properties;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

/** Strategy selector and per-strategy dashboards, used by the Angular dashboard and the Flutter app. */
@RestController
@RequestMapping("/api/strategies")
public class StrategyController {

    private final StrategyRegistry registry;
    private final StrategySelectionService selection;
    private final Pkj025DailyService pkj025;
    private final Pkj025Properties pkj025Properties;

    public StrategyController(StrategyRegistry registry, StrategySelectionService selection,
                              Pkj025DailyService pkj025, Pkj025Properties pkj025Properties) {
        this.registry = registry;
        this.selection = selection;
        this.pkj025 = pkj025;
        this.pkj025Properties = pkj025Properties;
    }

    @GetMapping
    public Map<String, Object> list() {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("activeStrategyId", selection.activeStrategyId());
        out.put("strategies", registry.descriptors());
        return out;
    }

    @GetMapping("/active")
    public Map<String, Object> active() {
        Map<String, Object> out = new LinkedHashMap<>();
        String id = selection.activeStrategyId();
        out.put("activeStrategyId", id);
        out.put("strategy", registry.find(id).map(TradingStrategy::descriptor).orElse(null));
        return out;
    }

    @PostMapping("/active")
    public ResponseEntity<Map<String, Object>> select(@RequestBody Map<String, String> body) {
        String id = body == null ? null : body.get("strategyId");
        try {
            selection.select(id, body.getOrDefault("changedBy", "ui"));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
        }
        return ResponseEntity.ok(active());
    }

    @GetMapping("/{id}/dashboard")
    public ResponseEntity<Object> dashboard(@PathVariable("id") String id) {
        if (StrategyIds.PKJ_025.equals(id)) {
            return ResponseEntity.ok(pkj025.dashboard());
        }
        return registry.find(id).<ResponseEntity<Object>>map(s -> {
            Map<String, Object> out = new LinkedHashMap<>();
            out.put("strategy", s.descriptor());
            out.put("active", selection.isActive(id));
            out.put("activeStrategyId", selection.activeStrategyId());
            out.put("timeframe", s.descriptor().timeframe());
            out.put("note", "Signals, positions and P&L for this strategy are on the existing live-trader screens.");
            return ResponseEntity.ok(out);
        }).orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "Unknown strategy " + id)));
    }

    @PostMapping("/{id}/run")
    public ResponseEntity<Object> run(@PathVariable("id") String id) {
        if (!StrategyIds.PKJ_025.equals(id)) {
            return ResponseEntity.badRequest().body(Map.of("error", "Manual daily runs are only available for PKJ-025"));
        }
        return ResponseEntity.ok(pkj025.runLatest("MANUAL"));
    }

    /** Historical time-advance for the simulator. Disabled unless strategy.pkj025.replay-enabled=true. */
    @PostMapping("/{id}/replay")
    public ResponseEntity<Object> replay(@PathVariable("id") String id,
                                         @RequestParam(value = "from", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                         @RequestParam("to") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        if (!StrategyIds.PKJ_025.equals(id)) {
            return ResponseEntity.badRequest().body(Map.of("error", "Replay is only available for PKJ-025"));
        }
        if (!pkj025Properties.isReplayEnabled()) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "Replay is disabled (strategy.pkj025.replay-enabled=false)"));
        }
        return ResponseEntity.ok(pkj025.runThrough(to, "REPLAY", from));
    }

    @GetMapping("/{id}/evidence")
    public ResponseEntity<Object> evidence(@PathVariable("id") String id) {
        if (!StrategyIds.PKJ_025.equals(id)) {
            return ResponseEntity.badRequest().body(Map.of("error", "Evidence counts are only available for PKJ-025"));
        }
        return ResponseEntity.ok(pkj025.evidence());
    }

    /** Read-only per-session SPY benchmark filter history (status, SMA values, pass/fail, blocked setups). */
    @GetMapping("/{id}/benchmark-history")
    public ResponseEntity<Object> benchmarkHistory(@PathVariable("id") String id,
                                                   @RequestParam(value = "from", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                                   @RequestParam(value = "to", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        if (!StrategyIds.PKJ_025.equals(id)) {
            return ResponseEntity.badRequest().body(Map.of("error", "Benchmark history is only available for PKJ-025"));
        }
        return ResponseEntity.ok(pkj025.benchmarkHistory(from, to));
    }

    /** Read-only list of eligible setups blocked by the benchmark filter. */
    @GetMapping("/{id}/blocked-setups")
    public ResponseEntity<Object> blockedSetups(@PathVariable("id") String id,
                                                @RequestParam(value = "from", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                                @RequestParam(value = "to", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        if (!StrategyIds.PKJ_025.equals(id)) {
            return ResponseEntity.badRequest().body(Map.of("error", "Blocked setups are only available for PKJ-025"));
        }
        return ResponseEntity.ok(pkj025.blockedSetups(from, to));
    }
}
