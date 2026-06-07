package com.tradingbot.scanner.rvol;

import com.tradingbot.swing.daily.DailyCandle;

import java.util.Comparator;
import java.util.List;

/** Phase 237.4 — average volume from daily candle history. */
public final class RvolVolumeMath {

    private RvolVolumeMath() {
    }

    public static long averageVolumeLastDays(List<DailyCandle> candles, int days) {
        if (candles == null || candles.isEmpty() || days <= 0) {
            return 0;
        }
        List<DailyCandle> sorted = candles.stream()
                .sorted(Comparator.comparing(DailyCandle::getDate).reversed())
                .limit(days)
                .toList();
        long sum = 0;
        int count = 0;
        for (DailyCandle c : sorted) {
            if (c.getVolume() != null && c.getVolume() > 0) {
                sum += c.getVolume();
                count++;
            }
        }
        return count == 0 ? 0 : sum / count;
    }

    public static int countWithVolume(List<DailyCandle> candles) {
        if (candles == null) {
            return 0;
        }
        return (int) candles.stream()
                .filter(c -> c.getVolume() != null && c.getVolume() > 0)
                .count();
    }

    public static int countWithoutVolume(List<DailyCandle> candles) {
        if (candles == null) {
            return 0;
        }
        return (int) candles.stream()
                .filter(c -> c.getVolume() == null || c.getVolume() <= 0)
                .count();
    }
}
