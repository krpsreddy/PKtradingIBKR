package com.tradingbot.swing.discovery;

import com.tradingbot.swing.intelligence.SwingIntelligenceService;
import com.tradingbot.swing.scanner.DailySwingScannerService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Phase 224 — daily autonomous discovery (parallel to 5m historical bulk). */
@RestController
@RequestMapping("/api/discovery")
@RequiredArgsConstructor
public class DailyDiscoveryController {

    private final DailyBulkDiscoveryService dailyBulkDiscoveryService;
    private final SwingIntelligenceService swingIntelligenceService;
    private final DailySwingScannerService dailySwingScannerService;

    @GetMapping("/daily-bulk")
    public DailyBulkDiscoveryDtos.DailyBulkDiscoveryReportDto dailyBulk(
            @RequestParam(defaultValue = "252") int days
    ) {
        return dailyBulkDiscoveryService.report(days, DailyDiscoveryDirection.BULLISH);
    }

    @GetMapping("/daily-bulk/bullish")
    public DailyBulkDiscoveryDtos.DailyBulkDiscoveryReportDto dailyBullish(
            @RequestParam(defaultValue = "252") int days
    ) {
        return dailyBulkDiscoveryService.report(days, DailyDiscoveryDirection.BULLISH);
    }

    @GetMapping("/daily-bulk/bearish")
    public DailyBulkDiscoveryDtos.DailyBulkDiscoveryReportDto dailyBearish(
            @RequestParam(defaultValue = "252") int days
    ) {
        return dailyBulkDiscoveryService.report(days, DailyDiscoveryDirection.BEARISH);
    }

    @PostMapping("/daily-bulk/refresh")
    public DailyBulkDiscoveryDtos.DailyBulkDiscoveryReportDto refreshDaily(
            @RequestParam(defaultValue = "252") int days,
            @RequestParam(defaultValue = "bullish") String direction
    ) {
        dailyBulkDiscoveryService.evictCache();
        swingIntelligenceService.evictCache();
        dailySwingScannerService.refresh();
        DailyDiscoveryDirection dir = "bearish".equalsIgnoreCase(direction)
                ? DailyDiscoveryDirection.BEARISH
                : DailyDiscoveryDirection.BULLISH;
        return dailyBulkDiscoveryService.report(days, dir);
    }
}
