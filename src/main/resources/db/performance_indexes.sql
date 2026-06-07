-- Optional manual apply on remote Postgres (also run automatically at startup via DatabasePerformanceIndexBootstrap).
-- psql -h 192.168.2.17 -U trading -d trading_signals -f src/main/resources/db/performance_indexes.sql

CREATE INDEX IF NOT EXISTS idx_exec_telemetry_closed_desc
    ON execution_telemetry (closed_at DESC NULLS LAST) WHERE closed_at IS NOT NULL;

CREATE INDEX IF NOT EXISTS idx_exec_telemetry_paper_exec
    ON execution_telemetry (paper_execution_id) WHERE paper_execution_id IS NOT NULL;

CREATE INDEX IF NOT EXISTS idx_paper_exec_status_submitted
    ON paper_execution_records (status, submitted_at DESC);

CREATE INDEX IF NOT EXISTS idx_paper_exec_updated_desc
    ON paper_execution_records (updated_at DESC NULLS LAST);

CREATE INDEX IF NOT EXISTS idx_daily_trend_as_of_desc ON daily_trend_score (as_of_date DESC);
CREATE INDEX IF NOT EXISTS idx_daily_trend_as_of_score ON daily_trend_score (as_of_date, trend_score DESC);

CREATE INDEX IF NOT EXISTS idx_swing_pred_status_generated
    ON swing_prediction_registry (outcome_status, generated_at DESC);

CREATE INDEX IF NOT EXISTS idx_trading_signals_ts_desc ON trading_signals (timestamp DESC);

CREATE INDEX IF NOT EXISTS idx_candles_sym_tf_time_desc ON candles (symbol, timeframe, open_time DESC);
