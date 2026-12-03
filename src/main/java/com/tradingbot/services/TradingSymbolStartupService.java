package com.tradingbot.services;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

@Slf4j
@Component
@Order(1)
@RequiredArgsConstructor
public class TradingSymbolStartupService implements ApplicationRunner {

    private static final long RETRY_DELAY_MS = 30_000;

    private final TradingSymbolService tradingSymbolService;

    @Override
    public void run(ApplicationArguments args) {
        try {
            int count = tradingSymbolService.findEnabledForDisplay().size();
            tradingSymbolService.activateAllOnStartup();
            log.info(
                    "Loaded {} enabled trading symbols (contexts only; IBKR subscribe/historical on broker ready)",
                    count
            );
        } catch (Exception ex) {
            log.error(
                    "Symbol startup failed — remote DB may be slow or unreachable; retrying in {}s: {}",
                    RETRY_DELAY_MS / 1000,
                    ex.getMessage()
            );
            scheduleRetry();
        }
    }

    private void scheduleRetry() {
        CompletableFuture.delayedExecutor(RETRY_DELAY_MS, TimeUnit.MILLISECONDS)
                .execute(() -> {
                    try {
                        tradingSymbolService.activateAllOnStartup();
                        log.info("Symbol startup retry succeeded");
                    } catch (Exception ex) {
                        log.warn("Symbol startup retry failed: {}", ex.getMessage());
                    }
                });
    }
}
