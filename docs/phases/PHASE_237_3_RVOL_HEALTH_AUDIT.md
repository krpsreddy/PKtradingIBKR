# Phase 237.3 — RVOL Health Audit & Failsafe

## Problem

Penalty legitimacy showed **actualRvol = 0.00** on ~94% of symbols with full **-15 RVOL penalty**, crushing bullish scores market-wide. Likely IBKR/volume feed issue, not genuine low RVOL.

## Solution

### `GET /api/scanner/rvol-health`

Per symbol:
- `todayVolume`, `averageVolume20d`, `averageVolume50d`
- `computedRvol`, `rvolSource` (LIVE_ESTIMATED, CONTEXT_RELATIVE, INDICATOR, COMPUTED_SESSION, NONE)
- `hasLiveVolume`, `hasHistoricalVolume`, `volumeDataAgeSeconds`
- `rvolPenaltyApplied`, `symbolHealthState`

Universe summary:
- `rvolZeroCount`, `rvolBelowThresholdCount`, `rvolHealthyCount`
- `zeroRvolPercent`, `healthyRvolPercent`

### Failsafe `RVOL_DATA_FAILURE`

Triggers when:
- `zeroRvolPercent >= 70%` **OR**
- `healthyRvolPercent <= 10%`

When active:
- `rvolPenalty = 0` in regime audit
- Audit note: *"RVOL penalty bypassed due to market-wide RVOL data failure"*
- `rvolPenaltySuppressed = true` on penalty audit rows

### Penalty audit extensions

- `rvolHealthState`: HEALTHY | DEGRADED | FAILED
- `rvolPenaltySuppressed`: boolean

### Mobile Monitor

**Scanner Health** panel polls `/api/scanner/rvol-health` summary.

## Verify

```bash
curl -s http://localhost:8180/api/scanner/rvol-health | jq '.summary, .flags, .rvolDataFailure'
curl -s http://localhost:8180/api/scanner/penalty-legitimacy | jq '.symbols[0] | {symbol, rvolPenalty, rvolHealthState, rvolPenaltySuppressed}'
```

Refresh order: scanner calls `rvolHealthService.refreshFromUniverse()` **before** regime audit records each cycle.
