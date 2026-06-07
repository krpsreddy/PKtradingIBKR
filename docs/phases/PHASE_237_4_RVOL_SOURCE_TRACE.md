# Phase 237.4 — RVOL Source Trace

## Root cause (code review)

Live scanner **does not read `daily_candle`** for RVOL baselines. `RvolHealthService` resolves averages from:

1. `SymbolContext.latestIndicators.avgVolume` — **usually null** (never set on `LiveScannerService` refresh)
2. `SymbolContext.avgDailyVolume` — only set when `OpenScoutSignalService.onTick` runs
3. `trading_symbol.avg_daily_volume` — often null unless backfilled
4. Session RVOL only if `todayVolume > 0` **and** avg20 > 0

Hence `rvolSource = NONE` and `averageVolume20d = 0` for most symbols even when `daily_candle` has history.

### Data stores

| Store | Table | Used by scanner RVOL? |
|-------|-------|------------------------|
| Daily swing bars | `daily_candle` | **No** (swing / IBKR daily loader only) |
| Intraday 5m | `candles` | Indirect via OpenScout `avgBarVolume` |
| Symbol metadata | `trading_symbol.avg_daily_volume` | Yes, if populated |
| Live session | `CandleAggregatorService` | `todayVolume` only |

### OpenScout RVOL (when ticks run)

```
estimateRvol(liveVolume, avgBarVolume, openTime)
  → SymbolContext.liveEstimatedRvol
```

`avgBarVolume` = `IndicatorCalculationService.calculateIndicators(5m candles).avgVolume`

## APIs

### `GET /api/scanner/rvol-trace/{symbol}`

Example: `GET /api/scanner/rvol-trace/AAPL`

Returns last 30 `daily_candle` rows, intraday baseline, scanner context, engine steps, `failureReason`, `scannerFailureReason`, `recommendedFixes`.

`failureReason` values: `NO_DAILY_CANDLES`, `NO_VOLUME_IN_CANDLES`, `AVERAGE_VOLUME_ZERO`, `NO_LIVE_SESSION_VOLUME`, `RVOL_COMPUTED`, `RVOL_SOURCE_LIVE_ESTIMATED`, `RVOL_SOURCE_NONE`.

### `GET /api/scanner/rvol-source-audit`

Universe counts: symbols with/without daily history, volume history, working RVOL.

## Verify

```bash
curl -s http://localhost:8180/api/scanner/rvol-trace/AAPL | jq '{failureReason, scannerFailureReason, recommendedFixes, daily: .dailyCandleBaseline, scanner: .scannerContext}'
curl -s http://localhost:8180/api/scanner/rvol-source-audit | jq .
```

## Recommended fix (Phase 237.5+)

1. On each `LiveScannerService.refreshInternal`, load 20d avg from `daily_candle` (or `trading_symbol`) into `SymbolContext`.
2. Set `latestIndicators` from `CandleHistoryService` + `IndicatorCalculationService`.
3. Fall back to `todayVolume / avgDaily20` for `rvolLabel` when live estimate missing.
