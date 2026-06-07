package com.tradingbot.swing.scanner;

import com.tradingbot.config.SwingDailyProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Legacy snapshot API — delegates to {@link DailySwingScannerService} (Phase 226).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SwingScannerService {

    private final SwingDailyProperties properties;
    private final DailySwingScannerService dailySwingScannerService;

    public SwingScannerDtos.SwingScannerSnapshotDto snapshot() {
        dailySwingScannerService.refresh();
        return toLegacySnapshot();
    }

    public synchronized SwingScannerDtos.SwingScannerSnapshotDto refresh() {
        dailySwingScannerService.refresh();
        return toLegacySnapshot();
    }

    private SwingScannerDtos.SwingScannerSnapshotDto toLegacySnapshot() {
        if (!properties.isEnabled()) {
            return new SwingScannerDtos.SwingScannerSnapshotDto(
                    LocalDateTime.now(), false, 0, List.of(), List.of(), List.of(), List.of());
        }
        List<DailySwingOpportunity> longs = dailySwingScannerService.cachedLongs();
        List<DailySwingOpportunity> shorts = dailySwingScannerService.cachedShorts();
        List<SwingScannerDtos.SwingOpportunityDto> bullish = longs.stream().map(this::toLegacy).toList();
        List<SwingScannerDtos.SwingOpportunityDto> bearish = shorts.stream().map(this::toLegacy).toList();
        return new SwingScannerDtos.SwingScannerSnapshotDto(
                LocalDateTime.now(),
                true,
                bullish.size() + bearish.size(),
                bullish,
                bearish.stream().limit(10).toList(),
                bearish.stream().filter(o -> o.grade() == SwingGrade.A_PLUS || o.grade() == SwingGrade.A).limit(8).toList(),
                bearish.stream().filter(o -> "FAILED_TREND".equals(o.dailyRegime())).limit(8).toList()
        );
    }

    private SwingScannerDtos.SwingOpportunityDto toLegacy(DailySwingOpportunity o) {
        return new SwingScannerDtos.SwingOpportunityDto(
                o.symbol(),
                mapLongGrade(o.dailyLongGrade()),
                o.confidence(),
                o.dailyRegime(),
                o.rsScore(),
                o.continuationProbability(),
                o.confidence(),
                o.shortRankScore(),
                holdLabel(o.historicalHoldDays()),
                o.sector(),
                o.asOfDate()
        );
    }

    private static SwingGrade mapLongGrade(DailyLongGrade g) {
        return switch (g) {
            case A_PLUS -> SwingGrade.A_PLUS;
            case A -> SwingGrade.A;
            case B -> SwingGrade.B;
            case C -> SwingGrade.WATCH;
            case AVOID -> SwingGrade.AVOID;
        };
    }

    private static String holdLabel(double days) {
        if (days >= 20) {
            return Math.round(days) + " days";
        }
        return "2–6 weeks";
    }
}
