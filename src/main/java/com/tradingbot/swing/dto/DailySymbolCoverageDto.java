package com.tradingbot.swing.dto;

import java.time.LocalDate;

public record DailySymbolCoverageDto(
        String symbol,
        long candleCount,
        LocalDate firstDate,
        LocalDate lastDate,
        boolean meetsTarget
) {
}
