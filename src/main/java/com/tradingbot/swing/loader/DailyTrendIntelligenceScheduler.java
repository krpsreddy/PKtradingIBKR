package com.tradingbot.swing.loader;

import com.tradingbot.config.SwingDailyProperties;
import com.tradingbot.swing.daily.trend.DailyTrendIntelligenceService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class DailyTrendIntelligenceScheduler {

    private final SwingDailyProperties properties;
    private final DailyTrendIntelligenceService trendIntelligenceService;

    /** After 06:00 daily candle refresh — recompute trend/regime/RS. */
    @Scheduled(cron = "${swing.daily.trend-refresh-cron:0 15 6 * * *}", zone = "${swing.daily.refresh-zone:America/New_York}")
    public void scheduledTrendRefresh() {
        if (!properties.isEnabled()) {
            return;
        }
        log.info("Scheduled daily trend intelligence refresh");
        trendIntelligenceService.refreshAll();
    }
}
