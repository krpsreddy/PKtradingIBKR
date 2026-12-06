package com.tradingbot.swing.benchmark;

import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Fires the SPY/QQQ daily refresh; the service itself is a no-op unless enabled. */
@Component
@RequiredArgsConstructor
public class BenchmarkDailyRefreshScheduler {

    private final BenchmarkDailyRefreshService service;

    @Scheduled(cron = "${swing.benchmark-refresh.cron:0 15 18 * * MON-FRI}",
            zone = "${swing.benchmark-refresh.zone:America/New_York}")
    public void afterClose() {
        service.refresh("SCHEDULED");
    }
}