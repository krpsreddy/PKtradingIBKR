package com.tradingbot.strategy;

import com.tradingbot.strategy.pkj025.Pkj025DailyService;
import com.tradingbot.strategy.pkj025.Pkj025Dtos;
import com.tradingbot.strategy.pkj025.Pkj025Properties;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class StrategyControllerBenchmarkTest {

    @Test
    @SuppressWarnings("unchecked")
    void benchmarkEndpointsAreReadOnlyAndPkj025Only() {
        Pkj025DailyService svc = mock(Pkj025DailyService.class);
        LocalDate d = LocalDate.of(2026, 10, 30);
        Pkj025Dtos.BlockedSetupDto b = new Pkj025Dtos.BlockedSetupDto(d, "TEAM", 180.0, 4.2, 170.0, "BENCHMARK_NOT_RISING");
        when(svc.benchmarkHistory(null, null)).thenReturn(List.of(new Pkj025Dtos.BenchmarkSessionDto(d, "SPY", "OK", false,
                755.72, 767.49, 768.50, 50, 10, true, 1, List.of(b))));
        when(svc.blockedSetups(d, d)).thenReturn(List.of(b));
        StrategyController c = new StrategyController(null, null, svc, new Pkj025Properties());

        ResponseEntity<Object> h = c.benchmarkHistory(StrategyIds.PKJ_025, null, null);
        assertThat(h.getStatusCode().value()).isEqualTo(200);
        assertThat((List<?>) h.getBody()).hasSize(1);
        ResponseEntity<Object> bl = c.blockedSetups(StrategyIds.PKJ_025, d, d);
        assertThat(bl.getStatusCode().value()).isEqualTo(200);
        assertThat((List<Object>) bl.getBody()).containsExactly((Object) b);

        assertThat(c.benchmarkHistory(StrategyIds.INTRADAY, null, null).getStatusCode().value()).isEqualTo(400);
        assertThat(c.blockedSetups(StrategyIds.INTRADAY, null, null).getStatusCode().value()).isEqualTo(400);
    }
}
