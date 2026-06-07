package com.tradingbot.swing.dto;

import java.time.LocalDate;
import java.util.List;

public record DailyTrendResponseDto(
        LocalDate asOfDate,
        int symbolCount,
        List<DailyTrendRowDto> trends
) {
}
