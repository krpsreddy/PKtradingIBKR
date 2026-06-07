package com.tradingbot.dataintegrity;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;
import java.util.concurrent.ThreadPoolExecutor;

/** Phase 205 — async gap recovery executor. */
@Configuration
@EnableAsync
public class DataIntegrityConfig {

    @Bean(name = "dataIntegrityExecutor")
    public Executor dataIntegrityExecutor() {
        return buildExecutor("data-integrity-", 2, 4, 32);
    }

    @Bean(name = "dataIntegrityTelemetryExecutor")
    public Executor dataIntegrityTelemetryExecutor() {
        return buildExecutor("data-integrity-tel-", 1, 2, 64);
    }

    private static ThreadPoolTaskExecutor buildExecutor(
            String prefix, int core, int max, int queueCapacity
    ) {
        ThreadPoolTaskExecutor ex = new ThreadPoolTaskExecutor();
        ex.setCorePoolSize(core);
        ex.setMaxPoolSize(max);
        ex.setQueueCapacity(queueCapacity);
        ex.setThreadNamePrefix(prefix);
        ex.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        ex.initialize();
        return ex;
    }
}
