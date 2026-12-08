package com.tradingbot.strategy.daily;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface StrategyBlockedSetupRepository extends JpaRepository<StrategyBlockedSetup, Long> {

    boolean existsByStrategyIdAndSessionDateAndSymbol(String strategyId, LocalDate sessionDate, String symbol);

    List<StrategyBlockedSetup> findByStrategyIdAndSessionDateOrderByRsiAscSymbolAsc(String strategyId, LocalDate sessionDate);

    List<StrategyBlockedSetup> findByStrategyIdAndSessionDateBetweenOrderBySessionDateAscRsiAscSymbolAsc(String strategyId,
                                                                                                        LocalDate from, LocalDate to);

    long countByStrategyId(String strategyId);
}
