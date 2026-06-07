package com.tradingbot.swing.validation;

import com.tradingbot.config.SwingDailyProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class SwingValidationScheduler {

    private final SwingDailyProperties properties;
    private final SwingOutcomeValidationEngine validationEngine;
    private final SwingValidationFeedbackService feedbackService;

    @Scheduled(cron = "${swing.validation.cron:0 0 18 * * *}", zone = "${swing.daily.refresh-zone:America/New_York}")
    public void dailyValidation() {
        if (!properties.isEnabled()) {
            return;
        }
        log.info("Scheduled swing outcome validation");
        validationEngine.validateOpenPredictions();
        feedbackService.refreshCacheIfStale();
    }
}
