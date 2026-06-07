package com.tradingbot.swing.storage;

import com.tradingbot.swing.daily.DailyCandle;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface DailyCandleRepository extends JpaRepository<DailyCandle, Long> {

    long countBySymbol(String symbol);

    long count();

    Optional<DailyCandle> findBySymbolAndDate(String symbol, LocalDate date);

    List<DailyCandle> findBySymbolOrderByDateAsc(String symbol);

    Optional<DailyCandle> findTopBySymbolOrderByDateDesc(String symbol);

    List<DailyCandle> findBySymbolAndDateBetweenOrderByDateAsc(String symbol, LocalDate from, LocalDate to);

    @Query("SELECT MAX(c.createdAt) FROM DailyCandle c")
    Optional<java.time.LocalDateTime> findLatestCreatedAt();

    @Query("SELECT c.symbol FROM DailyCandle c GROUP BY c.symbol HAVING COUNT(c) >= :minDays")
    List<String> findSymbolsWithAtLeastDays(@Param("minDays") long minDays);

    @Modifying
    @Query(value = """
            INSERT INTO daily_candle (symbol, "date", open, high, low, close, volume, source, created_at)
            VALUES (:symbol, :date, :open, :high, :low, :close, :volume, :source, :createdAt)
            ON CONFLICT (symbol, "date") DO NOTHING
            """, nativeQuery = true)
    int insertIgnoreDuplicate(@Param("symbol") String symbol,
                              @Param("date") LocalDate date,
                              @Param("open") java.math.BigDecimal open,
                              @Param("high") java.math.BigDecimal high,
                              @Param("low") java.math.BigDecimal low,
                              @Param("close") java.math.BigDecimal close,
                              @Param("volume") Long volume,
                              @Param("source") String source,
                              @Param("createdAt") java.time.LocalDateTime createdAt);

    default int insertIgnoreDuplicate(DailyCandle candle) {
        return insertIgnoreDuplicate(
                candle.getSymbol().toUpperCase(),
                candle.getDate(),
                candle.getOpen(),
                candle.getHigh(),
                candle.getLow(),
                candle.getClose(),
                candle.getVolume(),
                candle.getSource(),
                candle.getCreatedAt()
        );
    }
}
