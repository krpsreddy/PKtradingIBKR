# Phase 223 — Daily Trend Intelligence

Higher-timeframe swing intelligence built on Phase 222 `daily_candle` data. The **5m ecosystem is unchanged**.

## Tables

| Table | Purpose |
|-------|---------|
| `daily_trend_score` | 0–100 trend score + EMA/ATR/52w fields |
| `daily_regime` | Regime label + summary |
| `daily_relative_strength` | RS vs SPY/QQQ (20d return spread) |

Unique key: `(symbol, as_of_date)`.

## Calculations

- **EMA** 20 / 50 / 200 (ta4j daily series)
- **ATR** (14) and **ATR%** = ATR / close
- **52-week position** — close vs 252-day high/low range
- **Relative strength** — 20d return minus SPY and QQQ 20d returns

## Trend score (0–100)

| Component | Weight |
|-----------|--------|
| EMA alignment | 35% |
| RS vs SPY/QQQ | 30% |
| ATR quality | 15% |
| Trend persistence (closes above EMA20, 20d) | 20% |

Requires **≥210** daily bars per symbol.

## Regimes

`EARLY_TREND` · `HEALTHY_CONTINUATION` · `PULLBACK_CONTINUATION` · `SWING_BREAKOUT` · `EXTENDED` · `EXHAUSTION` · `FAILED_TREND` · `DISTRIBUTION`

## APIs

| Method | Path |
|--------|------|
| GET | `/api/swing/trend` — optional `?symbol=` |
| GET | `/api/swing/regimes` — optional `?symbol=` |
| POST | `/api/swing/trend/refresh` — manual recompute |

## Schedulers

- **06:00 ET** — daily candle refresh (Phase 222) + trend recompute
- **06:15 ET** — dedicated trend refresh cron
- **Startup** — hydration then trend refresh ~2 min after initial hydration delay

## Success

Every scan-enabled watchlist symbol with sufficient daily history has a row in all three tables for the latest `as_of_date`.
