package com.tradingbot.strategy.daily;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface StrategyBenchmarkSessionRepository extends JpaRepository<StrategyBenchmarkSession, Long> {

    Optional<StrategyBenchmarkSession> findByStrategyIdAndSessionDate(String strategyId, LocalDate sessionDate);

    List<StrategyBenchmarkSession> findByStrategyIdAndSessionDateBetweenOrderBySessionDateAsc(String strategyId,
                                                                                              LocalDate from, LocalDate to);

    List<StrategyBenchmarkSession> findTop60ByStrategyIdOrderBySessionDateDesc(String strategyId);

    long countByStrategyId(String strategyId);
}
