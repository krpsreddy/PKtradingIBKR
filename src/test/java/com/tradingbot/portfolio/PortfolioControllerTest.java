package com.tradingbot.portfolio;

import com.tradingbot.strategy.StrategyHealthService;
import com.tradingbot.strategy.StrategyInsightsController;
import com.tradingbot.strategy.pkj025.Pkj025ReadModel;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class PortfolioControllerTest {

    @Test
    void portfolioEndpoints() throws Exception {
        PortfolioViewService svc = mock(PortfolioViewService.class);
        when(svc.positions(any())).thenReturn(new PortfolioDtos.PositionsResponse(Instant.now(), "PKJ-025", "ALL",
                List.of(), 0, List.of(), List.of()));
        when(svc.positions("NOPE")).thenThrow(new IllegalArgumentException("Unknown strategy NOPE"));
        when(svc.pnl()).thenReturn(new PortfolioDtos.PnlResponse(Instant.now(), "PKJ-025",
                new PortfolioDtos.CombinedPnl(0, 0, 1.0, 2.0, 3.0, List.of(), List.of(), "n"), List.of(), List.of()));
        MockMvc mvc = MockMvcBuilders.standaloneSetup(new PortfolioController(svc)).build();
        mvc.perform(get("/api/portfolio/positions")).andExpect(status().isOk())
                .andExpect(jsonPath("$.activeStrategyId").value("PKJ-025"));
        mvc.perform(get("/api/portfolio/positions").param("strategy", "NOPE")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/portfolio/positions").param("status", "CLOSED")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/portfolio/pnl")).andExpect(status().isOk())
                .andExpect(jsonPath("$.combined.totalPnl").value(3.0));
    }

    @Test
    void strategyInsightEndpoints() throws Exception {
        StrategyHealthService health = mock(StrategyHealthService.class);
        Pkj025ReadModel rm = mock(Pkj025ReadModel.class);
        when(health.health()).thenReturn(Map.of("activeStrategyId", "PKJ-025"));
        when(rm.trades(eq(0), isNull())).thenReturn(new Pkj025ReadModel.TradePage("PKJ-025", 136, 0, null, 136, List.of()));
        when(rm.trades(eq(0), eq(100))).thenReturn(new Pkj025ReadModel.TradePage("PKJ-025", 136, 0, 100, 100, List.of()));
        MockMvc mvc = MockMvcBuilders.standaloneSetup(new StrategyInsightsController(health, rm)).build();
        mvc.perform(get("/api/strategies/health")).andExpect(status().isOk())
                .andExpect(jsonPath("$.activeStrategyId").value("PKJ-025"));
        mvc.perform(get("/api/strategies/PKJ-025/trades").param("limit", "all")).andExpect(status().isOk())
                .andExpect(jsonPath("$.returned").value(136));
        mvc.perform(get("/api/strategies/PKJ-025/trades")).andExpect(status().isOk())
                .andExpect(jsonPath("$.limit").value(100));
        mvc.perform(get("/api/strategies/PKJ-025/trades").param("limit", "x")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/strategies/INTRADAY_SIGNAL_ENGINE/trades")).andExpect(status().isBadRequest());
        verify(rm).trades(0, null);
    }
}