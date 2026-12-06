package com.tradingbot.swing.daily.trend;

import com.tradingbot.swing.storage.DailyCandleRepository;
import com.tradingbot.swing.storage.DailyRegimeRepository;
import com.tradingbot.swing.storage.DailyRelativeStrengthRepository;
import com.tradingbot.swing.storage.DailyTrendScoreRepository;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Pure Mockito: no Spring context, no database. */
class DailyTrendPersistenceServicePartialTest {

    DailyTrendScoreRepository scoreRepo = mock(DailyTrendScoreRepository.class);
    DailyRegimeRepository regimeRepo = mock(DailyRegimeRepository.class);
    DailyRelativeStrengthRepository rsRepo = mock(DailyRelativeStrengthRepository.class);
    DailyTrendPersistenceService service = new DailyTrendPersistenceService(scoreRepo, regimeRepo, rsRepo);
    DailyTrendComputationEngine engine = new DailyTrendComputationEngine(
            mock(DailyCandleRepository.class), new DailyTrendScoreEngine(), new DailyRegimeClassifier());

    @BeforeAll
    static void load() throws Exception {
        DailyTrendComputationEngineBenchmarkTest.load();
    }

    @Test
    void shortHistory_persistsRegimeWithWarning_only() {
        when(regimeRepo.findBySymbolAndAsOfDate(any(), any())).thenReturn(Optional.empty());
        var b = DailyTrendComputationEngineBenchmarkTest.bars;
        DailyTrendMetrics m = engine.compute("CBRS", b.get("CBRS"), b.get("SPY"), b.get("QQQ"));

        service.persist(m);

        ArgumentCaptor<DailyRegime> cap = ArgumentCaptor.forClass(DailyRegime.class);
        verify(regimeRepo).save(cap.capture());
        assertEquals("CBRS", cap.getValue().getSymbol());
        assertEquals(LocalDate.of(2026, 12, 4), cap.getValue().getAsOfDate());
        assertEquals(m.regime().name(), cap.getValue().getRegime());
        assertTrue(cap.getValue().getSummary().contains("INSUFFICIENT_HISTORY: 142/210"));
        assertTrue(cap.getValue().getSummary().length() <= 512);
        verifyNoInteractions(scoreRepo, rsRepo);
    }

    @Test
    void benchmarkUnavailable_doesNotWriteScoreOrRsRows() {
        when(regimeRepo.findBySymbolAndAsOfDate(any(), any())).thenReturn(Optional.empty());
        var b = DailyTrendComputationEngineBenchmarkTest.bars;
        DailyTrendMetrics m = engine.compute("TEST", DailyTrendComputationEngineBenchmarkTest.stock(),
                DailyTrendComputationEngineBenchmarkTest.through("SPY", "2026-05-29"), b.get("QQQ"));

        service.persist(m);

        verify(regimeRepo).save(any(DailyRegime.class));
        verifyNoInteractions(scoreRepo, rsRepo);
    }

    @Test
    void under60Bars_writesNothing() {
        service.persist(DailyTrendMetrics.insufficientHistory("X", 10, DailyBarMath.MIN_STOCK_BARS));
        verifyNoInteractions(scoreRepo, rsRepo, regimeRepo);
    }
}