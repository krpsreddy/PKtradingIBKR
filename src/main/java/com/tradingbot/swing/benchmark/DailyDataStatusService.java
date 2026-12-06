package com.tradingbot.swing.benchmark;

import com.tradingbot.models.TradingSymbol;
import com.tradingbot.services.SessionCalendar;
import com.tradingbot.services.TradingSymbolService;
import com.tradingbot.swing.daily.DailyCandle;
import com.tradingbot.swing.daily.trend.DailyTrendComputationEngine;
import com.tradingbot.swing.daily.trend.DailyTrendMetrics;
import com.tradingbot.swing.storage.DailyCandleRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Read-only view of daily data quality: benchmark freshness + per-symbol history/benchmark status. */
@Service
public class DailyDataStatusService {

    private final DailyCandleRepository repository;
    private final DailyTrendComputationEngine engine;
    private final TradingSymbolService tradingSymbolService;
    private final SessionCalendar calendar;
    private final Clock clock;

    @Autowired
    public DailyDataStatusService(DailyCandleRepository repository, DailyTrendComputationEngine engine,
                                  TradingSymbolService tradingSymbolService, SessionCalendar calendar) {
        this(repository, engine, tradingSymbolService, calendar, Clock.systemUTC());
    }

    DailyDataStatusService(DailyCandleRepository repository, DailyTrendComputationEngine engine,
                           TradingSymbolService tradingSymbolService, SessionCalendar calendar, Clock clock) {
        this.repository = repository;
        this.engine = engine;
        this.tradingSymbolService = tradingSymbolService;
        this.calendar = calendar;
        this.clock = clock;
    }

    public DataStatus status() {
        LocalDate lastSession = calendar.lastCompletedSession(clock.instant().atZone(SessionCalendar.MARKET_ZONE));
        List<DailyCandle> spy = repository.findBySymbolOrderByDateAsc("SPY");
        List<DailyCandle> qqq = repository.findBySymbolOrderByDateAsc("QQQ");
        List<BenchmarkRow> benchmarks = List.of(benchmark("SPY", spy, lastSession), benchmark("QQQ", qqq, lastSession));
        List<SymbolRow> rows = new ArrayList<>();
        for (TradingSymbol ts : tradingSymbolService.findScanEnabled()) {
            if (ts.getSymbol() == null || ts.getSymbol().isBlank()) continue;
            String sym = ts.getSymbol().toUpperCase(Locale.ROOT);
            if ("SPY".equals(sym) || "QQQ".equals(sym)) continue;
            DailyTrendMetrics m = engine.compute(sym, spy, qqq);
            rows.add(new SymbolRow(sym, m.barCount(), m.asOfDate(), m.dataStatus(), m.historyStatus(), m.benchmarkStatus(),
                    m.close(), m.ema20(), m.ema50(), m.ema200(), m.ema200Available(),
                    m.regime() != null ? m.regime().name() : null, m.rsVsSpy(), m.rsVsQqq(), m.trendScore(), m.warnings()));
        }
        boolean marketDataOk = benchmarks.stream().allMatch(b -> "FRESH".equals(b.state()));
        return new DataStatus(lastSession, marketDataOk ? "OK" : DailyTrendMetrics.MARKET_DATA_UNAVAILABLE, benchmarks, rows);
    }

    static BenchmarkRow benchmark(String sym, List<DailyCandle> bars, LocalDate lastSession) {
        if (bars == null || bars.isEmpty()) {
            return new BenchmarkRow(sym, 0, null, null, "MISSING");
        }
        LocalDate first = bars.get(0).getDate();
        LocalDate last = bars.get(bars.size() - 1).getDate();
        String state = lastSession != null && last.isBefore(lastSession) ? "STALE" : "FRESH";
        return new BenchmarkRow(sym, bars.size(), first, last, state);
    }

    public record BenchmarkRow(String symbol, int bars, LocalDate firstDate, LocalDate lastDate, String state) {
    }

    public record SymbolRow(String symbol, int bars, LocalDate asOfDate, String dataStatus, String historyStatus,
                            String benchmarkStatus, BigDecimal close, BigDecimal ema20, BigDecimal ema50,
                            BigDecimal ema200, boolean ema200Available, String regime, BigDecimal rsVsSpy,
                            BigDecimal rsVsQqq, Integer trendScore, List<String> warnings) {
    }

    public record DataStatus(LocalDate lastSession, String marketDataStatus, List<BenchmarkRow> benchmarks,
                             List<SymbolRow> symbols) {
    }
}