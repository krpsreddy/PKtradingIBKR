package com.tradingbot.paper;

import com.tradingbot.config.PaperExecutionProperties;
import com.tradingbot.execution.paperintelligence.simulation.PaperExecutionIntelligenceCoordinator;
import com.tradingbot.livetrader.execution.ExecutionSafetyService;
import com.tradingbot.livetrader.execution.ExecutionTelemetryService;
import com.tradingbot.models.PaperExecutionRecord;
import com.tradingbot.repository.PaperExecutionRecordRepository;
import com.tradingbot.runtime.RuntimeProfileService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Closing an intraday record stores exit price, costs and realized dollars and keeps the R value. */
class PaperExecutionCloseDollarPnlTest {

    PaperExecutionRecordRepository repository;
    PaperExecutionResearchService service;
    PaperExecutionRecord record;

    @BeforeEach
    void setUp() {
        repository = mock(PaperExecutionRecordRepository.class);
        PaperExecutionIntelligenceCoordinator intel = mock(PaperExecutionIntelligenceCoordinator.class);
        when(intel.isActive()).thenReturn(false);
        service = new PaperExecutionResearchService(mock(PaperExecutionStateService.class),
                new PaperExecutionProperties(), mock(IbkrGatewaySafetyService.class),
                mock(PaperOrderPlacementService.class), repository, mock(PaperExecutionMetricsService.class),
                mock(ExecutionTelemetryService.class), mock(ExecutionSafetyService.class), intel,
                mock(RuntimeProfileService.class), mock(PaperExecutionPolicyService.class), mock(BrokerOrderGate.class));
        record = PaperExecutionRecord.builder().id(5L).symbol("AAPL").quantity(10)
                .fillPrice(new BigDecimal("100")).filledAt(Instant.parse("2026-12-08T15:00:00Z"))
                .status(PaperExecutionStatus.OPEN).build();
        when(repository.findById(5L)).thenReturn(Optional.of(record));
        when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void brokerFillCloseRecordsDollarsAndR() {
        PaperExecutionRecord closed = service.markClose(5L, new BigDecimal("102"), IntradayDollarPnl.SOURCE_BROKER_FILL);
        assertThat(closed.getStatus()).isEqualTo(PaperExecutionStatus.CLOSED);
        assertThat(closed.getClosedAt()).isNotNull();
        assertThat(closed.getFilledAt()).isEqualTo(Instant.parse("2026-12-08T15:00:00Z"));
        assertThat(closed.getExitPrice()).isEqualByComparingTo("102");
        assertThat(closed.getExitPriceSource()).isEqualTo("BROKER_FILL");
        assertThat(closed.getTransactionCosts()).isEqualByComparingTo("0.808");
        assertThat(closed.getRealizedPnl()).isEqualByComparingTo("19.192");
        assertThat(closed.getRealizedR()).isEqualByComparingTo("0.0200");
    }

    @Test
    void adaptiveCloseIsLabelledLastPrice() {
        PaperExecutionRecord closed = service.markAdaptiveClose(5L, new BigDecimal("99"), "TRAIL");
        assertThat(closed.getExitPriceSource()).isEqualTo("LAST_PRICE");
        assertThat(closed.getRealizedPnl()).isEqualByComparingTo("-10.796");
        assertThat(closed.getExitQualityNote()).isEqualTo("TRAIL");
    }

    @Test
    void closeWithoutExitPriceLeavesDollarsUnknown() {
        PaperExecutionRecord closed = service.markManualClose(5L, null);
        assertThat(closed.getStatus()).isEqualTo(PaperExecutionStatus.CLOSED);
        assertThat(closed.getExitPrice()).isNull();
        assertThat(closed.getRealizedPnl()).isNull();
        assertThat(closed.getRealizedR()).isNull();
    }
}