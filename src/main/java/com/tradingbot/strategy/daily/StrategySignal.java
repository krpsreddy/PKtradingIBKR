package com.tradingbot.strategy.daily;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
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

/** A daily-strategy signal. The idempotency key (strategy|symbol|signal date|type) is unique. */
@Entity
@Table(name = "strategy_signal",
        uniqueConstraints = @UniqueConstraint(name = "uk_strategy_signal_idem", columnNames = "idempotency_key"),
        indexes = @Index(name = "ix_strategy_signal_strategy_date", columnList = "strategy_id, signal_date"))
@Getter
@Setter
@NoArgsConstructor
public class StrategySignal {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "strategy_id", nullable = false, length = 64)
    private String strategyId;

    @Column(nullable = false, length = 16)
    private String symbol;

    @Column(name = "signal_date", nullable = false)
    private LocalDate signalDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "signal_type", nullable = false, length = 16)
    private DailyStrategyEnums.SignalType signalType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private DailyStrategyEnums.SignalStatus status;

    @Column(length = 255)
    private String reason;

    @Column(name = "close_price")
    private Double closePrice;

    private Double rsi;

    @Column(name = "sma_trend")
    private Double smaTrend;

    @Column(name = "sma_exit")
    private Double smaExit;

    @Column(name = "benchmark_rising")
    private Boolean benchmarkRising;

    @Column(name = "idempotency_key", nullable = false, length = 160)
    private String idempotencyKey;

    @Column(length = 16)
    private String origin;

    @Column(name = "created_at")
    private Instant createdAt;
}