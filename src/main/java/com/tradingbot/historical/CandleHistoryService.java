package com.tradingbot.historical;

import com.tradingbot.config.TradingProperties;
import com.tradingbot.models.Candle;
import com.tradingbot.repository.CandleRepository;
import com.tradingbot.services.MarketTime;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** Central access for multi-day candle history with retention policy. */
@Slf4j
@Service
@RequiredArgsConstructor
public class CandleHistoryService {

    private static final long SESSION_CACHE_TTL_MS = 20_000L;
    private static final long QUOTE_PRICE_CACHE_TTL_MS = 10_000L;

    private final CandleRepository candleRepository;
    private final TradingProperties tradingProperties;

    private final ConcurrentHashMap<String, SessionCacheEntry> sessionCache = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, PriceCacheEntry> latestCloseCache = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, PriceCacheEntry> priorCloseCache = new ConcurrentHashMap<>();

    private record SessionCacheEntry(List<Candle> candles, long loadedAtMs) {
        boolean fresh() {
            return System.currentTimeMillis() - loadedAtMs < SESSION_CACHE_TTL_MS;
        }
    }

    private record PriceCacheEntry(double price, long loadedAtMs) {
        boolean fresh() {
            return System.currentTimeMillis() - loadedAtMs < QUOTE_PRICE_CACHE_TTL_MS;
        }
    }

    public List<Candle> loadSessionCandles(String symbol) {
        if (symbol == null || symbol.isBlank()) {
            return List.of();
        }
        String sym = symbol.trim().toUpperCase();
        SessionCacheEntry hit = sessionCache.get(sym);
        if (hit != null && hit.fresh()) {
            return hit.candles();
        }
        List<Candle> loaded = loadSessionCandlesUncached(sym);
        sessionCache.put(sym, new SessionCacheEntry(List.copyOf(loaded), System.currentTimeMillis()));
        return loaded;
    }

    private List<Candle> loadSessionCandlesUncached(String sym) {
        String tf = tradingProperties.getTimeframe();
        LocalDateTime since = lookbackStart();
        try {
            return candleRepository
                    .findBySymbolAndTimeframeAndOpenTimeGreaterThanEqualOrderByOpenTimeAsc(sym, tf, since);
        } catch (Exception ex) {
            log.warn("Failed to load session candles for {}: {}", sym, ex.getMessage());
            log.debug("Candle load stack for {}", sym, ex);
            return List.of();
        }
    }

    /** Latest stored close — single-row query for quote fallback. */
    public Optional<Double> latestClosePrice(String symbol) {
        if (symbol == null || symbol.isBlank()) {
            return Optional.empty();
        }
        String sym = symbol.trim().toUpperCase();
        PriceCacheEntry hit = latestCloseCache.get(sym);
        if (hit != null && hit.fresh()) {
            return Optional.of(hit.price());
        }
        String tf = tradingProperties.getTimeframe();
        try {
            Optional<Double> price = candleRepository
                    .findFirstBySymbolAndTimeframeOrderByOpenTimeDesc(sym, tf)
                    .map(c -> c.getClose().doubleValue());
            price.ifPresent(p -> latestCloseCache.put(sym, new PriceCacheEntry(p, System.currentTimeMillis())));
            return price;
        } catch (Exception ex) {
            log.warn("Failed latest close for {}: {}", sym, ex.getMessage());
            return Optional.empty();
        }
    }

    /** Prior session close — single-row query before today's market date. */
    public Optional<Double> priorSessionClosePrice(String symbol) {
        if (symbol == null || symbol.isBlank()) {
            return Optional.empty();
        }
        String sym = symbol.trim().toUpperCase();
        PriceCacheEntry hit = priorCloseCache.get(sym);
        if (hit != null && hit.fresh()) {
            return Optional.of(hit.price());
        }
        LocalDate today = MarketTime.nowLocal().toLocalDate();
        LocalDateTime beforeToday = today.atStartOfDay();
        String tf = tradingProperties.getTimeframe();
        try {
            Optional<Double> price = candleRepository
                    .findFirstBySymbolAndTimeframeAndOpenTimeBeforeOrderByOpenTimeDesc(sym, tf, beforeToday)
                    .map(c -> c.getClose().doubleValue());
            price.ifPresent(p -> priorCloseCache.put(sym, new PriceCacheEntry(p, System.currentTimeMillis())));
            return price;
        } catch (Exception ex) {
            log.warn("Failed prior close for {}: {}", sym, ex.getMessage());
            return Optional.empty();
        }
    }

    /** Phase 205 — today's session bars (most recent N). */
    public List<Candle> recentSessionCandles(String symbol, int maxBars) {
        LocalDate today = MarketTime.nowLocal().toLocalDate();
        List<Candle> todayBars = loadSessionCandles(symbol).stream()
                .filter(c -> MarketTime.toMarketZoned(c.getOpenTime()).toLocalDate().equals(today))
                .toList();
        if (todayBars.size() <= maxBars) {
            return todayBars;
        }
        return todayBars.subList(todayBars.size() - maxBars, todayBars.size());
    }

    public List<Candle> loadSessionCandlesUntil(String symbol, LocalDate date) {
        return loadSessionCandles(symbol).stream()
                .filter(c -> !MarketTime.toMarketZoned(c.getOpenTime()).toLocalDate().isAfter(date))
                .toList();
    }

    public List<LocalDate> availableReplayDates(String symbol) {
        return loadSessionCandles(symbol).stream()
                .map(c -> MarketTime.toMarketZoned(c.getOpenTime()).toLocalDate())
                .distinct()
                .sorted(Comparator.reverseOrder())
                .toList();
    }

    public LocalDateTime lookbackStart() {
        return MarketTime.nowLocal()
                .minusDays(tradingProperties.getHistoricalLookbackDays());
    }

    public int maxPersistBars() {
        return tradingProperties.getCandleHistorySize();
    }

    @Transactional
    public void purgeExpiredForSymbol(String symbol) {
        String sym = symbol.toUpperCase();
        String tf = tradingProperties.getTimeframe();
        LocalDateTime cutoff = MarketTime.nowLocal()
                .minusDays(tradingProperties.getCandleRetentionDays());
        int deleted = candleRepository.deleteOlderThan(sym, tf, cutoff);
        if (deleted > 0) {
            log.info("Purged {} expired candles for {}", deleted, sym);
        }
    }

    public long storedBarCount(String symbol) {
        return candleRepository.countBySymbolAndTimeframe(
                symbol.toUpperCase(), tradingProperties.getTimeframe());
    }

    /** Coverage summary for incremental hydration — stored candles only. */
    public com.tradingbot.api.dto.SymbolHistoryCoverageDto coverage(String symbol, int lookbackDays) {
        String sym = symbol.toUpperCase();
        String tf = tradingProperties.getTimeframe();
        int window = lookbackDays > 0 ? lookbackDays : tradingProperties.getHistoricalLookbackDays();
        LocalDate cutoff = MarketTime.nowLocal().toLocalDate().minusDays(window);

        List<Candle> candles = candleRepository
                .findBySymbolAndTimeframeAndOpenTimeGreaterThanEqualOrderByOpenTimeAsc(
                        sym, tf, cutoff.atStartOfDay());

        List<String> sessionDates = candles.stream()
                .map(c -> MarketTime.toMarketZoned(c.getOpenTime()).toLocalDate())
                .distinct()
                .sorted(Comparator.naturalOrder())
                .map(LocalDate::toString)
                .toList();

        String earliest = candles.isEmpty() ? null
                : MarketTime.formatIso(candles.get(0).getOpenTime());
        String latest = candles.isEmpty() ? null
                : MarketTime.formatIso(candles.get(candles.size() - 1).getOpenTime());

        int loadedDays = sessionDates.size();
        boolean fullyLoaded = loadedDays >= window * 0.65; // ~39 trading days ≈ 60 calendar days

        String message = candles.isEmpty()
                ? "No stored candles — IBKR fetch required"
                : loadedDays + " session days stored (" + candles.size() + " bars)";

        return com.tradingbot.api.dto.SymbolHistoryCoverageDto.builder()
                .symbol(sym)
                .lookbackDays(window)
                .loadedSessionDays(loadedDays)
                .totalCandles(candles.size())
                .earliestTimestamp(earliest)
                .latestTimestamp(latest)
                .sessionDates(sessionDates)
                .fullyLoaded(fullyLoaded)
                .message(message)
                .build();
    }
}
