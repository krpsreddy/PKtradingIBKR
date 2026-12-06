package com.tradingbot.swing.benchmark;

import com.tradingbot.services.NyseSessionCalendar;
import com.tradingbot.swing.daily.DailyCandle;
import com.tradingbot.swing.loader.IbkrDailyHistoricalLoader;
import com.tradingbot.swing.storage.DailyCandleRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.scheduling.annotation.Scheduled;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/** Pure Mockito: no Spring context, no database, no IBKR connection. */
class BenchmarkDailyRefreshServiceTest {

    IbkrDailyHistoricalLoader loader = mock(IbkrDailyHistoricalLoader.class);
    DailyCandleRepository repo = mock(DailyCandleRepository.class);
    BenchmarkDailyRefreshProperties props = new BenchmarkDailyRefreshProperties();
    Clock clock = Clock.fixed(Instant.parse("2026-12-04T23:15:00Z"), ZoneOffset.UTC);
    BenchmarkDailyRefreshService service = new BenchmarkDailyRefreshService(props, loader, repo, clock, new NyseSessionCalendar());

    /** Service whose clock reads the given America/New_York wall time. */
    private BenchmarkDailyRefreshService at(String etIso) {
        Clock c = Clock.fixed(java.time.LocalDateTime.parse(etIso).atZone(java.time.ZoneId.of("America/New_York")).toInstant(), ZoneOffset.UTC);
        return new BenchmarkDailyRefreshService(props, loader, repo, c, new NyseSessionCalendar());
    }

    private void connected() {
        props.setEnabled(true);
        when(loader.canRequest()).thenReturn(true);
        when(loader.startLoad(anyString(), any())).thenAnswer(inv ->
                Optional.of(new IbkrDailyHistoricalLoader.DailyLoadJob(9201, inv.getArgument(0), null)));
        when(repo.findTopBySymbolOrderByDateDesc(anyString())).thenReturn(Optional.empty());
    }

    @Test
    void scheduled_onHolidays_isSkipped_withoutTouchingIbkr() {
        props.setEnabled(true);
        for (String day : new String[]{"2026-12-25", "2026-11-26", "2027-01-18", "2027-03-26", "2026-07-03", "2026-12-05"}) {
            var r = at(day + "T18:15").refresh("SCHEDULED");
            assertEquals(BenchmarkDailyRefreshService.NOT_TRADING_DAY, r.outcome(), day);
        }
        verifyNoInteractions(loader, repo);
    }

    @Test
    void scheduled_afterNormalClose_runs() {
        connected();
        assertEquals(BenchmarkDailyRefreshService.STARTED, at("2026-12-04T18:15").refresh("SCHEDULED").outcome());
    }

    @Test
    void duringTheSession_neverRuns_soNoPartialDailyBarIsPersisted() {
        props.setEnabled(true);
        for (String now : new String[]{"2026-12-07T09:30", "2026-12-07T14:00", "2026-12-07T16:10"}) {
            // 16:10 is inside the 15-minute settle window after the 16:00 close
            assertEquals(BenchmarkDailyRefreshService.SESSION_OPEN, at(now).refresh("MANUAL").outcome(), now);
        }
        verifyNoInteractions(loader);
    }

    @Test
    void earlyCloseDays_useThe1300Close() {
        connected();
        for (String day : new String[]{"2026-11-27", "2026-12-24"}) {
            assertEquals(BenchmarkDailyRefreshService.SESSION_OPEN, at(day + "T12:30").refresh("SCHEDULED").outcome(), day);
            assertEquals(BenchmarkDailyRefreshService.SESSION_OPEN, at(day + "T13:10").refresh("SCHEDULED").outcome(), day);
            assertEquals(BenchmarkDailyRefreshService.STARTED, at(day + "T13:30").refresh("SCHEDULED").outcome(), day);
        }
    }

    @Test
    void manualCatchUp_allowedOnWeekendsHolidaysAndPreMarket() {
        connected();
        assertEquals(BenchmarkDailyRefreshService.STARTED, at("2026-12-05T12:00").refresh("MANUAL").outcome());   // Saturday
        assertEquals(BenchmarkDailyRefreshService.STARTED, at("2026-12-25T11:00").refresh("MANUAL").outcome());   // Christmas
        assertEquals(BenchmarkDailyRefreshService.STARTED, at("2026-12-07T06:00").refresh("MANUAL").outcome());   // before the open
    }

    @Test
    void defaults_disabled_spyQqq_afterCloseNewYork() {
        BenchmarkDailyRefreshProperties p = new BenchmarkDailyRefreshProperties();
        assertFalse(p.isEnabled());
        assertEquals(List.of("SPY", "QQQ"), p.getSymbols());
        assertEquals("0 15 18 * * MON-FRI", p.getCron());
        assertEquals("America/New_York", p.getZone());
    }

    @Test
    void disabled_doesNothing() {
        var r = service.refresh("SCHEDULED");
        assertEquals(BenchmarkDailyRefreshService.DISABLED, r.outcome());
        verifyNoInteractions(loader, repo);
    }

    @Test
    void enabled_notConnected_skips_withoutRequestOrReconnect() {
        props.setEnabled(true);
        when(loader.canRequest()).thenReturn(false);
        var r = service.refresh("SCHEDULED");
        assertEquals(BenchmarkDailyRefreshService.NOT_CONNECTED, r.outcome());
        verify(loader).canRequest();
        verifyNoMoreInteractions(loader);
        verifyNoInteractions(repo);
    }

    @Test
    @SuppressWarnings("unchecked")
    void enabled_connected_requestsOnlySpyAndQqq_viaHistoryLoader() {
        props.setEnabled(true);
        when(loader.canRequest()).thenReturn(true);
        when(loader.startLoad(anyString(), any())).thenAnswer(inv ->
                Optional.of(new IbkrDailyHistoricalLoader.DailyLoadJob(9201, inv.getArgument(0), null)));
        when(repo.findTopBySymbolOrderByDateDesc(anyString())).thenReturn(Optional.empty());

        var r = service.refresh("SCHEDULED");

        assertEquals(BenchmarkDailyRefreshService.STARTED, r.outcome());
        assertEquals(List.of("SPY", "QQQ"), r.started());
        verify(loader).startLoad(eq("SPY"), any());
        verify(loader).startLoad(eq("QQQ"), any());
        verify(loader, times(2)).startLoad(anyString(), any());
        // the service itself never writes candles (loader does insert-missing)
        verify(repo, never()).save(any());
        verify(repo, never()).saveAll(any());
        verify(repo, never()).deleteAll();
    }

    @Test
    @SuppressWarnings("unchecked")
    void completionCallback_recordsInsertedCountAndLatestDate() {
        props.setEnabled(true);
        when(loader.canRequest()).thenReturn(true);
        ArgumentCaptor<Consumer<Integer>> cb = ArgumentCaptor.forClass(Consumer.class);
        when(loader.startLoad(anyString(), cb.capture())).thenAnswer(inv ->
                Optional.of(new IbkrDailyHistoricalLoader.DailyLoadJob(9201, inv.getArgument(0), null)));
        when(repo.findTopBySymbolOrderByDateDesc("SPY")).thenReturn(Optional.of(
                DailyCandle.builder().symbol("SPY").date(LocalDate.of(2026, 12, 4)).build()));
        when(repo.findTopBySymbolOrderByDateDesc("QQQ")).thenReturn(Optional.empty());

        service.refresh("MANUAL");
        cb.getAllValues().get(0).accept(3);   // SPY job finished, 3 missing bars inserted

        var spy = service.status().symbols().stream().filter(s -> s.symbol().equals("SPY")).findFirst().orElseThrow();
        assertEquals("COMPLETED", spy.state());
        assertEquals(3, spy.lastInserted());
        assertEquals(LocalDate.of(2026, 12, 4), spy.latestBarDate());
        var qqq = service.status().symbols().stream().filter(s -> s.symbol().equals("QQQ")).findFirst().orElseThrow();
        assertEquals("REQUESTED", qqq.state());
    }

    @Test
    void loaderRefusesOne_isPartial() {
        props.setEnabled(true);
        when(loader.canRequest()).thenReturn(true);
        when(loader.startLoad(eq("SPY"), any())).thenReturn(Optional.of(new IbkrDailyHistoricalLoader.DailyLoadJob(9201, "SPY", null)));
        when(loader.startLoad(eq("QQQ"), any())).thenReturn(Optional.empty());
        when(repo.findTopBySymbolOrderByDateDesc(anyString())).thenReturn(Optional.empty());

        var r = service.refresh("SCHEDULED");

        assertEquals(BenchmarkDailyRefreshService.PARTIAL, r.outcome());
        assertEquals(List.of("QQQ"), r.failed());
    }

    @Test
    void scheduler_delegates_andCronIsConfigurable() throws Exception {
        BenchmarkDailyRefreshService svc = mock(BenchmarkDailyRefreshService.class);
        new BenchmarkDailyRefreshScheduler(svc).afterClose();
        verify(svc).refresh("SCHEDULED");
        Scheduled s = BenchmarkDailyRefreshScheduler.class.getMethod("afterClose").getAnnotation(Scheduled.class);
        assertEquals("${swing.benchmark-refresh.cron:0 15 18 * * MON-FRI}", s.cron());
        assertEquals("${swing.benchmark-refresh.zone:America/New_York}", s.zone());
    }
}