package com.tradingbot.strategy.daily;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.time.LocalDate;

/** An eligible entry setup that a session-level filter (e.g. the benchmark) blocked. Never queued or traded. */
@Entity
@Table(name = "strategy_blocked_setup",
        uniqueConstraints = @UniqueConstraint(name = "uk_strategy_blocked_setup",
                columnNames = {"strategy_id", "session_date", "symbol"}),
        indexes = @Index(name = "ix_strategy_blocked_setup_date", columnList = "strategy_id, session_date"))
@Getter
@Setter
@NoArgsConstructor
public class StrategyBlockedSetup {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "strategy_id", nullable = false, length = 64)
    private String strategyId;

    @Column(name = "session_date", nullable = false)
    private LocalDate sessionDate;

    @Column(nullable = false, length = 16)
    private String symbol;

    @Column(name = "close_price")
    private Double closePrice;

    private Double rsi;

    @Column(name = "sma_trend")
    private Double smaTrend;

    @Column(length = 64)
    private String reason;

    @Column(length = 16)
    private String origin;

    @Column(name = "created_at")
    private Instant createdAt;
}
