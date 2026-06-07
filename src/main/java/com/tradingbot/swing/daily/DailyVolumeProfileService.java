package com.tradingbot.swing.daily;

import com.tradingbot.scanner.rvol.RvolVolumeMath;
import com.tradingbot.swing.storage.DailyCandleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;

/** Phase 237.5 — daily_candle volume baselines for RVOL across scanners. */
@Service
@RequiredArgsConstructor
public class DailyVolumeProfileService {

    private final DailyCandleRepository dailyCandleRepository;
    private final ConcurrentHashMap<String, DailyVolumeProfile> cache = new ConcurrentHashMap<>();

    public long getAvgVolume20d(String symbol) {
        return getDailyVolumeProfile(symbol).avgVolume20d();
    }

    public long getAvgVolume50d(String symbol) {
        return getDailyVolumeProfile(symbol).avgVolume50d();
    }

    public DailyVolumeProfile getDailyVolumeProfile(String symbol) {
        if (symbol == null || symbol.isBlank()) {
            return DailyVolumeProfile.empty("");
        }
        String key = symbol.toUpperCase(Locale.US);
        return cache.computeIfAbsent(key, this::loadProfile);
    }

    /** Force reload after daily hydration refresh. */
    public void evict(String symbol) {
        if (symbol != null) {
            cache.remove(symbol.toUpperCase(Locale.US));
        }
    }

    public void evictAll() {
        cache.clear();
    }

    private DailyVolumeProfile loadProfile(String symbol) {
        List<com.tradingbot.swing.daily.DailyCandle> candles =
                dailyCandleRepository.findBySymbolOrderByDateAsc(symbol);
        if (candles.isEmpty()) {
            return DailyVolumeProfile.empty(symbol);
        }
        long avg20 = RvolVolumeMath.averageVolumeLastDays(candles, 20);
        long avg50 = RvolVolumeMath.averageVolumeLastDays(candles, 50);
        return new DailyVolumeProfile(
                symbol,
                avg20,
                avg50,
                candles.size(),
                RvolVolumeMath.countWithVolume(candles),
                true
        );
    }
}
