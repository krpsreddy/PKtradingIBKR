package com.tradingbot.strategy.daily;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface StrategySignalRepository extends JpaRepository<StrategySignal, Long> {

    boolean existsByIdempotencyKey(String idempotencyKey);

    List<StrategySignal> findByStrategyIdAndSignalDateOrderBySymbolAsc(String strategyId, LocalDate signalDate);

    List<StrategySignal> findTop100ByStrategyIdOrderBySignalDateDescIdDesc(String strategyId);

    long countByStrategyId(String strategyId);
}