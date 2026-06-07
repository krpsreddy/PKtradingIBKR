package com.tradingbot.swing.storage;

import com.tradingbot.swing.daily.trend.DailyRegime;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface DailyRegimeRepository extends JpaRepository<DailyRegime, Long> {

    Optional<DailyRegime> findBySymbolAndAsOfDate(String symbol, LocalDate asOfDate);

    Optional<DailyRegime> findFirstBySymbolOrderByAsOfDateDesc(String symbol);

    List<DailyRegime> findBySymbolOrderByAsOfDateAsc(String symbol);

    List<DailyRegime> findByAsOfDateOrderByRegimeAsc(LocalDate asOfDate);

    @Query("SELECT MAX(r.asOfDate) FROM DailyRegime r")
    Optional<LocalDate> findLatestAsOfDate();

    List<DailyRegime> findByAsOfDate(LocalDate asOfDate);

    List<DailyRegime> findByAsOfDateAndRegime(LocalDate asOfDate, String regime);
}
