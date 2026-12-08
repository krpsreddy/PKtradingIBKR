package com.tradingbot.strategy.daily;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.time.LocalDate;

/**
 * Per-session benchmark (SPY SMA-rising) filter outcome for a daily strategy: one row per strategy and session.
 * Additive observability table; it never drives trading decisions.
 */
@Entity
@Table(name = "strategy_benchmark_session",
        uniqueConstraints = @UniqueConstraint(name = "uk_strategy_benchmark_session", columnNames = {"strategy_id", "session_date"}))
@Getter
@Setter
@NoArgsConstructor
public class StrategyBenchmarkSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "strategy_id", nullable = false, length = 64)
    private String strategyId;

    @Column(name = "session_date", nullable = false)
    private LocalDate sessionDate;

    @Column(name = "benchmark_symbol", length = 16)
    private String benchmarkSymbol;

    /** OK, BENCHMARK_MISSING or INSUFFICIENT_HISTORY. */
    @Column(length = 32)
    private String status;

    /** True when the filter passed (SMA rising), false when it blocked entries, null when it could not be evaluated. */
    private Boolean passed;

    @Column(name = "benchmark_close")
    private Double benchmarkClose;

    private Double sma;

    @Column(name = "sma_lookback")
    private Double smaLookback;

    @Column(name = "sma_length")
    private Integer smaLength;

    @Column(name = "lookback_sessions")
    private Integer lookbackSessions;

    @Column(name = "strategy_active")
    private Boolean strategyActive;

    /** Eligible entry setups (close above SMA200 and RSI below the threshold) blocked only by the filter. */
    @Column(name = "blocked_setups")
    private Integer blockedSetups;

    @Column(name = "blocked_symbols", length = 1000)
    private String blockedSymbols;

    @Column(length = 16)
    private String origin;

    @Column(name = "updated_at")
    private Instant updatedAt;
}
