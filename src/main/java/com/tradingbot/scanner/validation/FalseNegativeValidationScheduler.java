package com.tradingbot.scanner.validation;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Phase 238 — updates forward return / max move for rejection captures. */
@Slf4j
@Component
@RequiredArgsConstructor
public class FalseNegativeValidationScheduler {

    private final FalseNegativeValidationService validationService;

    @Scheduled(fixedRate = 60_000, initialDelay = 30_000)
    public void updateForwardOutcomes() {
        try {
            validationService.refreshForwardOutcomes();
        } catch (Exception ex) {
            log.warn("False-negative forward outcome refresh failed: {}", ex.getMessage());
        }
    }
}
