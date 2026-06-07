package com.tradingbot.swing.loader;

import com.fasterxml.jackson.databind.JsonNode;
import com.tradingbot.config.SwingDailyProperties;
import com.tradingbot.services.MarketTime;
import com.tradingbot.swing.daily.DailyCandle;
import com.tradingbot.swing.daily.DailyCandleSource;
import com.tradingbot.swing.storage.DailyCandleStorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class FinnhubDailyHistoricalLoader {

    private static final ZoneId US_EAST = ZoneId.of("America/New_York");

    private final SwingDailyProperties properties;
    private final RestTemplate restTemplate;
    private final DailyCandleStorageService storageService;

    private volatile long lastCallEpochMs;

    public boolean isAvailable() {
        return properties.isFinnhubUsable();
    }

    public int loadYear(String symbol) {
        LocalDate end = MarketTime.nowLocal().toLocalDate();
        LocalDate start = end.minusDays(400);
        return loadRange(symbol, start, end);
    }

    public int loadRange(String symbol, LocalDate start, LocalDate end) {
        if (!isAvailable()) {
            return 0;
        }
        String sym = symbol.toUpperCase();
        pace();
        long from = start.atStartOfDay(US_EAST).toEpochSecond();
        long to = end.plusDays(1).atStartOfDay(US_EAST).toEpochSecond();
        String url = UriComponentsBuilder
                .fromHttpUrl(properties.getFinnhub().getBaseUrl() + "/stock/candle")
                .queryParam("symbol", sym)
                .queryParam("resolution", "D")
                .queryParam("from", from)
                .queryParam("to", to)
                .queryParam("token", properties.getFinnhub().getApiKey())
                .toUriString();
        try {
            JsonNode root = restTemplate.getForObject(url, JsonNode.class);
            if (root == null || root.path("s").asText("").equals("no_data")) {
                log.warn("Finnhub no daily data for {}", sym);
                return 0;
            }
            JsonNode t = root.get("t");
            JsonNode o = root.get("o");
            JsonNode h = root.get("h");
            JsonNode l = root.get("l");
            JsonNode c = root.get("c");
            JsonNode v = root.get("v");
            if (t == null || !t.isArray()) {
                return 0;
            }
            List<DailyCandle> candles = new ArrayList<>();
            for (int i = 0; i < t.size(); i++) {
                long epoch = t.get(i).asLong();
                LocalDate date = Instant.ofEpochSecond(epoch).atZone(US_EAST).toLocalDate();
                candles.add(DailyCandleStorageService.bar(
                        sym,
                        date,
                        decimal(o, i),
                        decimal(h, i),
                        decimal(l, i),
                        decimal(c, i),
                        v != null && v.isArray() ? v.get(i).asLong() : 0L,
                        DailyCandleSource.FINNHUB
                ));
            }
            int saved = storageService.saveAllIgnoreDuplicate(candles);
            log.info("Finnhub daily load {}: {} bars saved ({} received)", sym, saved, candles.size());
            return saved;
        } catch (Exception e) {
            log.warn("Finnhub daily load failed for {}: {}", sym, e.getMessage());
            return 0;
        }
    }

    private static BigDecimal decimal(JsonNode arr, int i) {
        if (arr == null || !arr.isArray() || i >= arr.size()) {
            return BigDecimal.ZERO;
        }
        return BigDecimal.valueOf(arr.get(i).asDouble());
    }

    private void pace() {
        long pacing = Math.max(200L, properties.getFinnhub().getPacingMs());
        long now = System.currentTimeMillis();
        long wait = pacing - (now - lastCallEpochMs);
        if (wait > 0) {
            try {
                Thread.sleep(wait);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        lastCallEpochMs = System.currentTimeMillis();
    }
}
