package com.tradingbot.intelligence.live;

import com.tradingbot.candle.LiveCandleSnapshot;
import com.tradingbot.intelligence.snapshot.dto.IntelligenceSnapshotDtos.ScannerOpportunityDto;
import com.tradingbot.models.Candle;
import com.tradingbot.scanner.rvol.IntradaySessionBars;
import com.tradingbot.services.MarketTime;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ScanInputHydratorTest {

    private static final ZoneId NY = ZoneId.of("America/New_York");

    @Test
    void freshLiveTick_isNotTheLastCompletedBar() {
        ScanInputHydrator.PriceVwap pv = ScanInputHydrator.resolvePriceAndVwap(twoBars(),
                live(LocalDateTime.of(2026, 12, 4, 10, 10), 103.5), LocalDateTime.of(2026, 12, 4, 10, 12));
        assertEquals(103.5, pv.price(), 1e-9);
        assertEquals(ScanInputHydrator.SOURCE_LIVE_TICK, pv.source());
        assertEquals(LocalDateTime.of(2026, 12, 4, 10, 10), pv.asOf());
        assertEquals(101.0, pv.vwap().doubleValue(), 1e-9);
    }

    @Test
    void futureLiveTick_isRejectedInEasternUtcAndTokyo() {
        ZonedDateTime nowNy = ZonedDateTime.of(2026, 12, 4, 10, 12, 0, 0, NY);
        LocalDateTime nowEt = nowNy.toLocalDateTime();
        ZonedDateTime futureUtc = nowNy.plusMinutes(5).withZoneSameInstant(ZoneOffset.UTC);
        ZonedDateTime futureTokyo = nowNy.plusMinutes(8).withZoneSameInstant(ZoneId.of("Asia/Tokyo"));
        LocalDateTime futureFromUtc = futureUtc.withZoneSameInstant(NY).toLocalDateTime();
        LocalDateTime futureFromTokyo = futureTokyo.withZoneSameInstant(NY).toLocalDateTime();

        ScanInputHydrator.PriceVwap fromUtc = ScanInputHydrator.resolvePriceAndVwap(
                twoBars(), live(futureFromUtc, 110.0), nowEt);
        ScanInputHydrator.PriceVwap fromTokyo = ScanInputHydrator.resolvePriceAndVwap(
                twoBars(), live(futureFromTokyo, 111.0), nowEt);
        assertEquals(ScanInputHydrator.SOURCE_LAST_COMPLETED_BAR, fromUtc.source());
        assertEquals(102.0, fromUtc.price(), 1e-9);
        assertEquals(ScanInputHydrator.SOURCE_LAST_COMPLETED_BAR, fromTokyo.source());
        assertEquals(102.0, fromTokyo.price(), 1e-9);

        ZonedDateTime tickUtc = ZonedDateTime.of(2026, 12, 4, 15, 10, 0, 0, ZoneOffset.UTC);
        LocalDateTime openEt = tickUtc.withZoneSameInstant(NY).toLocalDateTime();
        ScanInputHydrator.PriceVwap fresh = ScanInputHydrator.resolvePriceAndVwap(
                twoBars(), live(openEt, 103.5), nowEt);
        assertEquals(ScanInputHydrator.SOURCE_LIVE_TICK, fresh.source());
        assertEquals(103.5, fresh.price(), 1e-9);
    }

    @Test
    void staleLiveTick_usesLastCompletedBar() {
        ScanInputHydrator.PriceVwap pv = ScanInputHydrator.resolvePriceAndVwap(twoBars(),
                live(LocalDateTime.of(2026, 12, 4, 9, 35), 90.0), LocalDateTime.of(2026, 12, 4, 10, 12));
        assertEquals(102.0, pv.price(), 1e-9);
        assertEquals(ScanInputHydrator.SOURCE_LAST_COMPLETED_BAR, pv.source());
        assertEquals(LocalDateTime.of(2026, 12, 4, 10, 5), pv.asOf());
    }

    @Test
    void nothingAvailable_isNone() {
        ScanInputHydrator.PriceVwap pv = ScanInputHydrator.resolvePriceAndVwap(
                IntradaySessionBars.empty("X"), null, LocalDateTime.of(2026, 12, 4, 10, 12));
        assertNull(pv.price());
        assertNull(pv.asOf());
        assertEquals(ScanInputHydrator.SOURCE_NONE, pv.source());
    }

    @Test
    void missingOfficialClose_keepsLastCompletedBar_andLeavesOfficialCloseNull() {
        List<Candle> bars = new ArrayList<>();
        for (LocalTime t = LocalTime.of(9, 30); t.isBefore(LocalTime.of(15, 55)); t = t.plusMinutes(5)) {
            bars.add(bar(LocalDateTime.of(2026, 12, 4, t.getHour(), t.getMinute()), 10, 1000));
        }
        IntradaySessionBars session = IntradaySessionBars.from("SPY", bars, ZonedDateTime.of(2026, 12, 4, 16, 10, 0, 0, NY));
        assertNull(session.officialSessionClose());
        ScanInputHydrator.PriceVwap pv = ScanInputHydrator.resolvePriceAndVwap(session, null,
                LocalDateTime.of(2026, 12, 4, 16, 10));
        assertEquals(ScanInputHydrator.SOURCE_LAST_COMPLETED_BAR, pv.source());
        assertEquals(session.lastClose(), pv.price());
        assertEquals(LocalDateTime.of(2026, 12, 4, 15, 50), pv.asOf());
    }

    @Test
    void provenance_isOnTheScannerPayloadTheUiReads() {
        ScannerOpportunityDto dto = ScannerOpportunityDto.base(
                "SPY", "EARLY_CONTINUATION", "WATCH", "GREEN", "badge",
                50, 50, 50, 50, 50, 20, 40, "—", "LOW", List.of("live"), "RTH", "1.0x");
        String asOf = MarketTime.formatIso(LocalDateTime.of(2026, 12, 4, 15, 50));
        ScannerOpportunityDto shown = dto.withPriceProvenance(asOf, ScanInputHydrator.SOURCE_LAST_COMPLETED_BAR);
        assertEquals(asOf, shown.priceAsOf());
        assertEquals(ScanInputHydrator.SOURCE_LAST_COMPLETED_BAR, shown.priceSource());
        assertNull(dto.priceAsOf());
    }

    private static IntradaySessionBars twoBars() {
        return IntradaySessionBars.from("X", List.of(
                bar(LocalDateTime.of(2026, 12, 4, 10, 0), 100, 100),
                bar(LocalDateTime.of(2026, 12, 4, 10, 5), 102, 100)),
                ZonedDateTime.of(2026, 12, 4, 10, 12, 0, 0, NY));
    }

    private static LiveCandleSnapshot live(LocalDateTime open, double close) {
        BigDecimal c = BigDecimal.valueOf(close);
        return new LiveCandleSnapshot("X", open, c, c, c, c, 0);
    }

    private static Candle bar(LocalDateTime openEt, double price, long vol) {
        BigDecimal p = BigDecimal.valueOf(price);
        return Candle.builder().symbol("X").timeframe("5MIN").open(p).high(p).low(p).close(p)
                .volume(vol).openTime(openEt).closeTime(openEt.plusMinutes(5)).build();
    }
}
