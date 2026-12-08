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
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.time.LocalDate;

/** A position owned by one daily strategy. Never shared with paper_execution_records. */
@Entity
@Table(name = "strategy_position",
        indexes = @Index(name = "ix_strategy_position_strategy_status", columnList = "strategy_id, status"))
@Getter
@Setter
@NoArgsConstructor
public class StrategyPosition {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "strategy_id", nullable = false, length = 64)
    private String strategyId;

    @Column(nullable = false, length = 16)
    private String symbol;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 8)
    private DailyStrategyEnums.PositionStatus status;

    @Column(name = "entry_signal_date")
    private LocalDate entrySignalDate;

    @Column(name = "entry_date", nullable = false)
    private LocalDate entryDate;

    @Column(name = "entry_price", nullable = false)
    private Double entryPrice;

    @Column(nullable = false)
    private Integer quantity;

    @Column(name = "entry_order_id")
    private Long entryOrderId;

    @Column(name = "exit_signal_date")
    private LocalDate exitSignalDate;

    @Column(name = "exit_date")
    private LocalDate exitDate;

    @Column(name = "exit_price")
    private Double exitPrice;

    @Column(name = "exit_reason", length = 64)
    private String exitReason;

    @Column(name = "exit_order_id")
    private Long exitOrderId;

    @Column(name = "realized_pnl")
    private Double realizedPnl;

    @Column(name = "commission")
    private Double commission;

    @Column(name = "last_close")
    private Double lastClose;

    @Column(name = "last_mark_date")
    private LocalDate lastMarkDate;

    @Column(name = "created_at")
    private Instant createdAt;

    @Column(name = "updated_at")
    private Instant updatedAt;
}