# Phase 227.1 — Operational Entry Ranking

## Problem
Scanner ranked by trend-heavy composite score — EXTENDED / WAIT names (e.g. CRWD +22% EMA20) appeared above tight BUY_NOW entries (e.g. NVDA 1.4%).

## Changes

### 227.1A — Action buckets
- `OperationalAction` (long): BUY_NOW → BUY_PULLBACK → WAIT → TAKE_PROFITS → AVOID
- `PutOperationalAction` (short): PUT_NOW → WAIT_FOR_BOUNCE → LATE_SHORT → AVOID
- `OperationalRanking` — sort by bucket first, then `finalRankScore`, then `entryQualityScore`

### 227.1B — Entry-dominant score
`finalRankScore = 50% entry + 30% trend + 20% risk`

### 227.1C — Regime extension overrides
`DailyRegimeClassifier.applyExtensionOverrides()` before entry analysis:
- EMA20 distance > 12% → EXTENDED
- EMA20 > 25% + persistence > 70 + RS > 80 → PARABOLIC

### 227.1D — Entry quality penalties
EMA20 / EMA50 distance bands and persistence-decay penalties applied to entry quality.

### 227.1E — Mobile
Swing tab grouped by action sections; cards show Entry/Trend/Risk quality and EMA distances.

## Verify
```bash
mvn test -Dtest=OperationalRankingTest,EntryIntelligenceEngineTest,DailyRegimeClassifierOverrideTest
curl -s 'http://localhost:8180/api/swing/longs?limit=10' | jq '.opportunities[] | {symbol, longEntryState, finalRankScore, distanceFromEma20Pct}'
```

BUY_NOW rows should appear before WAIT rows in the JSON array order.
