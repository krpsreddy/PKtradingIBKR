package com.tradingbot.recovery;

import com.ib.client.Bar;
import com.ib.client.Decimal;
import com.tradingbot.models.Candle;
import com.tradingbot.repository.CandleRepository;
import com.tradingbot.services.NyseSessionCalendar;
import com.tradingbot.services.SessionCalendar;
import com.tradingbot.swing.daily.DailyCandle;
import com.tradingbot.swing.storage.DailyCandleRepository;
import org.springframework.dao.DataAccessResourceFailureException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * In-memory stand-ins for the candle tables. Nothing here opens a socket or a database.
 * Bar times use the IBKR formatDate=1 shape {@code yyyyMMdd HH:mm:ss}, read as Eastern wall clock.
 */
public final class RecoveryFixtures {

    public static final ZoneId NY = ZoneId.of("America/New_York");
    public static final LocalDate NORMAL = LocalDate.of(2026, 12, 4);
    public static final LocalDate EARLY = LocalDate.of(2026, 11, 27);
    public static final LocalDate HOLIDAY = LocalDate.of(2026, 11, 26);
    public static final LocalDate SPRING = LocalDate.of(2026, 3, 9);
    public static final LocalDate FALL = LocalDate.of(2026, 11, 2);

    private static final DateTimeFormatter IB_TIME = DateTimeFormatter.ofPattern("HH:mm:ss");

    private RecoveryFixtures() {
    }

    /** Expected 5-minute opens for a session, from the shared calendar. Empty when the market is closed. */
    public static List<LocalTime> slots(LocalDate date) {
        LocalTime close = NyseSessionCalendar.closeOf(date);
        if (close == null) {
            return List.of();
        }
        List<LocalTime> out = new ArrayList<>();
        for (LocalTime t = SessionCalendar.OPEN; t.isBefore(close); t = t.plus(SessionCalendar.BAR)) {
            out.add(t);
        }
        return List.copyOf(out);
    }

    public static Bar ibBar(LocalDate date, LocalTime open, double close) {
        String stamp = date.format(DateTimeFormatter.BASIC_ISO_DATE) + " " + open.format(IB_TIME);
        return new Bar(stamp, close - 1, close + 1, close - 2, close, Decimal.get(1_000L), 10, Decimal.get(close));
    }

    public static Bar dailyBar(LocalDate date, double close) {
        String stamp = date.format(DateTimeFormatter.BASIC_ISO_DATE);
        return new Bar(stamp, close, close, close, close, Decimal.get(1_000L), 1, Decimal.get(close));
    }

    public static List<DailyCandle> tradingDays(String symbol, int count, LocalDate lastInclusive) {
        List<LocalDate> dates = new ArrayList<>();
        LocalDate d = lastInclusive;
        while (dates.size() < count) {
            if (NyseSessionCalendar.isTradingDayDate(d)) {
                dates.add(d);
            }
            d = d.minusDays(1);
        }
        java.util.Collections.reverse(dates);
        List<DailyCandle> out = new ArrayList<>();
        for (int i = 0; i < dates.size(); i++) {
            BigDecimal px = BigDecimal.valueOf(100 + i);
            out.add(DailyCandle.builder()
                    .symbol(symbol)
                    .date(dates.get(i))
                    .open(px)
                    .high(px)
                    .low(px)
                    .close(px)
                    .volume(1_000_000L)
                    .source("IBKR")
                    .createdAt(LocalDateTime.of(2026, 12, 4, 18, 0))
                    .build());
        }
        return out;
    }

    /** Disposable 5-minute table. {@link #failInsertAt} throws on that open and does not store it. */
    public static final class InMemoryCandles {
        public final Map<String, Candle> rows = new LinkedHashMap<>();
        public LocalDateTime failInsertAt;
        public int inserts;

        public CandleRepository repository() {
            CandleRepository repo = mock(CandleRepository.class);
            when(repo.existsBySymbolAndTimeframeAndOpenTime(anyString(), anyString(), any())).thenAnswer(inv ->
                    rows.containsKey(key(inv.getArgument(0), inv.getArgument(1), inv.getArgument(2))));
            when(repo.insertIgnoreDuplicate(any(Candle.class))).thenAnswer(inv -> insert(inv.getArgument(0)));
            when(repo.findBySymbolAndTimeframeAndOpenTime(anyString(), anyString(), any())).thenAnswer(inv ->
                    Optional.ofNullable(rows.get(key(inv.getArgument(0), inv.getArgument(1), inv.getArgument(2)))));
            return repo;
        }

        public void putExisting(Candle candle) {
            rows.put(key(candle.getSymbol(), candle.getTimeframe(), candle.getOpenTime()), copy(candle));
        }

        public Candle get(String symbol, LocalDateTime open) {
            return rows.get(key(symbol, "5MIN", open));
        }

        private int insert(Candle candle) {
            inserts++;
            if (failInsertAt != null && failInsertAt.equals(candle.getOpenTime())) {
                throw new DataAccessResourceFailureException("database unavailable");
            }
            String k = key(candle.getSymbol(), candle.getTimeframe(), candle.getOpenTime());
            if (rows.containsKey(k)) {
                return 0;
            }
            rows.put(k, copy(candle));
            return 1;
        }

        private static String key(String symbol, String timeframe, LocalDateTime open) {
            return symbol.toUpperCase() + "|" + timeframe + "|" + open;
        }

        private static Candle copy(Candle c) {
            return Candle.builder()
                    .symbol(c.getSymbol().toUpperCase())
                    .timeframe(c.getTimeframe())
                    .open(c.getOpen())
                    .high(c.getHigh())
                    .low(c.getLow())
                    .close(c.getClose())
                    .volume(c.getVolume())
                    .openTime(c.getOpenTime())
                    .closeTime(c.getCloseTime())
                    .build();
        }
    }

    /** Disposable daily table. A second insert of the same symbol and date leaves the first row in place. */
    public static final class InMemoryDaily {
        public final Map<String, DailyCandle> rows = new LinkedHashMap<>();
        public LocalDate failInsertOn;
        public int inserts;

        public DailyCandleRepository repository() {
            DailyCandleRepository repo = mock(DailyCandleRepository.class);
            when(repo.findBySymbolAndDate(anyString(), any())).thenAnswer(inv ->
                    Optional.ofNullable(rows.get(key(inv.getArgument(0), inv.getArgument(1)))));
            when(repo.insertIgnoreDuplicate(any(DailyCandle.class))).thenAnswer(inv -> insert(inv.getArgument(0)));
            when(repo.findTopBySymbolOrderByDateDesc(anyString())).thenAnswer(inv -> {
                String sym = inv.getArgument(0).toString().toUpperCase();
                return rows.values().stream()
                        .filter(c -> c.getSymbol().equals(sym))
                        .max(java.util.Comparator.comparing(DailyCandle::getDate));
            });
            return repo;
        }

        public void putExisting(DailyCandle candle) {
            rows.put(key(candle.getSymbol(), candle.getDate()), copy(candle));
        }

        public DailyCandle get(String symbol, LocalDate date) {
            return rows.get(key(symbol, date));
        }

        private int insert(DailyCandle candle) {
            inserts++;
            if (failInsertOn != null && failInsertOn.equals(candle.getDate())) {
                throw new DataAccessResourceFailureException("database unavailable");
            }
            String k = key(candle.getSymbol(), candle.getDate());
            if (rows.containsKey(k)) {
                return 0;
            }
            rows.put(k, copy(candle));
            return 1;
        }

        private static String key(String symbol, LocalDate date) {
            return symbol.toUpperCase() + "|" + date;
        }

        private static DailyCandle copy(DailyCandle c) {
            return DailyCandle.builder()
                    .symbol(c.getSymbol().toUpperCase())
                    .date(c.getDate())
                    .open(c.getOpen())
                    .high(c.getHigh())
                    .low(c.getLow())
                    .close(c.getClose())
                    .volume(c.getVolume())
                    .source(c.getSource())
                    .createdAt(c.getCreatedAt())
                    .build();
        }
    }
}
