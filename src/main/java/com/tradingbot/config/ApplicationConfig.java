package com.tradingbot.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestTemplate;

@Configuration
@EnableConfigurationProperties({
        com.tradingbot.swing.portfolio.SwingPortfolioProperties.class,
        IBKRProperties.class,
        TelegramProperties.class,
        TradingProperties.class,
        AiProperties.class,
        PaperExecutionProperties.class,
        SwingDailyProperties.class
})
public class ApplicationConfig {

    @Bean
    public RestTemplate restTemplate() {
        return new RestTemplate();
    }
}
