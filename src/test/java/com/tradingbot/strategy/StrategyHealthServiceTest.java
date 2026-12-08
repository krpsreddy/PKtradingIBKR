package com.tradingbot.strategy;

import com.tradingbot.broker.connection.BrokerConnectionManager;
import com.tradingbot.config.PaperExecutionProperties;
import com.tradingbot.livetrader.LiveTraderRuntimeState;
import com.tradingbot.paper.PaperExecutionResearchService;
import com.tradingbot.strategy.pkj025.Pkj025Properties;
import com.tradingbot.strategy.pkj025.Pkj025ReadModel;
import com.tradingbot.strategy.pkj025.Pkj025Strategy;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class StrategyHealthServiceTest {

    @Test
    @SuppressWarnings("unchecked")
    void reportsEveryStrategyAndPausedIntradayWhenPkjActive() {
        StrategyRegistry registry = new StrategyRegistry(List.of(new IntradaySignalEngineStrategy(),
                new Pkj025Strategy(new Pkj025Properties())));
        StrategySelectionService selection = mock(StrategySelectionService.class);
        when(selection.activeStrategyId()).thenReturn(StrategyIds.PKJ_025);
        when(selection.isActive(StrategyIds.PKJ_025)).thenReturn(true);
        when(selection.isIntradayActive()).thenReturn(false);
        Pkj025ReadModel rm = mock(Pkj025ReadModel.class);
        when(rm.health()).thenReturn(Map.of("status", "OK_ENTRIES_BLOCKED"));
        LiveTraderRuntimeState runtime = mock(LiveTraderRuntimeState.class);
        PaperExecutionResearchService research = mock(PaperExecutionResearchService.class);
        when(research.activeRecords()).thenReturn(List.of());
        PaperExecutionProperties paper = new PaperExecutionProperties();
        paper.setSimulatedFillsOnly(true);
        BrokerConnectionManager broker = mock(BrokerConnectionManager.class);
        when(broker.status()).thenThrow(new IllegalStateException("not connected"));

        Map<String, Object> h = new StrategyHealthService(registry, selection, rm, runtime, research, paper, broker)
                .health();
        assertThat(h.get("activeStrategyId")).isEqualTo(StrategyIds.PKJ_025);
        List<Map<String, Object>> s = (List<Map<String, Object>>) h.get("strategies");
        assertThat(s).extracting(m -> m.get("strategyId")).containsExactly(StrategyIds.INTRADAY, StrategyIds.PKJ_025);
        assertThat(s.get(0).get("status")).isEqualTo("PAUSED");
        assertThat(s.get(0).get("entriesPaused")).isEqualTo(true);
        assertThat(s.get(1).get("status")).isEqualTo("OK_ENTRIES_BLOCKED");
        Map<String, Object> platform = (Map<String, Object>) h.get("platform");
        assertThat(platform.get("simulatedFillsOnly")).isEqualTo(true);
        assertThat(((Map<String, Object>) platform.get("broker")).get("status")).isEqualTo("UNKNOWN");
    }
}