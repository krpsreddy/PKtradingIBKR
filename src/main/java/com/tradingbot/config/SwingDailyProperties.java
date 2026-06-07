package com.tradingbot.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Data
@ConfigurationProperties(prefix = "swing.daily")
public class SwingDailyProperties {

    private boolean enabled = true;
    /** Target trading days per symbol (~1 calendar year). */
    private int targetTradingDays = 252;
    /** Minimum daily bars for discovery / swing readiness (Phase 222B). */
    private int discoveryReadyMinCandles = 200;
    /** IBKR historical duration for initial load. */
    private String ibkrDuration = "1 Y";
    private long ibkrPacingMs = 400L;
    /** When false, use Global Edge Lab per-symbol Load (recommended). */
    private boolean hydrationOnStartup = false;
    private boolean hydrationOnBrokerReady = false;
    /** Days to re-fetch on scheduled refresh (repair gaps). */
    private int refreshLookbackDays = 5;
    private String refreshCron = "0 0 6 * * *";
    private String refreshZone = "America/New_York";
    private long startupDelayMs = 90_000L;

    private Finnhub finnhub = new Finnhub();

    @Data
    public static class Finnhub {
        private boolean enabled = true;
        private String apiKey = "";
        private String baseUrl = "https://finnhub.io/api/v1";
        /** Minimum ms between Finnhub HTTP calls (free tier ~60/min). */
        private long pacingMs = 1100L;
    }

    public boolean isFinnhubUsable() {
        return finnhub.isEnabled() && finnhub.getApiKey() != null && !finnhub.getApiKey().isBlank();
    }
}
