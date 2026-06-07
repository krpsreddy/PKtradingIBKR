package com.tradingbot.swing.scanner;

import java.time.LocalDateTime;
import java.util.List;

public final class DailySwingDtos {

    private DailySwingDtos() {
    }

    public record DailySwingListDto(
            String direction,
            LocalDateTime generatedAt,
            int count,
            List<DailySwingOpportunity> opportunities
    ) {
    }

    public record DailySwingScanSnapshotDto(
            LocalDateTime refreshedAt,
            boolean scanningEnabled,
            int symbolCount,
            List<DailySwingOpportunity> longs,
            List<DailySwingOpportunity> shorts
    ) {
    }
}
