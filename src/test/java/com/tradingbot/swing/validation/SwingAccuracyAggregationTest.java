package com.tradingbot.swing.validation;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SwingAccuracyAggregationTest {

    @Mock
    private SwingPredictionRegistryRepository repository;

    @Test
    void zeroOutcomesAreNotAMeasuredWinRate() {
        SwingValidationDtos.SwingValidationSummaryDto summary =
                SwingValidationAggregationService.summarize(List.of(), 90);

        assertFalse(summary.accuracyDefined());
        assertEquals(0.0, summary.overallWinRate());
        assertEquals(0, summary.accuracyDenominator());
        assertEquals(0, summary.signalsEvaluated());
    }

    @Test
    void unresolvedSignalsStayOutOfTheDenominator() {
        List<SwingPredictionRegistry> rows = new ArrayList<>();
        for (int i = 0; i < 177; i++) {
            rows.add(row(SwingPredictionOutcomeStatus.OPEN, "LONG"));
        }

        SwingValidationDtos.SwingValidationSummaryDto summary =
                SwingValidationAggregationService.summarize(rows, 90);

        assertEquals(177, summary.signalsEvaluated());
        assertEquals(177, summary.unresolvedSignals());
        assertEquals(0, summary.accuracyDenominator());
        assertFalse(summary.accuracyDefined());
        assertEquals(0.0, summary.overallWinRate());
    }

    @Test
    void missingOutcomeIsUnresolvedNotALoss() {
        SwingPredictionRegistry missing = SwingPredictionRegistry.builder()
                .symbol("AAPL")
                .side("LONG")
                .build();

        SwingValidationDtos.SwingValidationSummaryDto summary =
                SwingValidationAggregationService.summarize(List.of(missing), 90);

        assertEquals(1, summary.unresolvedSignals());
        assertEquals(0, summary.accuracyDenominator());
        assertFalse(summary.accuracyDefined());
    }

    @Test
    void mixedRecordsScoreOnlyResolvedOutcomes() {
        List<SwingPredictionRegistry> rows = List.of(
                row(SwingPredictionOutcomeStatus.SUCCESS, "LONG"),
                row(SwingPredictionOutcomeStatus.PARTIAL_SUCCESS, "SHORT"),
                row(SwingPredictionOutcomeStatus.FAILURE, "LONG"),
                row(SwingPredictionOutcomeStatus.OPEN, "SHORT"),
                SwingPredictionRegistry.builder().symbol("MSFT").side("LONG").build(),
                row(SwingPredictionOutcomeStatus.EXPIRED, "LONG"),
                row(SwingPredictionOutcomeStatus.INVALIDATED, "SHORT")
        );

        SwingValidationDtos.SwingValidationSummaryDto summary =
                SwingValidationAggregationService.summarize(rows, 90);

        assertEquals(7, summary.signalsEvaluated());
        assertEquals(3, summary.accuracyDenominator());
        assertEquals(3, summary.completedTrades());
        assertEquals(2, summary.unresolvedSignals());
        assertEquals(2, summary.excludedSignals());
        assertTrue(summary.accuracyDefined());
        assertEquals(33.3, summary.overallWinRate(), 0.05);
    }

    @Test
    void genuineFailuresAreZeroPercent() {
        SwingValidationDtos.SwingValidationSummaryDto summary =
                SwingValidationAggregationService.summarize(List.of(
                        row(SwingPredictionOutcomeStatus.FAILURE, "LONG"),
                        row(SwingPredictionOutcomeStatus.FAILURE, "SHORT")
                ), 90);

        assertTrue(summary.accuracyDefined());
        assertEquals(2, summary.accuracyDenominator());
        assertEquals(0.0, summary.overallWinRate());
    }

    @Test
    void scannerBannerUsesANinetyDayWindow() {
        SwingPredictionRegistry recent = row(SwingPredictionOutcomeStatus.SUCCESS, "LONG");
        SwingPredictionRegistry older = row(SwingPredictionOutcomeStatus.FAILURE, "SHORT");
        when(repository.findSince(any())).thenAnswer(invocation -> {
            Instant since = invocation.getArgument(0);
            long days = ChronoUnit.DAYS.between(since, Instant.now());
            if (days >= 80) {
                return List.of(recent, older);
            }
            return List.of(recent);
        });

        SwingValidationAggregationService service = new SwingValidationAggregationService(repository);
        SwingValidationDtos.SwingValidationDashboardDto dashboard = service.dashboard(30);

        assertEquals(30, dashboard.summary30d().lookbackDays());
        assertEquals(100.0, dashboard.summary30d().overallWinRate());
        assertEquals(90, dashboard.scannerBanner90d().lookbackDays());
        assertEquals(2, dashboard.scannerBanner90d().accuracyDenominator());
        assertEquals(50.0, dashboard.scannerBanner90d().overallWinRate());
    }

    private static SwingPredictionRegistry row(SwingPredictionOutcomeStatus status, String side) {
        return SwingPredictionRegistry.builder()
                .symbol("AAPL")
                .side(side)
                .outcomeStatus(status)
                .currentReturnPct(BigDecimal.ONE)
                .build();
    }
}
