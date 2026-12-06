package com.tradingbot.paper;

import com.tradingbot.config.PaperExecutionProperties;
import com.tradingbot.models.PaperExecutionRecord;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PaperPortfolioMathTest {

    private static final ZoneId NEW_YORK = PaperPortfolioMath.NEW_YORK;

    @Test
    void oneOpenSimulatedAaplStaysOpenAndIsTheExcursionPopulation() {
        PaperExecutionRecord aapl = open("AAPL", PaperExecutionStatus.OPEN, true, null);
        aapl.setMfeR(new BigDecimal("0.1102"));
        aapl.setMaeR(new BigDecimal("-0.0769"));
        aapl.setRegime("COMPRESSION_RELEASE");
        aapl.setQuantity(1);

        PaperPortfolioMath.Result result = PaperPortfolioMath.capture(List.of(aapl), record -> true, Instant.parse("2026-12-05T22:00:00Z"));

        assertEquals(PaperExecutionStatus.OPEN, aapl.getStatus());
        assertEquals(List.of(aapl), result.active());
        assertEquals(1, result.pnl().openPositions());
        assertEquals(1, result.pnl().activeRecordCount());
        assertEquals(1, result.population().openPositionCount());
        assertEquals(0, result.pnl().closedToday());
        assertEquals(0, result.pnl().closedAllTime());
        assertNull(result.pnl().unrealizedSumR());
        assertEquals(new BigDecimal("0.1102"), result.pnl().sumFavorableExcursion());
        assertEquals(new BigDecimal("0.1102"), result.pnl().avgFavorableExcursion());
        assertEquals(new BigDecimal("-0.0769"), result.pnl().avgAdverseExcursion());
        assertEquals(1, result.pnl().excursionSampleCount());
        assertEquals("ENTRY_PRICE_FRACTION", result.pnl().excursionUnit());
        assertEquals(PaperPortfolioMath.AVAILABLE, result.population().snapshotStatus());
        assertEquals(ExecutionSource.SIMULATED, PositionLifecycleMapper.resolveExecutionSource(aapl));
    }

    @Test
    void openIbkrPaperAndPartialAreOpenPendingAndRejectedAreNotAveraged() {
        PaperExecutionRecord ibkr = open("MSFT", PaperExecutionStatus.OPEN, false, 42);
        ibkr.setMfeR(new BigDecimal("0.20"));
        ibkr.setMaeR(new BigDecimal("-0.05"));
        PaperExecutionRecord partial = open("NVDA", PaperExecutionStatus.PARTIALLY_FILLED, false, 7);
        partial.setMfeR(new BigDecimal("0.10"));
        PaperExecutionRecord pending = open("AMD", PaperExecutionStatus.PENDING, false, null);
        pending.setMfeR(new BigDecimal("9"));
        pending.setMaeR(new BigDecimal("-9"));
        PaperExecutionRecord rejected = open("INTC", PaperExecutionStatus.REJECTED, false, null);
        rejected.setMfeR(new BigDecimal("8"));

        PaperPortfolioMath.Result result = PaperPortfolioMath.capture(
                List.of(ibkr, partial, pending, rejected), record -> true, Instant.parse("2026-12-05T22:00:00Z"));

        assertEquals(List.of("MSFT", "NVDA"), result.active().stream().map(PaperExecutionRecord::getSymbol).toList());
        assertEquals(2, result.pnl().openPositions());
        assertEquals(2, result.population().activeRecordCount());
        assertEquals(new BigDecimal("0.1500"), result.pnl().avgFavorableExcursion());
        assertEquals(2, result.pnl().excursionSampleCount());
        assertEquals(ExecutionSource.IBKR_PAPER, PositionLifecycleMapper.resolveExecutionSource(ibkr));
        assertEquals(ExecutionSource.SIMULATED, PositionLifecycleMapper.resolveExecutionSource(pending));
    }

    @Test
    void eligibilityFilterRemovesSimulatedFromTheListWithoutRewritingIt() {
        PaperExecutionRecord aapl = open("AAPL", PaperExecutionStatus.OPEN, true, null);
        PaperExecutionRecord ibkr = open("MSFT", PaperExecutionStatus.OPEN, false, 11);
        PaperExecutionProperties properties = new PaperExecutionProperties();
        properties.getResearch().setEnabled(true);
        properties.setSimulatedFillsOnly(false);
        PaperExecutionPolicyService policy = new PaperExecutionPolicyService(properties);

        PaperPortfolioMath.Result result = PaperPortfolioMath.capture(
                new ArrayList<>(List.of(aapl, ibkr)), policy::isEligibleOpenPosition, Instant.parse("2026-12-05T22:00:00Z"));

        assertEquals(PaperExecutionStatus.OPEN, aapl.getStatus());
        assertTrue(aapl.getSimulatedFill());
        assertEquals(List.of("MSFT"), result.active().stream().map(PaperExecutionRecord::getSymbol).toList());
        assertEquals(1, result.pnl().openPositions());
        assertFalse(policy.isSimulatedModeActive());
    }

    @Test
    void researchDisabledKeepsTheExistingSimulatedRowEligible() {
        PaperExecutionProperties properties = new PaperExecutionProperties();
        properties.getResearch().setEnabled(false);
        properties.setSimulatedFillsOnly(false);
        PaperExecutionPolicyService policy = new PaperExecutionPolicyService(properties);
        PaperExecutionRecord aapl = open("AAPL", PaperExecutionStatus.OPEN, true, null);

        assertTrue(policy.isEligibleOpenPosition(aapl));
        assertEquals("IBKR_PAPER_EXECUTION", policy.executionModeLabel());
    }

    @Test
    void closedTodayUsesNewYorkCalendarDayAndRealizedSumIsNotAnAverage() {
        ZonedDateTime midnight = ZonedDateTime.of(2026, 12, 6, 0, 0, 0, 0, NEW_YORK);
        PaperExecutionRecord today = closed("TODAY", midnight.toInstant(), new BigDecimal("1"));
        PaperExecutionRecord previous = closed("YDAY", midnight.minusSeconds(1).toInstant(), new BigDecimal("3"));

        PaperPortfolioMath.Result result = PaperPortfolioMath.capture(
                List.of(today, previous), record -> true, midnight.toInstant());

        assertEquals(0, result.pnl().openPositions());
        assertEquals(1, result.pnl().closedToday());
        assertEquals(2, result.pnl().closedAllTime());
        assertEquals(2, result.analytics().getClosedCount());
        assertEquals(new BigDecimal("4.0000"), result.pnl().realizedSumR());
        assertEquals(new BigDecimal("2.0000"), result.pnl().avgRealizedR());
        assertNull(result.pnl().unrealizedSumR());
    }

    @Test
    void emptyPopulationHasNoAveragesAndCountsMatch() {
        PaperPortfolioMath.Result result = PaperPortfolioMath.capture(List.of(), record -> true, Instant.parse("2026-12-05T22:00:00Z"));
        assertTrue(result.active().isEmpty());
        assertEquals(0, result.pnl().openPositions());
        assertEquals(0, result.population().recordCount());
        assertNull(result.pnl().avgFavorableExcursion());
        assertNull(result.pnl().avgAdverseExcursion());
        assertEquals(0, result.pnl().excursionSampleCount());
        assertEquals(PaperPortfolioMath.EXCLUDED_STATUSES, result.population().excursionExcludedStatuses());
    }

    @Test
    void unavailableSnapshotDoesNotReportZeroCounts() {
        var pnl = PaperPortfolioMath.unavailablePnl(Instant.parse("2026-12-05T22:00:00Z"));
        var population = PaperPortfolioMath.unavailable(Instant.parse("2026-12-05T22:00:00Z"));

        assertEquals(PaperPortfolioMath.UNAVAILABLE, pnl.snapshotStatus());
        assertNull(pnl.openPositions());
        assertNull(pnl.closedToday());
        assertNull(pnl.closedAllTime());
        assertNull(pnl.realizedSumR());
        assertNull(pnl.unrealizedSumR());
        assertNull(pnl.sumFavorableExcursion());
        assertNull(pnl.avgFavorableExcursion());
        assertNull(pnl.excursionSampleCount());
        assertEquals(PaperPortfolioMath.UNAVAILABLE, population.snapshotStatus());
        assertNull(population.recordCount());
        assertNull(population.openPositionCount());
        assertNull(population.closedToday());
        assertNull(population.closedAllTime());
    }

    @Test
    void repeatedCaptureOfTheSameRowsStaysConsistent() {
        PaperExecutionRecord aapl = open("AAPL", PaperExecutionStatus.OPEN, true, null);
        aapl.setMfeR(new BigDecimal("0.1102"));
        List<PaperExecutionRecord> rows = List.of(aapl);
        Instant now = Instant.parse("2026-12-05T22:00:00Z");
        PaperPortfolioMath.Result first = PaperPortfolioMath.capture(rows, record -> true, now);
        PaperPortfolioMath.Result second = PaperPortfolioMath.capture(rows, record -> true, now);
        assertEquals(first.pnl().openPositions(), second.active().size());
        assertEquals(first.population().openPositionCount(), first.active().size());
        assertEquals(first.analytics().getOpenCount(), first.active().size());
        assertEquals(first.pnl().avgFavorableExcursion(), second.pnl().avgFavorableExcursion());
        assertEquals(first.population().snapshotAtEpochMs(), second.population().snapshotAtEpochMs());
    }

    private static PaperExecutionRecord open(
            String symbol, PaperExecutionStatus status, boolean simulated, Integer ibkrOrderId
    ) {
        PaperExecutionRecord record = new PaperExecutionRecord();
        record.setSymbol(symbol);
        record.setStatus(status);
        record.setSimulatedFill(simulated);
        record.setIbkrOrderId(ibkrOrderId);
        record.setQuantity(1);
        record.setExecutionMode(PaperExecutionMode.OFF);
        return record;
    }

    private static PaperExecutionRecord closed(String symbol, Instant closedAt, BigDecimal realized) {
        PaperExecutionRecord record = open(symbol, PaperExecutionStatus.CLOSED, false, 1);
        record.setClosedAt(closedAt);
        record.setRealizedR(realized);
        return record;
    }
}
