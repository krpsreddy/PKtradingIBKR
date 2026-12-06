package com.tradingbot.swing.benchmark;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Separate daily refresh for market benchmarks (SPY/QQQ). Disabled by default.
 * Regular per-symbol daily hydration still rejects SPY/QQQ and is not changed.
 */
@Data
@Component
@ConfigurationProperties(prefix = "swing.benchmark-refresh")
public class BenchmarkDailyRefreshProperties {

    /** Master switch. false = the scheduled job does nothing (default). */
    private boolean enabled = false;
    /** Benchmarks to refresh. */
    private List<String> symbols = List.of("SPY", "QQQ");
    /** After the close, once IBKR's daily bar is settled (default 18:15 ET, Mon-Fri). */
    private String cron = "0 15 18 * * MON-FRI";
    private String zone = "America/New_York";
}