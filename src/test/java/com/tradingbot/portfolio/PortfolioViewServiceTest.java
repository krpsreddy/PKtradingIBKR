package com.tradingbot.portfolio;

import com.tradingbot.api.dto.PaperExecutionDtos;
import com.tradingbot.models.PaperExecutionRecord;
import com.tradingbot.paper.ActivePositionViewService;
import com.tradingbot.paper.PaperExecutionResearchService;
import com.tradingbot.paper.PaperExecutionStatus;
import com.tradingbot.strategy.IntradaySignalEngineStrategy;
import com.tradingbot.strategy.StrategyIds;
import com.tradingbot.strategy.StrategyRegistry;
import com.tradingbot.strategy.StrategySelectionService;
import com.tradingbot.strategy.pkj025.Pkj025DailyService;
import com.tradingbot.strategy.pkj025.Pkj025Dtos;
import com.tradingbot.strategy.pkj025.Pkj025Properties;
import com.tradingbot.strategy.pkj025.Pkj025Strategy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PortfolioViewServiceTest {

    PortfolioViewService service;
    StrategySelectionService selection;
    PaperExecutionResearchService research;
    ActivePositionViewService activeView;
    Pkj025DailyService pkj025;
    Pkj025Strategy pkjStrategy;

    @BeforeEach
    void setUp() {
        pkjStrategy = new Pkj025Strategy(new Pkj025Properties());
        StrategyRegistry registry = new StrategyRegistry(List.of(new IntradaySignalEngineStrategy(), pkjStrategy));
        selection = mock(StrategySelectionService.class);
        when(selection.activeStrategyId()).thenReturn(StrategyIds.PKJ_025);
        when(selection.isActive(StrategyIds.PKJ_025)).thenReturn(true);
        when(selection.isActive(StrategyIds.INTRADAY)).thenReturn(false);
        research = mock(PaperExecutionResearchService.class);
        activeView = mock(ActivePositionViewService.class);
        pkj025 = mock(Pkj025DailyService.class);
        service = new PortfolioViewService(registry, selection, research, activeView, pkj025);

        // Same source id (7) in both stores: keys must still be unique.
        PaperExecutionDtos.PaperExecutionRecordDto intra = PaperExecutionDtos.PaperExecutionRecordDto.builder()
                .id(7L).symbol("AAPL").quantity(10).fillPrice(new BigDecimal("100.00"))
                .currentPrice(new BigDecimal("101.50")).unrealizedPnL(new BigDecimal("15.00"))
                .unrealizedPnLPercent(new BigDecimal("1.50")).status(PaperExecutionStatus.FILLED).build();
        when(research.activeRecords()).thenReturn(List.of());
        when(activeView.enrichActive(any())).thenReturn(List.of(intra));
        when(research.history()).thenReturn(List.of(
                PaperExecutionRecord.builder().status(PaperExecutionStatus.CLOSED).realizedR(new BigDecimal("2.0")).build(),
                PaperExecutionRecord.builder().status(PaperExecutionStatus.CLOSED).realizedR(new BigDecimal("-1.0")).build(),
                PaperExecutionRecord.builder().status(PaperExecutionStatus.BLOCKED).build()));
        when(pkj025.dashboard()).thenReturn(dashboard());
    }

    Pkj025Dtos.Dashboard dashboard() {
        Pkj025Dtos.OpenPositionDto p1 = new Pkj025Dtos.OpenPositionDto(7L, "MSFT", LocalDate.of(2026, 12, 3), 400.0, 25,
                410.0, LocalDate.of(2026, 12, 7), 10250.0, 250.0, 2.5, 3, false, null, null);
        Pkj025Dtos.OpenPositionDto p2 = new Pkj025Dtos.OpenPositionDto(8L, "NVDA", LocalDate.of(2026, 12, 1), 150.0, 60,
                155.0, LocalDate.of(2026, 12, 7), 9300.0, 300.0, 3.33, 5, true, "CLOSE_ABOVE_SMA5",
                LocalDate.of(2026, 12, 8));
        Pkj025Dtos.PerformanceDto perf = new Pkj025Dtos.PerformanceDto(136, 80, 56, 58.82, 1.14, 4718.60, 550.0,
                34.7, 105268.6, 100000.0, 5.27);
        Pkj025Dtos.ExposureDto exp = new Pkj025Dtos.ExposureDto(2, 10, 19550.0, 18.6, 85718.6, 0, 1);
        return new Pkj025Dtos.Dashboard(pkjStrategy.descriptor(), true, StrategyIds.PKJ_025, "1D", "SIMULATOR", null,
                LocalDate.of(2026, 12, 7), List.of(), List.of(), List.of(p1, p2), List.of(p2), List.of(), perf, exp,
                List.of());
    }

    @Test
    void allPositionsAreLabelledWithTheirStrategy() {
        PortfolioDtos.PositionsResponse r = service.positions(null);
        assertThat(r.filter()).isEqualTo("ALL");
        assertThat(r.count()).isEqualTo(3);
        assertThat(r.positions()).extracting(PortfolioDtos.PositionRow::strategyId)
                .containsExactly(StrategyIds.INTRADAY, StrategyIds.PKJ_025, StrategyIds.PKJ_025);
        assertThat(r.positions()).extracting(PortfolioDtos.PositionRow::key).doesNotHaveDuplicates()
                .contains("INTRADAY_SIGNAL_ENGINE:7", "PKJ-025:7");
        assertThat(r.strategies()).extracting(PortfolioDtos.StrategyCount::openPositions).containsExactly(1, 2);
        assertThat(r.activeStrategyId()).isEqualTo(StrategyIds.PKJ_025);
    }

    @Test
    void onlyIntradayRowsAllowExitActions() {
        PortfolioDtos.PositionsResponse r = service.positions("ALL");
        for (PortfolioDtos.PositionRow row : r.positions()) {
            assertThat(row.actionsAllowed()).isEqualTo(StrategyIds.INTRADAY.equals(row.strategyId()));
        }
        PortfolioDtos.PositionRow nvda = r.positions().stream().filter(x -> "NVDA".equals(x.symbol())).findFirst()
                .orElseThrow();
        assertThat(nvda.exitCandidate()).isTrue();
        assertThat(nvda.exitOn()).isEqualTo("2026-12-08");
        assertThat(nvda.heldUnit()).isEqualTo("SESSIONS");
        assertThat(nvda.source()).isEqualTo("strategy_position");
    }

    @Test
    void filterByStrategy() {
        assertThat(service.positions("PKJ-025").positions()).extracting(PortfolioDtos.PositionRow::symbol)
                .containsExactly("MSFT", "NVDA");
        assertThat(service.positions("intraday_signal_engine").positions())
                .extracting(PortfolioDtos.PositionRow::symbol).containsExactly("AAPL");
        assertThat(service.positions("PKJ-025").strategies()).hasSize(2);
        assertThatThrownBy(() -> service.positions("NOPE")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void combinedPnlEqualsSumOfPerStrategyDollars() {
        PortfolioDtos.PnlResponse r = service.pnl();
        assertThat(r.byStrategy()).extracting(PortfolioDtos.StrategyPnl::strategyId)
                .containsExactly(StrategyIds.INTRADAY, StrategyIds.PKJ_025);
        PortfolioDtos.StrategyPnl intra = r.byStrategy().get(0);
        PortfolioDtos.StrategyPnl pkj = r.byStrategy().get(1);
        assertThat(intra.realizedPnl()).isNull();
        assertThat(intra.realizedDollarsAvailable()).isFalse();
        assertThat(intra.realizedR()).isEqualTo(1.0);
        assertThat(intra.closedTrades()).isEqualTo(2);
        assertThat(intra.profitFactor()).isEqualTo(2.0);
        assertThat(intra.profitFactorUnit()).isEqualTo("R");
        assertThat(pkj.realizedPnl()).isEqualTo(4718.60);
        assertThat(pkj.profitFactor()).isEqualTo(1.14);
        assertThat(r.combined().realizedPnl()).isEqualTo(4718.60);
        assertThat(r.combined().unrealizedPnl()).isEqualTo(15.0 + 550.0);
        assertThat(r.combined().totalPnl()).isEqualTo(4718.60 + 15.0 + 550.0);
        assertThat(r.combined().closedTrades()).isEqualTo(138);
        assertThat(r.combined().openPositions()).isEqualTo(3);
        assertThat(r.combined().realizedIncludes()).containsExactly(StrategyIds.PKJ_025);
    }

    @Test
    void oneFailingStoreDoesNotHideTheOther() {
        when(pkj025.dashboard()).thenThrow(new IllegalStateException("db down"));
        PortfolioDtos.PositionsResponse r = service.positions("ALL");
        assertThat(r.positions()).extracting(PortfolioDtos.PositionRow::symbol).containsExactly("AAPL");
        assertThat(r.warnings()).anyMatch(w -> w.contains("PKJ-025"));
    }

    @Test
    void intradayRealizedDollarsOnlyWhereExitPriceRecorded() {
        when(research.history()).thenReturn(List.of(
                PaperExecutionRecord.builder().status(PaperExecutionStatus.CLOSED).realizedR(new BigDecimal("0.02"))
                        .fillPrice(new BigDecimal("100")).exitPrice(new BigDecimal("102")).quantity(10)
                        .transactionCosts(new BigDecimal("0.808")).realizedPnl(new BigDecimal("19.192")).build(),
                PaperExecutionRecord.builder().status(PaperExecutionStatus.CLOSED).realizedR(new BigDecimal("-0.01"))
                        .fillPrice(new BigDecimal("50")).exitPrice(new BigDecimal("49.5")).quantity(20)
                        .transactionCosts(new BigDecimal("0.796")).realizedPnl(new BigDecimal("-10.796")).build(),
                // Closed before exit prices were recorded: R only, never estimated.
                PaperExecutionRecord.builder().status(PaperExecutionStatus.CLOSED).realizedR(new BigDecimal("0.5"))
                        .fillPrice(new BigDecimal("10")).quantity(1).build(),
                PaperExecutionRecord.builder().status(PaperExecutionStatus.BLOCKED).build()));
        PortfolioDtos.PnlResponse r = service.pnl();
        PortfolioDtos.StrategyPnl intra = r.byStrategy().get(0);
        assertThat(intra.closedTrades()).isEqualTo(3);
        assertThat(intra.realizedDollarsAvailable()).isTrue();
        assertThat(intra.realizedPnl()).isEqualTo(8.4);
        assertThat(intra.realizedR()).isEqualTo(0.51);
        assertThat(intra.profitFactorUnit()).isEqualTo("R");
        assertThat(intra.totalPnl()).isEqualTo(8.4 + 15.0);
        PortfolioDtos.DollarCoverage c = intra.dollarCoverage();
        assertThat(c.closedTrades()).isEqualTo(3);
        assertThat(c.withDollars()).isEqualTo(2);
        assertThat(c.withoutDollars()).isEqualTo(1);
        assertThat(c.coveragePct()).isEqualTo(66.67);
        assertThat(c.knownTransactionCosts()).isEqualTo(1.6);
        assertThat(r.combined().realizedIncludes()).containsExactly(StrategyIds.INTRADAY, StrategyIds.PKJ_025);
        assertThat(r.combined().realizedPnl()).isEqualTo(4727.0);
        assertThat(r.combined().note()).contains("cover 2 of 3 closed trades");
        assertThat(r.warnings()).anyMatch(w -> w.contains("2 of 3"));
        assertThat(r.byStrategy().get(1).dollarCoverage().withoutDollars()).isZero();
    }

    @Test
    void legacyRecordsWithoutExitPricesKeepDollarsNull() {
        PortfolioDtos.StrategyPnl intra = service.pnl().byStrategy().get(0);
        assertThat(intra.realizedPnl()).isNull();
        assertThat(intra.dollarCoverage().withDollars()).isZero();
        assertThat(intra.dollarCoverage().withoutDollars()).isEqualTo(2);
        assertThat(intra.dollarCoverage().knownRealizedPnl()).isNull();
    }
}