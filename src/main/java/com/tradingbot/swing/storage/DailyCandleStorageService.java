package com.tradingbot.swing.storage;

import com.tradingbot.swing.daily.DailyCandle;
import com.tradingbot.swing.daily.DailyCandleSource;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class DailyCandleStorageService {

    private final DailyCandleRepository repository;

    @Transactional
    public int saveAllIgnoreDuplicate(List<DailyCandle> candles) {
        if (candles == null || candles.isEmpty()) {
            return 0;
        }
        int saved = 0;
        for (DailyCandle candle : candles) {
            if (saveIfAbsent(candle)) {
                saved++;
            }
        }
        return saved;
    }

    @Transactional
    public boolean saveIfAbsent(DailyCandle candle) {
        if (candle == null || candle.getSymbol() == null || candle.getDate() == null) {
            return false;
        }
        String sym = candle.getSymbol().toUpperCase();
        if (repository.findBySymbolAndDate(sym, candle.getDate()).isPresent()) {
            return false;
        }
        if (candle.getCreatedAt() == null) {
            candle.setCreatedAt(LocalDateTime.now());
        }
        return repository.insertIgnoreDuplicate(candle) > 0;
    }

    public long countForSymbol(String symbol) {
        return repository.countBySymbol(symbol.toUpperCase());
    }

    /** Latest bar's source (IBKR / FINNHUB) for status UI when no in-memory load state. */
    public String latestSource(String symbol) {
        return repository.findTopBySymbolOrderByDateDesc(symbol.toUpperCase())
                .map(DailyCandle::getSource)
                .orElse(null);
    }

    public long totalCandles() {
        return repository.count();
    }

    public List<String> symbolsMeetingTarget(long minTradingDays) {
        return repository.findSymbolsWithAtLeastDays(minTradingDays);
    }

    public static DailyCandle bar(String symbol,
                                  LocalDate date,
                                  java.math.BigDecimal open,
                                  java.math.BigDecimal high,
                                  java.math.BigDecimal low,
                                  java.math.BigDecimal close,
                                  Long volume,
                                  DailyCandleSource source) {
        return DailyCandle.builder()
                .symbol(symbol.toUpperCase())
                .date(date)
                .open(open)
                .high(high)
                .low(low)
                .close(close)
                .volume(volume != null ? volume : 0L)
                .source(source.name())
                .createdAt(LocalDateTime.now())
                .build();
    }
}
