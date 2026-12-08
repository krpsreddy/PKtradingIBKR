package com.tradingbot.strategy;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/** Single-row table holding the strategy chosen in the UI (new table, additive). */
@Entity
@Table(name = "strategy_selection")
@Getter
@Setter
@NoArgsConstructor
public class StrategySelectionState {

    @Id
    private Long id;

    @Column(name = "active_strategy_id", nullable = false, length = 64)
    private String activeStrategyId;

    @Column(name = "previous_strategy_id", length = 64)
    private String previousStrategyId;

    @Column(name = "changed_at")
    private Instant changedAt;

    @Column(name = "changed_by", length = 64)
    private String changedBy;
}