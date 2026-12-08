package com.tradingbot.strategy.daily;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface StrategyOrderRepository extends JpaRepository<StrategyOrder, Long> {

    boolean existsByIdempotencyKey(String idempotencyKey);

    List<StrategyOrder> findByStrategyIdAndStatusOrderByExecuteOnAscIdAsc(
            String strategyId, DailyStrategyEnums.OrderStatus status);

    List<StrategyOrder> findByStrategyIdAndStatusAndExecuteOnLessThanEqualOrderByExecuteOnAscIdAsc(
            String strategyId, DailyStrategyEnums.OrderStatus status, LocalDate executeOn);

    List<StrategyOrder> findTop100ByStrategyIdOrderByIdDesc(String strategyId);

    long countByStrategyId(String strategyId);

    long countByStrategyIdAndStatus(String strategyId, DailyStrategyEnums.OrderStatus status);
}