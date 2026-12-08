package com.tradingbot.strategy.pkj025;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Runs PKJ-025 after daily candles are refreshed (default 06:30 and 17:30 ET, Mon-Sat) and once on startup
 * for restart recovery. Pending next-open orders and open positions are reloaded from Postgres; the run is
 * idempotent, so a restart never duplicates signals, orders or fills.
 */
@Slf4j
@Component
public class Pkj025Scheduler {

    private final Pkj025DailyService service;
    private final Pkj025Properties props;
    private final boolean workersEnabled;

    public Pkj025Scheduler(Pkj025DailyService service, Pkj025Properties props,
                           @Value("${app.runtime-workers.enabled:true}") boolean workersEnabled) {
        this.service = service;
        this.props = props;
        this.workersEnabled = workersEnabled;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void recoverOnStartup() {
        if (!workersEnabled) {
            return;
        }
        try {
            log.info("PKJ-025 restart recovery: reloaded from Postgres: {}", service.recoverySummary());
            if (props.isSchedulerEnabled() && service.hasWork()) {
                log.info("PKJ-025 recovery catch-up: {}", service.runLatest("RECOVERY").message());
            }
        } catch (RuntimeException ex) {
            log.warn("PKJ-025 restart recovery failed (will retry on schedule): {}", ex.getMessage());
        }
    }

    @Scheduled(cron = "${strategy.pkj025.cron:0 30 6,17 * * MON-SAT}", zone = "America/New_York")
    public void scheduledRun() {
        if (!workersEnabled || !props.isSchedulerEnabled()) {
            return;
        }
        try {
            if (service.hasWork()) {
                log.info("PKJ-025 scheduled run: {}", service.runLatest("SCHEDULED").message());
            }
        } catch (RuntimeException ex) {
            log.warn("PKJ-025 scheduled run failed: {}", ex.getMessage());
        }
    }
}