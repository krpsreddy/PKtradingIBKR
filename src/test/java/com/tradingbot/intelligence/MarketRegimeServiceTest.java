package com.tradingbot.intelligence;

import com.tradingbot.config.TradingProperties;
import com.tradingbot.indicators.IndicatorCalculationService;
import com.tradingbot.indicators.IndicatorResult;
import com.tradingbot.intelligence.dto.MarketRegimeDto;
import com.tradingbot.models.Candle;
import com.tradingbot.repository.CandleRepository;
import com.tradingbot.services.NyseSessionCalendar;
import com.tradingbot.services.JpaTimeDelivery;
import com.tradingbot.services.MarketTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class MarketRegimeServiceTest {

    CandleRepository repo = mock(CandleRepository.class);
    IndicatorCalculationService ind = mock(IndicatorCalculationService.class);
    TradingProperties props = new TradingProperties();
    MarketRegimeService service;

    static final ZonedDateTime FRI_EVENING = LocalDateTime.parse("2026-12-04T19:40").atZone(MarketTime.MARKET_ZONE);

    @BeforeEach
    void setUp() {
        service = new MarketRegimeService(repo, props, ind, new NyseSessionCalendar());
        IndicatorResult bullish = IndicatorResult.builder()
                .ema9(BigDecimal.valueOf(103)).ema20(BigDecimal.valueOf(102)).ema50(BigDecimal.valueOf(101))
                .close(BigDecimal.valueOf(104)).vwap(BigDecimal.valueOf(100)).relativeVolume(BigDecimal.valueOf(1.2))
                .valid(true).build();
        when(ind.calculateIndicators(anyList(), anyInt())).thenReturn(bullish);
    }

    /**
     * n bars, newest first like findTop100...Desc. Wide range = no chop. {@code lastOpenColumnUtc} is the raw DB
     * column value (UTC wall clock); the Candle gets the value exactly as the JPA layer delivers it, i.e. the instant
     * as local time of the (ambient) JVM zone. Run with -Duser.timezone=UTC / Asia/Tokyo to prove zone independence.
     */
    static List<Candle> bars(String sym, LocalDateTime lastOpenColumnUtc, int n) {
        LocalDateTime lastOpenUtc = JpaTimeDelivery.fromColumn(lastOpenColumnUtc);
        List<Candle> out = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            BigDecimal px = BigDecimal.valueOf(100 + (n - i));
            out.add(Candle.builder().symbol(sym).timeframe("5MIN").openTime(lastOpenUtc.minusMinutes(5L * i))
                    .open(px).high(px.add(BigDecimal.valueOf(3))).low(px.subtract(BigDecimal.valueOf(3))).close(px)
                    .volume(1000L).build());
        }
        return out;
    }

    /** n regular-session bars (skipping nights/weekends/holidays) ending at the given raw column value, newest first. */
    static List<Candle> rthBars(String sym, LocalDateTime lastColumnUtc, int n) {
        NyseSessionCalendar cal = new NyseSessionCalendar();
        List<Candle> out = new ArrayList<>();
        LocalDateTime cur = lastColumnUtc;
        while (out.size() < n) {
            if (cal.isRegularSessionBarOpen(cur.atZone(java.time.ZoneOffset.UTC))) {
                BigDecimal px = BigDecimal.valueOf(100 + (n - out.size()));
                out.add(Candle.builder().symbol(sym).timeframe("5MIN").openTime(JpaTimeDelivery.fromColumn(cur))
                        .open(px).high(px.add(BigDecimal.valueOf(3))).low(px.subtract(BigDecimal.valueOf(3))).close(px)
                        .volume(1000L).build());
            }
            cur = cur.minusMinutes(5);
        }
        return out;
    }

    @Test
    void qqqMissing_isMarketDataUnavailable_notNeutralOrRiskOff() {
        when(repo.findTop100BySymbolAndTimeframeOrderByOpenTimeDesc(eq("SPY"), any()))
                .thenReturn(bars("SPY", LocalDateTime.parse("2026-12-04T20:55"), 78));
        when(repo.findTop100BySymbolAndTimeframeOrderByOpenTimeDesc(eq("QQQ"), any())).thenReturn(List.of());

        MarketRegimeDto dto = service.compute(FRI_EVENING);

        assertEquals(MarketRegimeDto.MARKET_DATA_UNAVAILABLE, dto.getRegime());
        assertEquals(MarketRegimeDto.MARKET_DATA_UNAVAILABLE, dto.getDataStatus());
        assertFalse(dto.isMarketDataAvailable());
        assertEquals(List.of("QQQ: no 5-min bars"), dto.getUnavailableBenchmarks());
        assertEquals("unavailable", dto.getQqqTrend());
        assertFalse(dto.isRiskOn());
        assertFalse(dto.isChoppy());
    }

    @Test
    void staleSpy_isMarketDataUnavailable() {
        when(repo.findTop100BySymbolAndTimeframeOrderByOpenTimeDesc(eq("SPY"), any()))
                .thenReturn(bars("SPY", LocalDateTime.parse("2026-05-29T19:55"), 78));
        when(repo.findTop100BySymbolAndTimeframeOrderByOpenTimeDesc(eq("QQQ"), any()))
                .thenReturn(bars("QQQ", LocalDateTime.parse("2026-12-04T20:55"), 78));

        MarketRegimeDto dto = service.compute(FRI_EVENING);

        assertEquals(MarketRegimeDto.MARKET_DATA_UNAVAILABLE, dto.getRegime());
        assertEquals(1, dto.getUnavailableBenchmarks().size());
        assertTrue(dto.getUnavailableBenchmarks().get(0).startsWith("SPY: last bar 2026-05-29"));
    }

    @Test
    void tooFewRthBars_isMarketDataUnavailable() {
        when(repo.findTop100BySymbolAndTimeframeOrderByOpenTimeDesc(eq("SPY"), any()))
                .thenReturn(bars("SPY", LocalDateTime.parse("2026-12-04T20:55"), 12));
        when(repo.findTop100BySymbolAndTimeframeOrderByOpenTimeDesc(eq("QQQ"), any()))
                .thenReturn(bars("QQQ", LocalDateTime.parse("2026-12-04T20:55"), 78));

        MarketRegimeDto dto = service.compute(FRI_EVENING);

        assertEquals(MarketRegimeDto.MARKET_DATA_UNAVAILABLE, dto.getRegime());
        assertEquals(List.of("SPY: 12 RTH 5-min bars (need 20)"), dto.getUnavailableBenchmarks());
    }

    @Test
    void bothFresh_keepsExistingClassification() {
        when(repo.findTop100BySymbolAndTimeframeOrderByOpenTimeDesc(eq("SPY"), any()))
                .thenReturn(bars("SPY", LocalDateTime.parse("2026-12-04T20:55"), 78));
        when(repo.findTop100BySymbolAndTimeframeOrderByOpenTimeDesc(eq("QQQ"), any()))
                .thenReturn(bars("QQQ", LocalDateTime.parse("2026-12-04T20:55"), 78));

        MarketRegimeDto dto = service.compute(FRI_EVENING);

        assertEquals("TRENDING_BULL", dto.getRegime());
        assertEquals(MarketRegimeDto.DATA_OK, dto.getDataStatus());
        assertTrue(dto.getUnavailableBenchmarks().isEmpty());
        assertEquals("COMPLETE", dto.getSessionStatus());
        assertEquals(LocalDate.of(2026, 12, 4), dto.getSessionDate());
        assertTrue(dto.getMissingSlots().isEmpty());
        assertTrue(dto.isOfficialCloseAvailable());
    }

    // ---- in session, values exactly as the repository layer delivers them
    private void stubBoth(String lastColumnUtc, int n) {
        when(repo.findTop100BySymbolAndTimeframeOrderByOpenTimeDesc(eq("SPY"), any()))
                .thenReturn(rthBars("SPY", LocalDateTime.parse(lastColumnUtc), n));
        when(repo.findTop100BySymbolAndTimeframeOrderByOpenTimeDesc(eq("QQQ"), any()))
                .thenReturn(rthBars("QQQ", LocalDateTime.parse(lastColumnUtc), n));
    }

    private void stubRawBoth(String lastColumnUtc, int n) {
        when(repo.findTop100BySymbolAndTimeframeOrderByOpenTimeDesc(eq("SPY"), any()))
                .thenReturn(bars("SPY", LocalDateTime.parse(lastColumnUtc), n));
        when(repo.findTop100BySymbolAndTimeframeOrderByOpenTimeDesc(eq("QQQ"), any()))
                .thenReturn(bars("QQQ", LocalDateTime.parse(lastColumnUtc), n));
    }

    private static ZonedDateTime et(String iso) {
        return LocalDateTime.parse(iso).atZone(MarketTime.MARKET_ZONE);
    }

    @Test
    void inSession_winter_freshBarsFromJpa_notUnavailable() {
        stubBoth("2026-12-07T15:25", 40);                       // column 15:25Z = 10:25 ET open
        MarketRegimeDto dto = service.compute(et("2026-12-07T10:35"));
        assertEquals(MarketRegimeDto.DATA_OK, dto.getDataStatus(), String.valueOf(dto.getUnavailableBenchmarks()));
        assertEquals("TRENDING_BULL", dto.getRegime());
        assertNull(dto.getSessionStatus(), "an in-progress session is not COMPLETE");
        assertFalse(dto.isOfficialCloseAvailable());
    }

    @Test
    void inSession_summerDst_freshBarsFromJpa_notUnavailable() {
        stubBoth("2026-10-30T14:25", 40);                       // EDT: column 14:25Z = 10:25 ET open
        MarketRegimeDto dto = service.compute(et("2026-10-30T10:35"));
        assertEquals(MarketRegimeDto.DATA_OK, dto.getDataStatus(), String.valueOf(dto.getUnavailableBenchmarks()));
    }

    @Test
    void inSession_dayAfterSpringForward_freshBarsFromJpa_notUnavailable() {
        stubBoth("2026-03-09T14:25", 40);                       // EDT again: 10:25 ET
        assertEquals(MarketRegimeDto.DATA_OK, service.compute(et("2026-03-09T10:35")).getDataStatus());
    }

    @Test
    void inSession_staleBarsFromJpa_areUnavailable() {
        stubBoth("2026-12-07T15:25", 40);                       // 10:25 ET open, now 11:05 -> 35 min old
        MarketRegimeDto dto = service.compute(et("2026-12-07T11:05"));
        assertEquals(MarketRegimeDto.MARKET_DATA_UNAVAILABLE, dto.getRegime());
        assertEquals(2, dto.getUnavailableBenchmarks().size());
    }

    // ---- calendar: holidays and early closes
    @Test
    void holidayMonday_fridayBarsAreCurrent() {
        stubBoth("2027-01-15T20:55", 78);                       // Friday 15:55 ET
        MarketRegimeDto dto = service.compute(et("2027-01-18T10:00"));   // MLK day, market closed
        assertEquals(MarketRegimeDto.DATA_OK, dto.getDataStatus(), String.valueOf(dto.getUnavailableBenchmarks()));
    }

    @Test
    void thanksgivingWeek_wednesdayBarsAreCurrentOnThursdayAndHalfDayOpen() {
        stubBoth("2026-11-25T20:55", 78);
        assertEquals(MarketRegimeDto.DATA_OK, service.compute(et("2026-11-26T10:00")).getDataStatus());
        assertEquals(MarketRegimeDto.DATA_OK, service.compute(et("2026-11-27T09:40")).getDataStatus());
        // after the first 15 minutes of the half day Wednesday's bars are old
        assertEquals(MarketRegimeDto.MARKET_DATA_UNAVAILABLE, service.compute(et("2026-11-27T10:30")).getRegime());
    }

    @Test
    void earlyClose_2026_11_27_completeSessionIsAvailableAfterTheClose() {
        stubBoth("2026-11-27T17:55", 42);                       // last bar 12:55 ET, the 42-bar half day
        MarketRegimeDto dto = service.compute(et("2026-11-27T14:00"));
        assertEquals(MarketRegimeDto.DATA_OK, dto.getDataStatus(), String.valueOf(dto.getUnavailableBenchmarks()));
        assertEquals("COMPLETE", dto.getSessionStatus());
        assertTrue(dto.isOfficialCloseAvailable());
        assertTrue(dto.getMissingSlots().isEmpty());
    }

    @Test
    void earlyClose_2026_12_24_incompleteSessionIsUnavailable() {
        stubBoth("2026-12-24T16:00", 30);                       // data stops at 11:00 ET
        MarketRegimeDto dto = service.compute(et("2026-12-24T13:30"));
        assertEquals(MarketRegimeDto.MARKET_DATA_UNAVAILABLE, dto.getRegime());
        assertTrue(dto.getUnavailableBenchmarks().get(0).contains("incomplete session"), dto.getUnavailableBenchmarks().toString());
        assertFalse(dto.isOfficialCloseAvailable());
    }

    @Test
    void barsAfterAnEarlyCloseAreNotCountedAsRegularSession() {
        // 78 bars ending 15:55 ET on a half day (impossible in reality, e.g. stray extended-hours data): only the 42 RTH bars count
        stubRawBoth("2026-11-27T20:55", 78);
        MarketRegimeDto dto = service.compute(et("2026-11-27T19:40"));
        assertEquals(MarketRegimeDto.DATA_OK, dto.getDataStatus());
    }

    @Test
    void partialInteriorGap_isUsable_listsMissingSlots_andIsNotRiskOff() {
        List<Candle> spy = new ArrayList<>(rthBars("SPY", LocalDateTime.parse("2026-12-04T20:55"), 78));
        LocalDateTime hole = JpaTimeDelivery.fromColumn(LocalDateTime.parse("2026-12-04T16:00"));
        assertTrue(spy.removeIf(c -> hole.equals(c.getOpenTime())), "11:00 ET bar must be in the fixture");
        when(repo.findTop100BySymbolAndTimeframeOrderByOpenTimeDesc(eq("SPY"), any())).thenReturn(spy);
        when(repo.findTop100BySymbolAndTimeframeOrderByOpenTimeDesc(eq("QQQ"), any()))
                .thenReturn(rthBars("QQQ", LocalDateTime.parse("2026-12-04T20:55"), 78));

        MarketRegimeDto dto = service.compute(FRI_EVENING);

        assertEquals(MarketRegimeDto.DATA_OK, dto.getDataStatus(), String.valueOf(dto.getUnavailableBenchmarks()));
        assertEquals("PARTIAL", dto.getSessionStatus());
        assertEquals("TRENDING_BULL", dto.getRegime());
        assertNotEquals("RISK_OFF", dto.getRegime());
        assertNotEquals(MarketRegimeDto.MARKET_DATA_UNAVAILABLE, dto.getRegime());
        assertTrue(dto.getMissingSlots().contains("SPY 11:00"), dto.getMissingSlots().toString());
        assertTrue(dto.isOfficialCloseAvailable(), "an interior hole does not remove the closing bar");
        assertTrue(dto.getMissingSlots().stream().noneMatch(s -> s.startsWith("QQQ ")), dto.getMissingSlots().toString());
    }

    @Test
    void missingFinalSlot_isComplete_truncatedSession_isUnavailableNotComplete() {
        List<Candle> spy = new ArrayList<>(rthBars("SPY", LocalDateTime.parse("2026-12-04T20:55"), 78));
        List<Candle> qqq = new ArrayList<>(rthBars("QQQ", LocalDateTime.parse("2026-12-04T20:55"), 78));
        LocalDateTime last = JpaTimeDelivery.fromColumn(LocalDateTime.parse("2026-12-04T20:55"));
        spy.removeIf(c -> last.equals(c.getOpenTime()));
        qqq.removeIf(c -> last.equals(c.getOpenTime()));
        when(repo.findTop100BySymbolAndTimeframeOrderByOpenTimeDesc(eq("SPY"), any())).thenReturn(spy);
        when(repo.findTop100BySymbolAndTimeframeOrderByOpenTimeDesc(eq("QQQ"), any())).thenReturn(qqq);

        MarketRegimeDto complete = service.compute(FRI_EVENING);
        assertEquals(MarketRegimeDto.DATA_OK, complete.getDataStatus(), String.valueOf(complete.getUnavailableBenchmarks()));
        assertEquals("COMPLETE", complete.getSessionStatus());
        assertTrue(complete.getMissingSlots().contains("SPY 15:55"), complete.getMissingSlots().toString());
        assertTrue(complete.getMissingSlots().contains("QQQ 15:55"), complete.getMissingSlots().toString());
        assertFalse(complete.isOfficialCloseAvailable(), "the 15:50 close must not stand in for the official close");

        stubBoth("2026-12-04T20:35", 70);
        MarketRegimeDto truncated = service.compute(FRI_EVENING);
        assertEquals(MarketRegimeDto.MARKET_DATA_UNAVAILABLE, truncated.getRegime());
        assertNotEquals("COMPLETE", truncated.getSessionStatus());
        assertNull(truncated.getSessionStatus());
        assertFalse(truncated.isRiskOn());
        assertTrue(truncated.getUnavailableBenchmarks().get(0).contains("incomplete session"),
                truncated.getUnavailableBenchmarks().toString());
    }

    @Test
    void spyAndQqqOnDifferentSessions_areUnavailable_notNeutralOrRiskOff() {
        when(repo.findTop100BySymbolAndTimeframeOrderByOpenTimeDesc(eq("SPY"), any()))
                .thenReturn(rthBars("SPY", LocalDateTime.parse("2026-12-07T14:35"), 40));
        when(repo.findTop100BySymbolAndTimeframeOrderByOpenTimeDesc(eq("QQQ"), any()))
                .thenReturn(rthBars("QQQ", LocalDateTime.parse("2026-12-04T20:55"), 78));

        MarketRegimeDto dto = service.compute(et("2026-12-07T09:38"));

        assertEquals(MarketRegimeDto.MARKET_DATA_UNAVAILABLE, dto.getRegime());
        assertEquals(MarketRegimeDto.MARKET_DATA_UNAVAILABLE, dto.getDataStatus());
        assertNotEquals("RISK_OFF", dto.getRegime());
        assertFalse(dto.isRiskOn());
        assertNull(dto.getSessionDate());
        assertEquals(1, dto.getUnavailableBenchmarks().size());
        assertTrue(dto.getUnavailableBenchmarks().get(0).contains("2026-12-07"), dto.getUnavailableBenchmarks().toString());
        assertTrue(dto.getUnavailableBenchmarks().get(0).contains("2026-12-04"), dto.getUnavailableBenchmarks().toString());
    }
}
