package com.tradingbot.candle;

import com.tradingbot.config.TradingProperties;
import com.tradingbot.dataintegrity.DataIntegrityEngine;
import com.tradingbot.models.Candle;
import com.tradingbot.services.MarketTime;
import com.tradingbot.signals.OpenScoutSignalService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Slf4j
@Service
public class CandleAggregatorService {

    private final CandleWriteService candleWriteService;
    private final TradingProperties tradingProperties;
    private final OpenScoutSignalService openScoutSignalService;
    private final DataIntegrityEngine dataIntegrityEngine;
    private final ConcurrentMap<String, MutableCandle> activeCandles = new ConcurrentHashMap<>();
    private final ConcurrentMap<String, HeldVolume> heldVolume = new ConcurrentHashMap<>();
    private java.util.function.Supplier<LocalDateTime> clock = MarketTime::nowLocal;

    public CandleAggregatorService(CandleWriteService candleWriteService,
                                   TradingProperties tradingProperties,
                                   @Lazy OpenScoutSignalService openScoutSignalService,
                                   @Lazy DataIntegrityEngine dataIntegrityEngine) {
        this.candleWriteService = candleWriteService;
        this.tradingProperties = tradingProperties;
        this.openScoutSignalService = openScoutSignalService;
        this.dataIntegrityEngine = dataIntegrityEngine;
    }

    /**
     * Legacy entry point. Treats {@code price} as a trade price and {@code volume}
     * as new traded volume. The IBKR tick handler no longer calls this; it uses
     * {@link #onTradePrice} and {@link #onTradeVolume}.
     */
    public void onTick(String symbol, double price, long volume) {
        applyToBar(symbol, price, Math.max(volume, 0L), true);
        recordObservedTick(symbol, price);
    }

    /**
     * A trade print (IBKR LAST / DELAYED_LAST). Updates the bar OHLC.
     * Adds no volume by itself: volume comes from {@link #onTradeVolume}.
     */
    public void onTradePrice(String symbol, double price) {
        if (symbol == null || price <= 0) {
            return;
        }
        applyToBar(symbol, price, 0L, true);
        recordObservedTick(symbol, price);
    }

    /**
     * New traded volume (delta of IBKR cumulative day volume) for the current bar.
     * Never changes OHLC. If no trade price has opened the current bar yet, the
     * volume is held and added when the first trade price of that bar arrives.
     * A bar is never opened from volume alone, so no price is invented.
     */
    public void onTradeVolume(String symbol, long tradedVolume) {
        if (symbol == null || tradedVolume <= 0) {
            return;
        }
        applyToBar(symbol, 0d, tradedVolume, false);
    }

    /**
     * A quote (BID / ASK / MARK_PRICE and delayed forms). It is not a trade, so it
     * never touches the bar. Tick observers (data integrity, open scout) still see
     * it, exactly as before.
     */
    public void onQuoteTick(String symbol, double price) {
        recordObservedTick(symbol, price);
    }

    private void applyToBar(String symbol, double price, long volume, boolean hasTradePrice) {
        LocalDateTime windowStart = windowStart(clock.get());
        String key = candleKey(symbol);

        activeCandles.compute(key, (k, current) -> {
            if (current != null && !current.openTime.equals(windowStart)) {
                persistIfNew(current);
                current = null;
            }
            if (current == null) {
                if (!hasTradePrice) {
                    holdVolumeUntilTrade(key, windowStart, volume);
                    return null;
                }
                long held = takeHeldVolume(key, windowStart);
                return MutableCandle.open(symbol, tradingProperties, windowStart, price, held + volume);
            }
            if (hasTradePrice) {
                current.update(price, volume);
            } else {
                current.addVolume(volume);
            }
            return current;
        });
    }

    private void holdVolumeUntilTrade(String key, LocalDateTime windowStart, long volume) {
        if (volume <= 0) {
            return;
        }
        heldVolume.merge(key, new HeldVolume(windowStart, volume), (prev, next) ->
                prev.windowStart.equals(next.windowStart)
                        ? new HeldVolume(prev.windowStart, prev.volume + next.volume)
                        : next);
    }

    private long takeHeldVolume(String key, LocalDateTime windowStart) {
        HeldVolume held = heldVolume.remove(key);
        if (held != null && held.windowStart.equals(windowStart)) {
            return held.volume;
        }
        return 0L;
    }

    private void recordObservedTick(String symbol, double price) {
        dataIntegrityEngine.recordTick(symbol, price, System.currentTimeMillis());
        openScoutSignalService.onTick(symbol, price);
    }

    public Optional<LiveCandleSnapshot> getLiveSnapshot(String symbol) {
        if (symbol == null) {
            return Optional.empty();
        }
        MutableCandle mutable = activeCandles.get(candleKey(symbol));
        if (mutable == null || !mutable.hasData()) {
            return Optional.empty();
        }
        return Optional.of(new LiveCandleSnapshot(
                mutable.symbol,
                mutable.openTime,
                mutable.open,
                mutable.high,
                mutable.low,
                mutable.close,
                mutable.volume));
    }

    public Optional<Candle> finalizeCurrentCandle(String symbol) {
        String key = candleKey(symbol);
        MutableCandle mutable = activeCandles.get(key);
        if (mutable == null || !mutable.hasData()) {
            return Optional.empty();
        }

        LocalDateTime currentWindow = windowStart(clock.get());
        if (!mutable.openTime.isBefore(currentWindow)) {
            return Optional.empty();
        }

        activeCandles.remove(key);
        return persistIfNew(mutable);
    }

    private Optional<Candle> persistIfNew(MutableCandle mutable) {
        Optional<Candle> saved = candleWriteService.saveIfAbsent(mutable.toEntity());
        saved.ifPresent(c -> {
            dataIntegrityEngine.recordCandleClosed(c.getSymbol());
            log.info("{} {} candle: O={} H={} L={} C={} V={}",
                    c.getSymbol(), formatTimeframeLabel(c.getTimeframe()),
                    c.getOpen(), c.getHigh(), c.getLow(), c.getClose(), c.getVolume());
        });
        return saved;
    }

    private String formatTimeframeLabel(String timeframe) {
        if ("5MIN".equals(timeframe)) {
            return "5m";
        }
        return timeframe;
    }

    LocalDateTime windowStart(LocalDateTime time) {
        int minutes = tradingProperties.getCandleMinutes();
        int windowMinute = (time.getMinute() / minutes) * minutes;
        return time.truncatedTo(ChronoUnit.HOURS).withMinute(windowMinute).withSecond(0).withNano(0);
    }

    private String candleKey(String symbol) {
        return symbol + ":" + tradingProperties.getTimeframe();
    }

    void setClockForTest(java.util.function.Supplier<LocalDateTime> clock) {
        this.clock = clock;
    }

    private record HeldVolume(LocalDateTime windowStart, long volume) {
    }

    private static final class MutableCandle {
        String symbol;
        String timeframe;
        int candleMinutes;
        LocalDateTime openTime;
        LocalDateTime closeTime;
        BigDecimal open;
        BigDecimal high;
        BigDecimal low;
        BigDecimal close;
        long volume;

        static MutableCandle open(String symbol, TradingProperties props, LocalDateTime openTime,
                                  double price, long volume) {
            MutableCandle c = new MutableCandle();
            c.symbol = symbol;
            c.timeframe = props.getTimeframe();
            c.candleMinutes = props.getCandleMinutes();
            c.openTime = openTime;
            c.closeTime = openTime.plusMinutes(c.candleMinutes);
            BigDecimal p = BigDecimal.valueOf(price);
            c.open = p;
            c.high = p;
            c.low = p;
            c.close = p;
            c.volume = volume;
            return c;
        }

        void update(double price, long tickVolume) {
            BigDecimal p = BigDecimal.valueOf(price);
            if (p.compareTo(high) > 0) {
                high = p;
            }
            if (p.compareTo(low) < 0) {
                low = p;
            }
            close = p;
            if (tickVolume > 0) {
                volume += tickVolume;
            }
        }

        void addVolume(long tradedVolume) {
            if (tradedVolume > 0) {
                volume += tradedVolume;
            }
        }

        boolean hasData() {
            return open != null;
        }

        Candle toEntity() {
            return Candle.builder()
                    .symbol(symbol)
                    .timeframe(timeframe)
                    .open(open)
                    .high(high)
                    .low(low)
                    .close(close)
                    .volume(volume)
                    .openTime(openTime)
                    .closeTime(closeTime)
                    .build();
        }
    }
}
