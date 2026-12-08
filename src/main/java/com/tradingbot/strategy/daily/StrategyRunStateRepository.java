package com.tradingbot.strategy.daily;

import org.springframework.data.jpa.repository.JpaRepository;

public interface StrategyRunStateRepository extends JpaRepository<StrategyRunState, String> {
}