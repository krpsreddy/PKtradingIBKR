package com.tradingbot.runtime;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Data
@ConfigurationProperties(prefix = "live-trader")
public class LiveTraderRuntimeProperties {

    private String executionMode = "MANUAL_ASSIST";

    private boolean autoPaperEnabled = false;

    private boolean liveExecutionEnabled = false;
}
