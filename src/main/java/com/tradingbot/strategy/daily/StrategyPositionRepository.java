package com.tradingbot.strategy.daily;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface StrategyPositionRepository extends JpaRepository<StrategyPosition, Long> {

    List<StrategyPosition> findByStrategyIdAndStatusOrderBySymbolAsc(
            String strategyId, DailyStrategyEnums.PositionStatus status);

    Optional<StrategyPosition> findFirstByStrategyIdAndSymbolAndStatus(
            String strategyId, String symbol, DailyStrategyEnums.PositionStatus status);

    List<StrategyPosition> findByStrategyIdAndStatusOrderByExitDateDescIdDesc(
            String strategyId, DailyStrategyEnums.PositionStatus status);

    long countByStrategyId(String strategyId);

    long countByStrategyIdAndStatus(String strategyId, DailyStrategyEnums.PositionStatus status);
}