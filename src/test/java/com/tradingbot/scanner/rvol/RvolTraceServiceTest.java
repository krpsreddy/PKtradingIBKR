package com.tradingbot.scanner.rvol;

import com.tradingbot.swing.daily.DailyCandle;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RvolTraceServiceTest {

    @Test
    void failureReason_noDailyCandles() {
        var health = new RvolHealthAuditDtos.RvolSymbolHealthRow(
                "AAPL", 0, 0, 0, null, "NONE", null, false, false, -1, false,
                RvolHealthState.FAILED);
        assertEquals("NO_DAILY_CANDLES", RvolTraceService.resolveFailureReason(List.of(), 0, 0, health));
    }

    @Test
    void failureReason_noVolumeInCandles() {
        DailyCandle c = DailyCandle.builder()
                .symbol("AAPL")
                .date(LocalDate.of(2026, 5, 1))
                .open(BigDecimal.TEN)
                .high(BigDecimal.TEN)
                .low(BigDecimal.TEN)
                .close(BigDecimal.TEN)
                .volume(null)
                .source("IBKR")
                .createdAt(LocalDateTime.now())
                .build();
        var health = new RvolHealthAuditDtos.RvolSymbolHealthRow(
                "AAPL", 0, 0, 0, null, "NONE", null, false, false, -1, false,
                RvolHealthState.FAILED);
        assertEquals("NO_VOLUME_IN_CANDLES",
                RvolTraceService.resolveFailureReason(List.of(c), 0, 0, health));
    }

    @Test
    void scannerFailure_dailyExistsButUnused() {
        DailyCandle c = DailyCandle.builder()
                .symbol("AAPL")
                .date(LocalDate.of(2026, 5, 1))
                .open(BigDecimal.TEN)
                .high(BigDecimal.TEN)
                .low(BigDecimal.TEN)
                .close(BigDecimal.TEN)
                .volume(5_000_000L)
                .source("IBKR")
                .createdAt(LocalDateTime.now())
                .build();
        var health = new RvolHealthAuditDtos.RvolSymbolHealthRow(
                "AAPL", 0, 0, 0, null, "NONE", null, false, false, -1, false,
                RvolHealthState.FAILED);
        String reason = RvolTraceService.resolveScannerFailureReason(
                null, null, health, List.of(c), null, 100_000);
        assertEquals("SCANNER_NOT_USING_DAILY_CANDLES", reason);
    }

    @Test
    void volumeMath_avg20() {
        List<DailyCandle> candles = List.of(
                candle("AAPL", "2026-05-01", 1_000_000L),
                candle("AAPL", "2026-05-02", 3_000_000L)
        );
        assertEquals(2_000_000L, RvolVolumeMath.averageVolumeLastDays(candles, 20));
        assertEquals(2, RvolVolumeMath.countWithVolume(candles));
    }

    private static DailyCandle candle(String sym, String date, long vol) {
        return DailyCandle.builder()
                .symbol(sym)
                .date(LocalDate.parse(date))
                .open(BigDecimal.ONE)
                .high(BigDecimal.ONE)
                .low(BigDecimal.ONE)
                .close(BigDecimal.ONE)
                .volume(vol)
                .source("IBKR")
                .createdAt(LocalDateTime.now())
                .build();
    }
}
