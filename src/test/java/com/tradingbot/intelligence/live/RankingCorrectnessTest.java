package com.tradingbot.intelligence.live;

import com.tradingbot.intelligence.snapshot.IntelligenceScoringEngine;
import com.tradingbot.intelligence.snapshot.IntelligenceSignalContext;
import com.tradingbot.intelligence.snapshot.dto.IntelligenceSnapshotDtos.ScannerOpportunityDto;
import com.tradingbot.livetrader.LiveTraderDtos.RankedOpportunityDto;
import com.tradingbot.scanner.rvol.SameTimeRvol;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.NavigableMap;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RankingCorrectnessTest {

    @Test
    void higherDominanceRanksFirst_andTiesBreakByConvictionThenSymbol() {
        ScannerOpportunityDto low = card("LOW", 90);
        ScannerOpportunityDto highConv = card("MID", 80);
        ScannerOpportunityDto lowConv = card("AAA", 40);
        List<ScannerOpportunityDto> rows = new ArrayList<>(List.of(lowConv, low, highConv));
        rows.sort(ScannerRankOrder.byDominance(o -> switch (o.symbol()) {
            case "LOW" -> 10;
            case "MID", "AAA" -> 70;
            default -> 0;
        }));
        assertEquals(List.of("MID", "AAA", "LOW"), rows.stream().map(ScannerOpportunityDto::symbol).toList());
    }

    @Test
    void equalDominanceDoesNotFallThroughToAlphabeticalFirst() {
        ScannerOpportunityDto a = card("AAA", 10);
        ScannerOpportunityDto z = card("ZZZ", 90);
        List<ScannerOpportunityDto> rows = new ArrayList<>(List.of(a, z));
        rows.sort(ScannerRankOrder.byDominance(o -> 40));
        assertEquals("ZZZ", rows.get(0).symbol());
    }

    @Test
    void liveTickIsLive_completedBarIsNot_staleAndMissingStayDistinct() {
        LocalDateTime now = LocalDateTime.of(2026, 12, 4, 10, 12);
        assertEquals("LIVE", PriceFreshness.from("LIVE_TICK", now.minusMinutes(2), now));
        assertEquals("LAST_COMPLETED_BAR", PriceFreshness.from("LAST_COMPLETED_BAR", now.minusMinutes(5), now));
        assertEquals("HISTORICAL", PriceFreshness.from("HISTORICAL", now.minusMinutes(1), now));
        assertEquals("STALE", PriceFreshness.from("LIVE_TICK", now.minusMinutes(11), now));
        assertEquals("STALE", PriceFreshness.from("LAST_COMPLETED_BAR", now.minusMinutes(20), now));
        assertEquals("TIME_MISSING", PriceFreshness.from("LIVE_TICK", null, now));
        assertEquals("NONE", PriceFreshness.from(null, now, now));
        assertEquals("NONE", PriceFreshness.from("NONE", now, now));
    }

    @Test
    void sameTimeRvol_usesCumulativeVolumeThroughTheSameSlot() {
        LocalDate today = LocalDate.of(2026, 12, 8);
        NavigableMap<LocalDate, long[]> slots = new TreeMap<>();
        for (LocalDate day : List.of(
                LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 2), LocalDate.of(2026, 12, 3),
                LocalDate.of(2026, 12, 4), LocalDate.of(2026, 12, 7))) {
            slots.put(day, new long[] {100, 100});
        }
        slots.put(today, new long[] {200, 200});
        SameTimeRvol.Result result = SameTimeRvol.compute(slots, today, 2);
        assertEquals(SameTimeRvol.OK, result.status());
        assertEquals(5, result.sessionsUsed());
        assertEquals(400, result.todayCumulative());
        assertEquals(200, result.baselineCumulative());
        assertEquals(2.0, result.rvol(), 1e-9);
    }

    @Test
    void sameTimeRvol_earlySession_missingSlot_earlyClose_andShortHistory() {
        LocalDate today = LocalDate.of(2026, 12, 8);
        NavigableMap<LocalDate, long[]> slots = history(today);
        SameTimeRvol.Result early = SameTimeRvol.compute(slots, today, 1);
        assertEquals(SameTimeRvol.OK, early.status());
        assertEquals(2.0, early.rvol(), 1e-9);

        long[] broken = slots.get(today).clone();
        broken[1] = -1;
        slots.put(today, broken);
        assertEquals(SameTimeRvol.MISSING_INTERVALS, SameTimeRvol.compute(slots, today, 2).status());
        assertNull(SameTimeRvol.compute(slots, today, 2).rvol());

        NavigableMap<LocalDate, long[]> half = new TreeMap<>();
        half.put(LocalDate.of(2026, 11, 27), new long[] {50});
        half.put(LocalDate.of(2026, 11, 25), new long[] {40, 40});
        assertEquals(SameTimeRvol.INSUFFICIENT_HISTORY, SameTimeRvol.compute(half, LocalDate.of(2026, 11, 27), 1).status());
        assertNull(SameTimeRvol.compute(half, LocalDate.of(2026, 11, 27), 1).rvol());

        long[] open = slots.get(today).clone();
        open = new long[] {200, 200, 1_000_000};
        slots.put(today, open);
        SameTimeRvol.Result incomplete = SameTimeRvol.compute(slots, today, 2);
        assertEquals(2.0, incomplete.rvol(), 1e-9);

        NavigableMap<LocalDate, long[]> withShortPrior = history(today);
        withShortPrior.put(LocalDate.of(2026, 11, 27), new long[] {9_999_999});
        SameTimeRvol.Result skippedShortPrior = SameTimeRvol.compute(withShortPrior, today, 2);
        assertEquals(5, skippedShortPrior.sessionsUsed());
        assertEquals(2.0, skippedShortPrior.rvol(), 1e-9);
    }

    @Test
    void holidayIsNotAComparableSession_andAClosedDayHasNoRvol() {
        NavigableMap<LocalDate, long[]> slots = new TreeMap<>();
        slots.put(LocalDate.of(2026, 11, 26), new long[] {999, 999});
        slots.put(LocalDate.of(2026, 12, 8), new long[] {100, 100});
        assertEquals(SameTimeRvol.NO_SESSION, SameTimeRvol.compute(slots, LocalDate.of(2026, 11, 26), 2).status());
    }

    @Test
    void vwapFractionMatchesThresholds_andTrendUpIsNotChop() {
        IntelligenceScoringEngine engine = new IntelligenceScoringEngine();
        int near = engine.score(ctx(0.001, null, null)).continuationPersistence();
        int insideBand = engine.score(ctx(0.01, null, null)).continuationPersistence();
        assertTrue(insideBand > near, "1 percent is inside the 0.5–2.5 percent band; 0.1 percent is not");

        int trendUp = engine.score(ctx(0.0, null, "TREND_UP")).institutionalPressure();
        int missing = engine.score(ctx(0.0, null, null)).institutionalPressure();
        int chop = engine.score(ctx(0.0, null, "CHOP")).institutionalPressure();
        assertTrue(trendUp > missing);
        assertTrue(missing >= chop);
        assertEquals(missing, engine.score(ctx(0.0, null, "TREND_DOWN")).institutionalPressure());
    }

    @Test
    void missingRvolDoesNotChangeTheScoreTheWayARealRvolDoes() {
        IntelligenceScoringEngine engine = new IntelligenceScoringEngine();
        int missing = engine.score(ctx(0.0, null, "TREND_UP")).continuationVelocity();
        int hot = engine.score(ctx(0.0, 2.5, "TREND_UP")).continuationVelocity();
        assertTrue(hot > missing);
        int persistMissing = engine.score(ctx(0.0, null, "TREND_UP")).continuationPersistence();
        int persistGate = engine.score(ctx(0.0, 1.5, "TREND_UP")).continuationPersistence();
        assertTrue(persistGate > persistMissing);
    }

    @Test
    void evaluationPriceStaysDistinctFromAQuote() {
        RankedOpportunityDto row = new RankedOpportunityDto(
                "SPY", "TREND_UP", "WATCH", "GREEN", "badge", "DEVELOPING",
                60, 4, 40, 50, 40, 70, List.of("live"), "—", "LOW", false, false, 0,
                "MEDIUM", "PERSISTING", "FLAT", null, "—", "—", "—", "LAST_COMPLETED_BAR",
                0, true, 0, null, null, 101.25, "LAST_COMPLETED_BAR", "2026-12-04T15:10:00-05:00",
                SameTimeRvol.INSUFFICIENT_HISTORY,
                com.tradingbot.scanner.contract.ScannerVersions.RANKING_ALGORITHM,
                com.tradingbot.scanner.contract.ScannerVersions.RANKED_CONTRACT);
        assertEquals(101.25, row.evaluationPrice());
        assertEquals("LAST_COMPLETED_BAR", row.priceSource());
        assertEquals("LAST_COMPLETED_BAR", row.dataFreshness());
        assertNull(row.rvol());
        assertEquals(SameTimeRvol.INSUFFICIENT_HISTORY, row.rvolStatus());
    }

    private static ScannerOpportunityDto card(String symbol, int conviction) {
        return ScannerOpportunityDto.base(
                symbol, "EARLY_CONTINUATION", "WATCH", "GREEN", "badge",
                conviction, 50, 50, 50, 50, 20, 40, "—", "LOW", List.of("live"), "RTH", "—");
    }

    private static NavigableMap<LocalDate, long[]> history(LocalDate today) {
        NavigableMap<LocalDate, long[]> slots = new TreeMap<>();
        for (LocalDate day : List.of(
                LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 2), LocalDate.of(2026, 12, 3),
                LocalDate.of(2026, 12, 4), LocalDate.of(2026, 12, 7))) {
            slots.put(day, new long[] {100, 100});
        }
        slots.put(today, new long[] {200, 200});
        return slots;
    }

    private static IntelligenceSignalContext ctx(double vwapFraction, Double rvol, String regime) {
        return new IntelligenceSignalContext(
                "id", "SPY", "2026-12-04", 0, 0, regime, "LIVE_SCAN",
                rvol, vwapFraction, null, null, false, null, 100.0, 30, 0);
    }
}
