package com.tradingbot.system;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Ensures hot-path indexes exist on remote Postgres (ddl-auto=update does not add all composite indexes).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DatabasePerformanceIndexBootstrap {

    private static final String[] INDEX_DDL = {
            """
            CREATE INDEX IF NOT EXISTS idx_exec_telemetry_closed_desc
            ON execution_telemetry (closed_at DESC NULLS LAST)
            WHERE closed_at IS NOT NULL
            """,
            """
            CREATE INDEX IF NOT EXISTS idx_exec_telemetry_paper_exec
            ON execution_telemetry (paper_execution_id)
            WHERE paper_execution_id IS NOT NULL
            """,
            """
            CREATE INDEX IF NOT EXISTS idx_paper_exec_status_submitted
            ON paper_execution_records (status, submitted_at DESC)
            """,
            """
            CREATE INDEX IF NOT EXISTS idx_paper_exec_updated_desc
            ON paper_execution_records (updated_at DESC NULLS LAST)
            """,
            """
            CREATE INDEX IF NOT EXISTS idx_paper_exec_ibkr_order
            ON paper_execution_records (ibkr_order_id)
            WHERE ibkr_order_id IS NOT NULL
            """,
            """
            CREATE INDEX IF NOT EXISTS idx_paper_exec_exit_ibkr_order
            ON paper_execution_records (exit_ibkr_order_id)
            WHERE exit_ibkr_order_id IS NOT NULL
            """,
            """
            CREATE INDEX IF NOT EXISTS idx_daily_trend_as_of_desc
            ON daily_trend_score (as_of_date DESC)
            """,
            """
            CREATE INDEX IF NOT EXISTS idx_daily_trend_as_of_score
            ON daily_trend_score (as_of_date, trend_score DESC)
            """,
            """
            CREATE INDEX IF NOT EXISTS idx_daily_regime_as_of
            ON daily_regime (as_of_date DESC)
            """,
            """
            CREATE INDEX IF NOT EXISTS idx_daily_rs_as_of
            ON daily_relative_strength (as_of_date DESC)
            """,
            """
            CREATE INDEX IF NOT EXISTS idx_swing_pred_status_generated
            ON swing_prediction_registry (outcome_status, generated_at DESC)
            """,
            """
            CREATE INDEX IF NOT EXISTS idx_swing_pred_generated_desc
            ON swing_prediction_registry (generated_at DESC)
            """,
            """
            CREATE INDEX IF NOT EXISTS idx_signal_outcome_session_desc
            ON signal_outcomes (session_date DESC)
            """,
            """
            CREATE INDEX IF NOT EXISTS idx_trading_signals_ts_desc
            ON trading_signals (timestamp DESC)
            """,
            """
            CREATE INDEX IF NOT EXISTS idx_decision_trace_at_desc
            ON decision_trace (recorded_at DESC)
            """,
            """
            CREATE INDEX IF NOT EXISTS idx_candles_sym_tf_time_desc
            ON candles (symbol, timeframe, open_time DESC)
            """
    };

    private final JdbcTemplate jdbcTemplate;

    @Value("${app.runtime-workers.enabled:true}")
    private boolean runtimeWorkersEnabled = true;

    @EventListener(ApplicationReadyEvent.class)
    public void ensureIndexes() {
        if (!runtimeWorkersEnabled) {
            return;
        }
        int created = 0;
        for (String ddl : INDEX_DDL) {
            try {
                jdbcTemplate.execute(ddl);
                created++;
            } catch (Exception ex) {
                log.warn("Index DDL skipped ({}): {}", ex.getClass().getSimpleName(), ex.getMessage());
            }
        }
        log.info("Database performance indexes verified ({} statements)", created);
    }
}
