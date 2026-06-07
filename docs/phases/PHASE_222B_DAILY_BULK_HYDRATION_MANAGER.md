# Phase 222B — Daily Bulk Hydration Manager + Discovery Preparation

## Goal

User-controlled bulk daily history hydration (sequential IBKR pacing) with progress tracking and discovery-readiness metrics — without auto-load on startup or broker ready.

## Backend

| Component | Role |
|-----------|------|
| `DailyHydrationJob` | JPA entity `daily_hydration_job` — resumable job state |
| `DailyBulkHydrationManager` | Queue, sequential worker, cancel, recovery on `ApplicationReadyEvent` |
| `DailyHistoryHydrationService` | Per-symbol load + bulk completion callbacks + `refreshSymbol` after each symbol |
| `DailyDiscoveryReadinessService` | Counts symbols with ≥200 daily candles |

## APIs

| Method | Path |
|--------|------|
| GET | `/api/swing/daily-hydration/status` |
| GET | `/api/swing/daily-hydration/job` |
| POST | `/api/swing/daily-hydration/{symbol}/load` |
| POST | `/api/swing/daily-hydration/load-selected` |
| POST | `/api/swing/daily-hydration/load-all` |
| POST | `/api/swing/daily-hydration/cancel` |
| GET | `/api/swing/discovery/readiness` |

## Config

```properties
swing.daily.hydration-on-startup=false
swing.daily.hydration-on-broker-ready=false
swing.daily.discovery-ready-min-candles=200
```

## UI

Global Edge Lab → Replay Review → **Daily Candle Hydration**

- Per-row Load / Retry (unchanged)
- **Load Selected** / **Load All Daily History** / **Cancel**
- Progress: loaded count, %, current symbol, remaining

## Scheduler

`DailyCandleRefreshScheduler` — 6:00 ET `refreshRecentDaysParallel()` only (recent days, parallel).

## Out of scope (this phase)

- Daily Autonomous Discovery execution
- Swing Scanner execution
