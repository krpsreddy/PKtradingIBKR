package com.tradingbot.portfolio;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Locale;
import java.util.Map;

/** Read-only portfolio views across strategies. GET only; no orders, no writes. */
@RestController
@RequestMapping("/api/portfolio")
public class PortfolioController {

    private final PortfolioViewService service;

    public PortfolioController(PortfolioViewService service) {
        this.service = service;
    }

    @GetMapping("/positions")
    public ResponseEntity<Object> positions(@RequestParam(value = "strategy", required = false) String strategy,
                                            @RequestParam(value = "status", required = false) String status) {
        if (status != null && !status.isBlank() && !"OPEN".equals(status.trim().toUpperCase(Locale.ROOT))) {
            return ResponseEntity.badRequest().body(Map.of("error", "Only status=OPEN is supported"));
        }
        try {
            return ResponseEntity.ok(service.positions(strategy));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
        }
    }

    @GetMapping("/pnl")
    public PortfolioDtos.PnlResponse pnl() {
        return service.pnl();
    }
}