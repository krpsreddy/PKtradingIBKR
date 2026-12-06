package com.tradingbot.swing.benchmark;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Read-only endpoints (GET only): benchmark refresh status and daily data quality. */
@RestController
@RequestMapping("/api/swing")
@RequiredArgsConstructor
public class DailyBenchmarkController {

    private final BenchmarkDailyRefreshService refreshService;
    private final DailyDataStatusService dataStatusService;

    @GetMapping("/benchmark-refresh/status")
    public BenchmarkDailyRefreshService.Status benchmarkRefreshStatus() {
        return refreshService.status();
    }

    @GetMapping("/daily-data-status")
    public DailyDataStatusService.DataStatus dailyDataStatus() {
        return dataStatusService.status();
    }
}