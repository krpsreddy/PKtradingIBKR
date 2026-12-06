package com.tradingbot.services;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@Order(1)
@RequiredArgsConstructor
public class TradingSymbolStartupService implements ApplicationRunner {

    private final TradingSymbolService tradingSymbolService;

    @Value("${app.runtime-workers.enabled:true}")
    private boolean runtimeWorkersEnabled = true;

    @Override
    public void run(ApplicationArguments args) {
        if (!runtimeWorkersEnabled) {
            log.info("Symbol startup skipped");
            return;
        }
        int count = tradingSymbolService.findEnabledForDisplay().size();
        tradingSymbolService.activateAllOnStartup();
        log.info("Loaded {} enabled trading symbols (contexts only; IBKR subscribe/historical on broker ready)", count);
    }
}
