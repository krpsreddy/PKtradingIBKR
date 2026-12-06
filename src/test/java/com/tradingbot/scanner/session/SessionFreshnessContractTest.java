package com.tradingbot.scanner.session;

import com.tradingbot.config.PaperExecutionProperties;
import com.tradingbot.entry.EntryQualityAssessment;
import com.tradingbot.entry.EntryQualityState;
import com.tradingbot.executionintelligence.ExecutionIntelligenceCoordinator;
import com.tradingbot.executionintelligence.OpportunityIntelligenceSnapshot;
import com.tradingbot.ibkr.IBKRClientService;
import com.tradingbot.intelligence.live.ScannerRankOrder;
import com.tradingbot.intelligence.snapshot.dto.IntelligenceSnapshotDtos.ScannerOpportunityDto;
import com.tradingbot.livetrader.LiveTraderDtos.RankedOpportunityDto;
import com.tradingbot.livetrader.portfolio.CorrelationSuppressionEngine;
import com.tradingbot.livetrader.portfolio.PortfolioDecisionEngine;
import com.tradingbot.marketstructure.MarketStructureAssessment;
import com.tradingbot.bearish.BearishOperationalService;
import com.tradingbot.scanner.contract.ScannerVersions;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SessionFreshnessContractTest {

    @Test
    void fridayCloseOnSaturdayIsDisplayedAndRejectedForExecution() {
        ScannerProvenance.Facts facts = ScannerProvenance.assess(
                List.of(bar(LocalDate.of(2026, 12, 4), LocalTime.of(15, 55), 100L)),
                new QuoteObservation(109.48, at(LocalDate.of(2026, 12, 5), LocalTime.of(19, 40)).toInstant(), false, true),
                at(LocalDate.of(2026, 12, 5), LocalTime.of(19, 40)));
        String execution = FreshnessAlignment.executionFreshness(
                "LAST_COMPLETED_BAR",
                LocalDateTime.of(2026, 12, 4, 15, 55),
                LocalDateTime.of(2026, 12, 5, 19, 40));

        ScannerOpportunityDto scanner = scanner("AAPL", 80)
                .withMeasured(324.27, 1.8)
                .withPriceProvenance("2026-12-04T15:55:00-05:00", "LAST_COMPLETED_BAR")
                .withSessionFacts(facts, false, "OK", execution);
        RankedOpportunityDto ranked = passingRanked("AAPL", "LIVE").withSessionContext(scanner);

        assertEquals("LAST_SESSION_CLOSE", scanner.displayFreshness());
        assertEquals("LAST_SESSION_CLOSE", ranked.displayFreshness());
        assertEquals("STALE", scanner.executionFreshness());
        assertEquals("STALE", ranked.executionFreshness());
        assertEquals("STALE", scanner.dataFreshness());
        assertEquals("STALE", ranked.dataFreshness());
        assertEquals("DELAYED", scanner.quoteFreshness());
        assertEquals("DELAYED", ranked.quoteFreshness());
        assertEquals(true, scanner.marketClosed());
        assertEquals(true, ranked.marketClosed());
        assertEquals(80, scanner.convictionScore());
        assertEquals(150, ranked.dominanceScore());

        PortfolioDecisionEngine engine = engine();
        assertFalse(engine.passesAutoGates(ranked));
        assertEquals("Market closed", engine.autoGateBlockReason(ranked));
    }

    @Test
    void lastSessionCloseDisplayDoesNotMakeARecentBarExecutable() {
        ScannerOpportunityDto scanner = scanner("MSFT", 90)
                .withSessionFacts(
                        ScannerProvenance.assess(
                                List.of(bar(LocalDate.of(2026, 12, 4), LocalTime.of(15, 55), 80L)),
                                null,
                                at(LocalDate.of(2026, 12, 4), LocalTime.of(16, 2))),
                        true,
                        null,
                        "LAST_COMPLETED_BAR");
        RankedOpportunityDto ranked = passingRanked("MSFT", "LAST_COMPLETED_BAR").withSessionContext(scanner);

        assertEquals("LAST_SESSION_CLOSE", ranked.displayFreshness());
        assertEquals("LAST_COMPLETED_BAR", ranked.dataFreshness());
        assertEquals(true, ranked.marketClosed());
        assertFalse(engine().passesAutoGates(ranked));
        assertEquals("Market closed", engine().autoGateBlockReason(ranked));
    }

    @Test
    void openSessionLiveTickAgreesOnBothCards() {
        ZonedDateTime now = at(LocalDate.of(2026, 12, 9), LocalTime.of(10, 0));
        ScannerProvenance.Facts facts = ScannerProvenance.assess(
                List.of(bar(now.toLocalDate(), LocalTime.of(9, 55), 40L)),
                new QuoteObservation(111.0, now.toInstant(), true, false),
                now);
        String execution = FreshnessAlignment.executionFreshness(
                "LIVE_TICK", now.toLocalDateTime(), now.toLocalDateTime());
        ScannerOpportunityDto scanner = scanner("NVDA", 88)
                .withPriceProvenance("2026-12-09T10:00:00-05:00", "LIVE_TICK")
                .withSessionFacts(facts, false, null, execution);
        RankedOpportunityDto ranked = passingRanked("NVDA", "LIVE").withSessionContext(scanner);

        assertEquals("CURRENT", scanner.displayFreshness());
        assertEquals("CURRENT", ranked.displayFreshness());
        assertEquals("LIVE", scanner.quoteFreshness());
        assertEquals("LIVE", ranked.quoteFreshness());
        assertEquals("LIVE", scanner.executionFreshness());
        assertEquals("LIVE", ranked.executionFreshness());
        assertEquals(false, scanner.marketClosed());
        assertEquals(false, ranked.marketClosed());
        assertTrue(engine().passesAutoGates(ranked));
    }

    @Test
    void delayedAndMissingQuotesStayOutOfTheCandleClassification() {
        ZonedDateTime open = at(LocalDate.of(2026, 12, 9), LocalTime.of(10, 0));
        QuoteObservation delayed = new QuoteObservation(109.48, open.toInstant(), true, true);
        ScannerProvenance.Facts delayedFacts = ScannerProvenance.assess(
                List.of(bar(open.toLocalDate(), LocalTime.of(9, 55), 40L)), delayed, open);
        assertEquals("DELAYED", delayedFacts.quoteFreshness());
        assertEquals("LAST_COMPLETED_BAR", delayedFacts.priceSource());

        ScannerProvenance.Facts missing = ScannerProvenance.assess(
                List.of(bar(open.toLocalDate(), LocalTime.of(9, 55), 40L)), null, open);
        assertEquals("MISSING", missing.quoteFreshness());
        assertEquals("CURRENT", missing.dataFreshness());
    }

    @Test
    void rankingRvolKeepsItsNumberAndStatusAndIgnoresTheLabel() {
        ScannerProvenance.Facts facts = ScannerProvenance.assess(
                List.of(bar(LocalDate.of(2026, 12, 4), LocalTime.of(15, 55), 100L)),
                null,
                at(LocalDate.of(2026, 12, 5), LocalTime.of(18, 0)));
        ScannerOpportunityDto row = scanner("AAPL", 70)
                .withMeasured(100.0, 1.5)
                .withSessionFacts(facts, false, "OK", "STALE");

        assertEquals(1.5, row.rvol());
        assertEquals("OK", row.rvolStatus());
        assertEquals("9.9x", row.rvolLabel());
        assertNull(facts.rvol());
    }

    @Test
    void missingRankingRvolDoesNotBorrowASessionNumber() {
        List<ScannerBar> bars = new ArrayList<>();
        for (LocalDate date : List.of(
                LocalDate.of(2026, 12, 4),
                LocalDate.of(2026, 12, 3),
                LocalDate.of(2026, 12, 2),
                LocalDate.of(2026, 12, 1),
                LocalDate.of(2026, 11, 30),
                LocalDate.of(2026, 11, 25))) {
            LocalTime cursor = UsEquityCalendar.OPEN;
            while (cursor.isBefore(UsEquityCalendar.sessionClose(date))) {
                bars.add(bar(date, cursor, date.equals(LocalDate.of(2026, 12, 4)) ? 200L : 100L));
                cursor = cursor.plusMinutes(5);
            }
        }
        ScannerProvenance.Facts facts = ScannerProvenance.assess(
                bars, null, at(LocalDate.of(2026, 12, 5), LocalTime.of(18, 0)));
        assertEquals("AVAILABLE", facts.rvolStatus());
        assertEquals(2.0, facts.rvol());

        ScannerOpportunityDto row = scanner("AMD", 60)
                .withSessionFacts(facts, true, "INSUFFICIENT_HISTORY", "STALE");
        assertNull(row.rvol());
        assertEquals("INSUFFICIENT_HISTORY", row.rvolStatus());
    }

    @Test
    void sessionFactsDoNotChangeRankOrderOrScores() {
        ScannerProvenance.Facts facts = ScannerProvenance.assess(List.of(), null,
                at(LocalDate.of(2026, 12, 9), LocalTime.of(10, 30)));
        ScannerOpportunityDto higher = scanner("MSFT", 90).withSessionFacts(facts, true, null, "NONE");
        ScannerOpportunityDto lower = scanner("AAPL", 40).withSessionFacts(facts, true, null, "NONE");
        List<ScannerOpportunityDto> ordered = new ArrayList<>(List.of(lower, higher));
        ordered.sort(ScannerRankOrder.byDominance(row -> row.convictionScore()));

        assertEquals(List.of("MSFT", "AAPL"), ordered.stream().map(ScannerOpportunityDto::symbol).toList());
        assertEquals(90, higher.convictionScore());
        assertEquals(40, lower.convictionScore());
        assertEquals("dominance-v1", ScannerVersions.RANKING_ALGORITHM);
        assertEquals("ranked-opportunity-v1", ScannerVersions.RANKED_CONTRACT);
    }

    @Test
    void existingStaleGateStillRejectsWhenTheSessionIsOpen() {
        RankedOpportunityDto stale = passingRanked("AAPL", "STALE");
        assertFalse(engine().passesAutoGates(stale));
        assertEquals("Data freshness STALE", engine().autoGateBlockReason(stale));
    }

    private static PortfolioDecisionEngine engine() {
        PaperExecutionProperties props = mock(PaperExecutionProperties.class);
        when(props.isSimulatedFillsOnly()).thenReturn(false);
        when(props.isResearchEnabled()).thenReturn(false);
        ExecutionIntelligenceCoordinator intel = mock(ExecutionIntelligenceCoordinator.class);
        when(intel.assess(any())).thenReturn(new OpportunityIntelligenceSnapshot(
                MarketStructureAssessment.neutral(),
                new EntryQualityAssessment(EntryQualityState.CONFIRMED, 80, true, null),
                200,
                90,
                true,
                null));
        return new PortfolioDecisionEngine(
                mock(CorrelationSuppressionEngine.class),
                mock(IBKRClientService.class),
                intel,
                mock(BearishOperationalService.class),
                props);
    }

    private static ScannerOpportunityDto scanner(String symbol, int conviction) {
        return ScannerOpportunityDto.base(
                symbol, "COMPRESSION_RELEASE", "WATCH", "GREEN", "badge",
                conviction, 10, 10, 10, 10, 10, 10,
                "—", "LOW", List.of("live"), "RTH", "9.9x");
    }

    private static RankedOpportunityDto passingRanked(String symbol, String executionFreshness) {
        return new RankedOpportunityDto(
                symbol, "PERSISTENT_TREND", "BUY", "GREEN", "badge", "CONFIRMED",
                80, 5, 120, 70, 60, 150,
                List.of(), "ZONE", "LOW", false, false,
                0L, "HIGH", "PERSISTING", "RISING",
                2.0, "STOP", "TARGET", "2R", executionFreshness, 0, true, 0L, null, null,
                100.0, "LIVE_TICK", "2026-12-09T10:00:00-05:00", "OK",
                ScannerVersions.RANKING_ALGORITHM, ScannerVersions.RANKED_CONTRACT);
    }

    private static ZonedDateTime at(LocalDate date, LocalTime time) {
        return ZonedDateTime.of(date, time, UsEquityCalendar.ET);
    }

    private static ScannerBar bar(LocalDate date, LocalTime open, Long volume) {
        return new ScannerBar(LocalDateTime.of(date, open), 11, 9, 10, volume);
    }
}
