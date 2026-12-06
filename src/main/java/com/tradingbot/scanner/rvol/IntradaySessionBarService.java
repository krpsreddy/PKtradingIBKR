package com.tradingbot.scanner.rvol;

import com.tradingbot.models.Candle;
import com.tradingbot.repository.CandleRepository;
import com.tradingbot.services.MarketTime;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Read-only loader of stored 5-minute candles for the live scanner, cached per symbol per 5-minute bucket.
 */
@Slf4j
@Service
public class IntradaySessionBarService {

    static final String TIMEFRAME = "5MIN";

    private final CandleRepository candleRepository;
    private final Map<String, Cached> cache = new ConcurrentHashMap<>();

    private record Cached(LocalDateTime bucket, IntradaySessionBars bars) {
    }

    public IntradaySessionBarService(CandleRepository candleRepository) {
        this.candleRepository = candleRepository;
    }

    public IntradaySessionBars bars(String symbol) {
        if (symbol == null || symbol.isBlank()) {
            return IntradaySessionBars.empty(symbol);
        }
        String key = symbol.trim().toUpperCase();
        ZonedDateTime now = MarketTime.now();
        LocalDateTime local = now.toLocalDateTime().truncatedTo(ChronoUnit.MINUTES);
        LocalDateTime bucket = local.withMinute((local.getMinute() / 5) * 5);
        Cached c = cache.get(key);
        if (c != null && c.bucket().equals(bucket)) {
            return c.bars();
        }
        IntradaySessionBars bars;
        try {
            List<Candle> rows = candleRepository.findTop5000BySymbolAndTimeframeOrderByOpenTimeDesc(key, TIMEFRAME);
            bars = IntradaySessionBars.from(key, rows, now);
        } catch (RuntimeException e) {
            log.warn("Intraday bar load failed for {}: {}", key, e.getMessage());
            bars = IntradaySessionBars.empty(key);
        }
        cache.put(key, new Cached(bucket, bars));
        return bars;
    }
}
