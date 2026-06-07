package com.tradingbot.swing.scanner;

import com.tradingbot.config.SwingDailyProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class SwingScannerScheduler {

    private final SwingDailyProperties properties;
    private final SwingScannerService swingScannerService;

    @Scheduled(cron = "${swing.daily.scanner-cron:0 30 6 * * *}", zone = "${swing.daily.refresh-zone:America/New_York}")
    public void dailySwingScan() {
        if (!properties.isEnabled()) {
            return;
        }
        log.info("Scheduled daily swing scanner run");
        swingScannerService.refresh();
    }
}
