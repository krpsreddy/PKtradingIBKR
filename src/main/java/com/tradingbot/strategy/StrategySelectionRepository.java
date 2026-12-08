package com.tradingbot.strategy;

import org.springframework.data.jpa.repository.JpaRepository;

public interface StrategySelectionRepository extends JpaRepository<StrategySelectionState, Long> {
}