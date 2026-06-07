package com.tradingbot.swing.loader;

import com.tradingbot.config.SwingDailyProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/** Daily history is manual per-symbol via UI — no startup bulk load. */
@Slf4j
@Component
@Order(40)
@RequiredArgsConstructor
public class DailyHistoryBootstrapRunner implements ApplicationRunner {

    private final SwingDailyProperties properties;

    @Override
    public void run(ApplicationArguments args) {
        if (properties.isEnabled()) {
            log.info("Daily candle hydration: manual per-symbol (Global Edge Lab). Target {} trading days.",
                    properties.getTargetTradingDays());
        }
    }
}
