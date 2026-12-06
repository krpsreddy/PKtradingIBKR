package com.tradingbot.swing.loader;

import com.ib.client.Bar;
import com.ib.client.Contract;
import com.ib.client.Decimal;
import com.tradingbot.config.SwingDailyProperties;
import com.tradingbot.ibkr.HistoricalDataService;
import com.tradingbot.ibkr.IBKRClientService;
import com.tradingbot.services.NyseSessionCalendar;
import com.tradingbot.swing.daily.DailyCandle;
import com.tradingbot.swing.daily.DailyCandleSource;
import com.tradingbot.swing.storage.DailyCandleStorageService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

/**
 * IBKR {@code reqHistoricalData} for daily bars — separate req-id range from 5m preload.
 */
@Slf4j
@Service
public class IbkrDailyHistoricalLoader {

    public static final int DAILY_REQ_ID_BASE = 9201;
    public static final int DAILY_REQ_ID_MAX = 9400;

    private static final DateTimeFormatter BAR_DT = DateTimeFormatter.ofPattern("yyyyMMdd HH:mm:ss");
    private static final DateTimeFormatter BAR_DATE = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final SwingDailyProperties properties;
    private final DailyCandleStorageService storageService;
    private final HistoricalDataService historicalDataService;
    private final IBKRClientService ibkrClientService;

    private final AtomicInteger nextReqId = new AtomicInteger(DAILY_REQ_ID_BASE);
    private final Map<Integer, String> activeReqSymbols = new ConcurrentHashMap<>();
    private final Map<Integer, List<DailyCandle>> pendingByReqId = new ConcurrentHashMap<>();
    private final Map<Integer, Consumer<Integer>> callbacks = new ConcurrentHashMap<>();

    public IbkrDailyHistoricalLoader(SwingDailyProperties properties,
                                     DailyCandleStorageService storageService,
                                     HistoricalDataService historicalDataService,
                                     @Lazy IBKRClientService ibkrClientService) {
        this.properties = properties;
        this.storageService = storageService;
        this.historicalDataService = historicalDataService;
        this.ibkrClientService = ibkrClientService;
    }

    public boolean isDailyRequest(int reqId) {
        return reqId >= DAILY_REQ_ID_BASE && reqId < DAILY_REQ_ID_MAX;
    }

    public boolean canRequest() {
        return ibkrClientService.isConnected();
    }

    public synchronized Optional<DailyLoadJob> startLoad(String symbol, Consumer<Integer> onComplete) {
        if (!canRequest()) {
            return Optional.empty();
        }
        if (nextReqId.get() >= DAILY_REQ_ID_MAX) {
            log.warn("Daily IBKR req-id range exhausted");
            return Optional.empty();
        }
        String sym = symbol.toUpperCase();
        int reqId = nextReqId.getAndIncrement();
        activeReqSymbols.put(reqId, sym);
        pendingByReqId.put(reqId, new ArrayList<>());
        if (onComplete != null) {
            callbacks.put(reqId, onComplete);
        }
        Contract contract = historicalDataService.buildStockContract(sym);
        ibkrClientService.requestDailyHistorical(
                reqId,
                contract,
                properties.getIbkrDuration()
        );
        log.info("IBKR daily historical started for {} (reqId={})", sym, reqId);
        return Optional.of(new DailyLoadJob(reqId, sym, contract));
    }

    public void onHistoricalBar(int reqId, Bar bar) {
        String symbol = activeReqSymbols.get(reqId);
        if (symbol == null || bar == null) {
            return;
        }
        LocalDate date = parseBarDate(bar.time());
        if (date == null) {
            return;
        }
        DailyCandle candle = DailyCandleStorageService.bar(
                symbol,
                date,
                BigDecimal.valueOf(bar.open()),
                BigDecimal.valueOf(bar.high()),
                BigDecimal.valueOf(bar.low()),
                BigDecimal.valueOf(bar.close()),
                parseVolume(bar.volume()),
                DailyCandleSource.IBKR
        );
        pendingByReqId.computeIfAbsent(reqId, k -> new ArrayList<>()).add(candle);
    }

    public void onHistoricalDataEnd(int reqId) {
        String symbol = activeReqSymbols.remove(reqId);
        if (symbol == null) {
            return;
        }
        List<DailyCandle> pending = pendingByReqId.remove(reqId);
        int saved = persist(symbol, pending != null ? pending : List.of());
        log.info("IBKR daily load complete: {} bars saved for {}", saved, symbol);
        Consumer<Integer> cb = callbacks.remove(reqId);
        if (cb != null) {
            cb.accept(saved);
        }
    }

    public void onHistoricalFailed(int reqId) {
        String symbol = activeReqSymbols.remove(reqId);
        pendingByReqId.remove(reqId);
        if (symbol != null) {
            log.warn("IBKR daily historical failed for {} (reqId={})", symbol, reqId);
        }
        Consumer<Integer> cb = callbacks.remove(reqId);
        if (cb != null) {
            cb.accept(0);
        }
    }

    private int persist(String symbol, List<DailyCandle> bars) {
        if (bars.isEmpty()) {
            return 0;
        }
        List<DailyCandle> sorted = bars.stream()
                .filter(c -> c != null && c.getDate() != null && NyseSessionCalendar.isTradingDayDate(c.getDate()))
                .sorted(Comparator.comparing(DailyCandle::getDate))
                .toList();
        return storageService.saveAllIgnoreDuplicate(sorted);
    }

    static LocalDate parseBarDate(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String normalized = raw.trim();
        if (normalized.length() >= 8 && normalized.charAt(0) >= '0' && normalized.charAt(0) <= '9') {
            String datePart = normalized.length() >= 17
                    ? normalized.substring(0, 17)
                    : normalized.length() == 8
                    ? normalized + " 16:00:00"
                    : normalized;
            try {
                if (datePart.length() == 8) {
                    return LocalDate.parse(datePart, BAR_DATE);
                }
                return LocalDateTime.parse(datePart, BAR_DT).toLocalDate();
            } catch (DateTimeParseException ignored) {
                // fall through
            }
            try {
                return LocalDate.parse(normalized.substring(0, 8), BAR_DATE);
            } catch (DateTimeParseException ignored) {
                return null;
            }
        }
        log.warn("Could not parse daily bar time '{}' — bar not stored", raw);
        return null;
    }

    private static long parseVolume(Decimal volume) {
        if (volume == null) {
            return 0L;
        }
        return volume.value().longValue();
    }

    public record DailyLoadJob(int reqId, String symbol, Contract contract) {
    }
}
