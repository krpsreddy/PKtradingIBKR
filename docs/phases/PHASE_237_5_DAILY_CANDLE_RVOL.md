# Phase 237.5 — Daily Candle Volume as Primary RVOL Source

## Change

`DailyVolumeProfileService` reads `daily_candle` and becomes the canonical baseline for RVOL.

### Resolution order

1. `DAILY_CANDLE_20D` — `todayVolume / avgVolume20d`
2. `DAILY_CANDLE_50D` — if 20d missing
3. `TRADING_SYMBOL_AVG` — `trading_symbol.avg_daily_volume`
4. `LIVE_ESTIMATED` — OpenScout (fallback)
5. `CONTEXT_RELATIVE` — hydrated / legacy context
6. `NONE`

## Integration

| Component | Behavior |
|-----------|----------|
| `LiveScannerService` | `hydrateSymbolContext()` before each `evaluate()` |
| `SymbolContext` | `dailyAvgVolume20d/50d`, `rvolBaselineSource`, `relativeVolume` |
| `LiveSignalContextFactory` | Prefers hydrated `relativeVolume` |
| `RvolHealthService` | Uses `RvolResolutionService` |
| `RegimeDecisionAuditEngine` | RVOL from resolution service |
| `PremarketIntelligenceEngine` | Daily avg for PM RVOL analyzer |

## Verify

```bash
curl -s http://localhost:8180/api/scanner/rvol-trace/AAPL | jq '{
  averageVolume20dUsed, averageVolume50dUsed, sourceUsed, rvolSource, computedRvol
}'
curl -s http://localhost:8180/api/scanner/rvol-health | jq '.rvolSourceMix'
```

Expected for AAPL with daily hydration + live volume:

- `averageVolume20dUsed` ≈ 26,848,054
- `sourceUsed` = `DAILY_CANDLE_20D`
- `rvolSource` = `DAILY_CANDLE_20D`
