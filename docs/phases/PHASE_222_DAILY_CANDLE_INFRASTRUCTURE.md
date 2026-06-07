# Phase 222 — Daily Candle Infrastructure

Parallel **daily** timeframe store alongside existing **5m** candles. No replacement of intraday pipeline.

## Package

`com.tradingbot.swing`

| Subpackage | Role |
|------------|------|
| `daily/` | `DailyCandle` entity, `DailyCandleSource`, health service |
| `loader/` | IBKR + Finnhub loaders, hydration, 06:00 refresh scheduler |
| `storage/` | JPA repository + idempotent upsert |
| `dto/` | `DailyHealthDto` |
| `api/` | `GET /api/swing/daily-health` |

## Table `daily_candle`

- Unique `(symbol, date)`
- Fields: OHLCV, `source` (`IBKR` | `FINNHUB`), `created_at`
- Target: **252** trading days per watchlist symbol (~1 year)

## Providers (priority)

1. **IBKR** — `reqHistoricalData` with `1 day` bars, req-id range `9201–9399`
2. **Finnhub** — REST `/stock/candle?resolution=D` when IBKR unavailable or returns no bars

Config: `swing.daily.*` in `application.properties`; `FINNHUB_API_KEY` in `application-local.properties`.

## Schedulers

| Trigger | When |
|---------|------|
| Startup | `DailyHistoryBootstrapRunner` after `swing.daily.startup-delay-ms` |
| Broker ready | `BrokerConnectionManager.onReady` → `hydrateFullWatchlist` |
| Refresh | Cron `0 0 6 * * *` America/New_York — last 5 days per symbol |

## Health API

`GET /api/swing/daily-health`

Returns: symbols loaded, missing symbols, last refresh, total candles, provider flags.

## Success criteria

Every **scan-enabled** watchlist symbol has ≥252 daily rows in `daily_candle` (IBKR and/or Finnhub).
