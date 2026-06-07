package com.tradingbot.swing.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record DailyRegimeRowDto(
        String symbol,
        LocalDate asOfDate,
        String regime,
        String summary,
        int trendScore,
        LocalDateTime computedAt
) {
}
