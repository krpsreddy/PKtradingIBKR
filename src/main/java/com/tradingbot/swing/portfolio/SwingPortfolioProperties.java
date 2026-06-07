package com.tradingbot.swing.portfolio;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Data
@ConfigurationProperties(prefix = "swing.portfolio")
public class SwingPortfolioProperties {

    /** Default paper capital for allocation math. */
    private double defaultCapital = 25_000.0;

    /** Max positions per normalized sector cluster. */
    private int maxPositionsPerSector = 2;

    /** Max long positions in recommended portfolio. */
    private int maxPositions = 8;

    /** Minimum position score to receive allocation. */
    private int minAllocationScore = 70;
}
