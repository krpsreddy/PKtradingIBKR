package com.tradingbot.swing.storage;

import com.tradingbot.swing.daily.trend.DailyTrendScore;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface DailyTrendScoreRepository extends JpaRepository<DailyTrendScore, Long> {

    Optional<DailyTrendScore> findBySymbolAndAsOfDate(String symbol, LocalDate asOfDate);

    Optional<DailyTrendScore> findFirstBySymbolOrderByAsOfDateDesc(String symbol);

    List<DailyTrendScore> findByAsOfDateOrderByTrendScoreDesc(LocalDate asOfDate);

    @Query("SELECT MAX(t.asOfDate) FROM DailyTrendScore t")
    Optional<LocalDate> findLatestAsOfDate();

    List<DailyTrendScore> findByAsOfDate(LocalDate asOfDate);
}
