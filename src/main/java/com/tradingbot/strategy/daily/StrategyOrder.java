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

/** A next-session-open order queued by a daily strategy. Filled only by the existing simulator path. */
@Entity
@Table(name = "strategy_order",
        uniqueConstraints = @UniqueConstraint(name = "uk_strategy_order_idem", columnNames = "idempotency_key"),
        indexes = @Index(name = "ix_strategy_order_strategy_status", columnList = "strategy_id, status"))
@Getter
@Setter
@NoArgsConstructor
public class StrategyOrder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "strategy_id", nullable = false, length = 64)
    private String strategyId;

    @Column(nullable = false, length = 16)
    private String symbol;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 8)
    private DailyStrategyEnums.OrderSide side;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private DailyStrategyEnums.OrderStatus status;

    @Column(name = "signal_id")
    private Long signalId;

    @Column(name = "signal_date", nullable = false)
    private LocalDate signalDate;

    @Column(name = "execute_on", nullable = false)
    private LocalDate executeOn;

    private Integer quantity;

    @Column(name = "fill_price")
    private Double fillPrice;

    @Column(name = "filled_at")
    private Instant filledAt;

    @Column(name = "execution_source", length = 16)
    private String executionSource;

    @Column(name = "route_decision", length = 400)
    private String routeDecision;

    @Column(name = "position_id")
    private Long positionId;

    @Column(name = "idempotency_key", nullable = false, length = 160)
    private String idempotencyKey;

    @Column(length = 16)
    private String origin;

    @Column(name = "created_at")
    private Instant createdAt;

    @Column(name = "updated_at")
    private Instant updatedAt;
}