package com.tradingbot.strategy.daily;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.time.LocalDate;

/** Per-strategy progress marker used for idempotent catch-up and restart recovery. */
@Entity
@Table(name = "strategy_run_state")
@Getter
@Setter
@NoArgsConstructor
public class StrategyRunState {

    @Id
    @Column(name = "strategy_id", length = 64)
    private String strategyId;

    @Column(name = "last_evaluated_session")
    private LocalDate lastEvaluatedSession;

    @Column(name = "last_status", length = 40)
    private String lastStatus;

    @Column(name = "last_message", length = 1000)
    private String lastMessage;

    @Column(name = "benchmark_status", length = 200)
    private String benchmarkStatus;

    @Column(name = "missing_candles", length = 1000)
    private String missingCandles;

    @Column(name = "evaluated_symbols")
    private Integer evaluatedSymbols;

    @Column(name = "last_run_at")
    private Instant lastRunAt;
}