package com.tradingbot.swing.scanner;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** Phase 226 — operational daily swing scanner APIs. */
@RestController
@RequestMapping("/api/swing")
@RequiredArgsConstructor
public class DailySwingController {

    private final DailySwingScannerService dailySwingScannerService;

    @GetMapping("/longs")
    public DailySwingDtos.DailySwingListDto longs(
            @RequestParam(defaultValue = "40") int limit
    ) {
        return dailySwingScannerService.longs(limit);
    }

    @GetMapping("/shorts")
    public DailySwingDtos.DailySwingListDto shorts(
            @RequestParam(defaultValue = "40") int limit
    ) {
        return dailySwingScannerService.shorts(limit);
    }

    @GetMapping("/intelligence/{symbol}")
    public DailySwingOpportunity intelligence(@PathVariable String symbol) {
        DailySwingOpportunity row = dailySwingScannerService.symbol(symbol);
        if (row == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No daily intelligence for " + symbol);
        }
        return row;
    }

    @GetMapping("/trade-plan/{symbol}")
    public SwingTradePlanResponse tradePlan(@PathVariable String symbol) {
        SwingTradePlanResponse plan = dailySwingScannerService.tradePlan(symbol);
        if (plan == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No trade plan for " + symbol);
        }
        return plan;
    }

    @PostMapping("/refresh")
    public DailySwingDtos.DailySwingScanSnapshotDto refresh() {
        return dailySwingScannerService.refreshForRequest();
    }
}
