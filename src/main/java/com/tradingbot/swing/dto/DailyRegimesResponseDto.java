package com.tradingbot.swing.dto;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public record DailyRegimesResponseDto(
        LocalDate asOfDate,
        int symbolCount,
        Map<String, Long> regimeCounts,
        List<DailyRegimeRowDto> regimes
) {
}
