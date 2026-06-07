package com.tradingbot.swing.api;

import com.tradingbot.swing.discovery.DailyDiscoveryDirection;
import com.tradingbot.swing.intelligence.DailyIntelligenceDtos;
import com.tradingbot.swing.intelligence.SwingIntelligenceService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Phase 225 — daily explainability + intelligence for discovery lab UI. */
@RestController
@RequestMapping("/api/discovery/daily-intelligence")
@RequiredArgsConstructor
public class DailySwingIntelligenceController {

    private final SwingIntelligenceService swingIntelligenceService;

    @GetMapping("/explainable")
    public DailyIntelligenceDtos.DailyExplainableReportDto explainable(
            @RequestParam(defaultValue = "252") int days,
            @RequestParam(defaultValue = "bullish") String direction
    ) {
        DailyDiscoveryDirection dir = "bearish".equalsIgnoreCase(direction)
                ? DailyDiscoveryDirection.BEARISH
                : DailyDiscoveryDirection.BULLISH;
        return swingIntelligenceService.explainableRegimes(days, dir);
    }

    @GetMapping("/bullish")
    public DailyIntelligenceDtos.DailyIntelligenceReportDto bullish(
            @RequestParam(defaultValue = "252") int days
    ) {
        return swingIntelligenceService.bullishIntelligence(days);
    }

    @GetMapping("/bearish")
    public DailyIntelligenceDtos.DailyIntelligenceReportDto bearish(
            @RequestParam(defaultValue = "252") int days
    ) {
        return swingIntelligenceService.bearishIntelligence(days);
    }

    @PostMapping("/refresh")
    public DailyIntelligenceDtos.DailyExplainableReportDto refresh(
            @RequestParam(defaultValue = "252") int days,
            @RequestParam(defaultValue = "bullish") String direction
    ) {
        swingIntelligenceService.evictCache();
        DailyDiscoveryDirection dir = "bearish".equalsIgnoreCase(direction)
                ? DailyDiscoveryDirection.BEARISH
                : DailyDiscoveryDirection.BULLISH;
        return swingIntelligenceService.explainableRegimes(days, dir);
    }
}
