package com.tradingbot.swing.loader;

import com.tradingbot.config.SwingDailyProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class DailyCandleRefreshScheduler {

    private final SwingDailyProperties properties;
    private final DailyHistoryHydrationService hydrationService;

    @Scheduled(cron = "${swing.daily.refresh-cron:0 0 6 * * *}", zone = "${swing.daily.refresh-zone:America/New_York}")
    public void morningRefresh() {
        if (!properties.isEnabled()) {
            return;
        }
        log.info("Scheduled daily candle refresh (last {} days)", properties.getRefreshLookbackDays());
        hydrationService.refreshRecentDaysParallel();
    }
}
