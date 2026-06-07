package com.tradingbot.swing.storage;

import com.tradingbot.swing.daily.trend.DailyRelativeStrength;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.Optional;

public interface DailyRelativeStrengthRepository extends JpaRepository<DailyRelativeStrength, Long> {

    Optional<DailyRelativeStrength> findBySymbolAndAsOfDate(String symbol, LocalDate asOfDate);

    Optional<DailyRelativeStrength> findFirstBySymbolOrderByAsOfDateDesc(String symbol);
}
