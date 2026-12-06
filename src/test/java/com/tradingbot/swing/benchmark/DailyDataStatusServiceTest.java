package com.tradingbot.swing.benchmark;

import com.tradingbot.swing.daily.DailyCandle;
import org.junit.jupiter.api.Test;

import com.tradingbot.services.NyseSessionCalendar;
import com.tradingbot.services.TradingSymbolService;
import com.tradingbot.swing.daily.trend.DailyTrendComputationEngine;
import com.tradingbot.swing.storage.DailyCandleRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class DailyDataStatusServiceTest {

    static DailyCandle bar(String d) {
        return DailyCandle.builder().symbol("SPY").date(LocalDate.parse(d)).build();
    }

    @Test
    void benchmarkState() {
        LocalDate last = LocalDate.of(2026, 12, 4);
        assertEquals("MISSING", DailyDataStatusService.benchmark("QQQ", List.of(), last).state());
        assertEquals("STALE", DailyDataStatusService.benchmark("SPY", List.of(bar("2025-05-30"), bar("2026-05-29")), last).state());
        var fresh = DailyDataStatusService.benchmark("SPY", List.of(bar("2026-12-03"), bar("2026-12-04")), last);
        assertEquals("FRESH", fresh.state());
        assertEquals(2, fresh.bars());
        assertEquals(LocalDate.of(2026, 12, 4), fresh.lastDate());
    }

    private DailyDataStatusService.DataStatus statusAt(String etIso, String spyLast) {
        DailyCandleRepository repo = mock(DailyCandleRepository.class);
        when(repo.findBySymbolOrderByDateAsc("SPY")).thenReturn(List.of(bar(spyLast)));
        when(repo.findBySymbolOrderByDateAsc("QQQ")).thenReturn(List.of(bar(spyLast)));
        TradingSymbolService symbols = mock(TradingSymbolService.class);
        when(symbols.findScanEnabled()).thenReturn(List.of());
        Clock clock = Clock.fixed(LocalDateTime.parse(etIso).atZone(ZoneId.of("America/New_York")).toInstant(), ZoneId.of("UTC"));
        return new DailyDataStatusService(repo, mock(DailyTrendComputationEngine.class), symbols, new NyseSessionCalendar(), clock).status();
    }

    @Test
    void lastSession_isCalendarAware_holidayWeekendEarlyClose() {
        // MLK Monday: Friday's bar is the current one
        var mlk = statusAt("2027-01-18T10:00", "2027-01-15");
        assertEquals(LocalDate.of(2027, 1, 15), mlk.lastSession());
        assertEquals("FRESH", mlk.benchmarks().get(0).state());
        assertEquals("OK", mlk.marketDataStatus());
        // Tuesday after the close: Friday's bar is now stale
        var tue = statusAt("2027-01-19T17:00", "2027-01-15");
        assertEquals(LocalDate.of(2027, 1, 19), tue.lastSession());
        assertEquals("STALE", tue.benchmarks().get(0).state());
        assertEquals("MARKET_DATA_UNAVAILABLE", tue.marketDataStatus());
        // half day: after 13:00 the session is complete, so today's daily bar is expected
        assertEquals(LocalDate.of(2026, 11, 27), statusAt("2026-11-27T13:30", "2026-11-27").lastSession());
        assertEquals(LocalDate.of(2026, 11, 25), statusAt("2026-11-27T12:00", "2026-11-25").lastSession());
        // Thanksgiving: Wednesday
        assertEquals(LocalDate.of(2026, 11, 25), statusAt("2026-11-26T18:00", "2026-11-25").lastSession());
        // Saturday: Friday
        assertEquals(LocalDate.of(2026, 12, 4), statusAt("2026-12-05T12:00", "2026-12-04").lastSession());
    }
}
