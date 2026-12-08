package com.tradingbot.strategy;

import com.tradingbot.strategy.pkj025.Pkj025ReadModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** Read-only strategy views: health for the Monitor tab and paged trade history. GET only. */
@RestController
@RequestMapping("/api/strategies")
public class StrategyInsightsController {

    private final StrategyHealthService health;
    private final Pkj025ReadModel pkj025;

    public StrategyInsightsController(StrategyHealthService health, Pkj025ReadModel pkj025) {
        this.health = health;
        this.pkj025 = pkj025;
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        return health.health();
    }

    /** {@code limit=all} returns every closed trade; default 100. */
    @GetMapping("/{id}/trades")
    public ResponseEntity<Object> trades(@PathVariable("id") String id,
                                         @RequestParam(value = "limit", required = false) String limit,
                                         @RequestParam(value = "offset", required = false, defaultValue = "0") int offset) {
        if (!StrategyIds.PKJ_025.equals(id)) {
            return ResponseEntity.badRequest().body(Map.of("error", "Trade history is only available for PKJ-025"));
        }
        Integer lim;
        if (limit == null || limit.isBlank()) {
            lim = 100;
        } else if ("all".equalsIgnoreCase(limit.trim())) {
            lim = null;
        } else {
            try {
                lim = Integer.parseInt(limit.trim());
            } catch (NumberFormatException ex) {
                return ResponseEntity.badRequest().body(Map.of("error", "limit must be a number or 'all'"));
            }
            if (lim < 0) {
                return ResponseEntity.badRequest().body(Map.of("error", "limit must be >= 0"));
            }
        }
        if (offset < 0) {
            return ResponseEntity.badRequest().body(Map.of("error", "offset must be >= 0"));
        }
        return ResponseEntity.ok(pkj025.trades(offset, lim));
    }
}