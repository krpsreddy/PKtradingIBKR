# Phase 227 — Entry Intelligence Engine

## Problem
Phase 226 ranked **trend quality** (strongest structures), not **entry timing**. An A+ EXTENDED name can be a terrible chase; a B SECOND_LEG can be the best entry.

## Goal
Every swing row answers: buy now, wait, pullback, take profits, or avoid — and the scanner ranks **best entries today**, not best historical trends.

## Backend (`com.tradingbot.swing.scanner`)

| Component | Role |
|-----------|------|
| `EntryState` | `BUY_NOW`, `BUY_PULLBACK` (UI: WAIT PULLBACK), `WAIT`, `TAKE_PROFITS`, `AVOID` |
| `PutEntryState` | `PUT_NOW`, `WAIT_FOR_BOUNCE`, `LATE_SHORT`, `AVOID`, `NONE` |
| `EntryIntelligenceEngine` | Classifies long/put entry + `EntryQualityResult` scores |
| `EntryAnalysisInput` | Live metrics (EMA distance, persistence, breakdown, conflict, …) |
| `DailySwingOpportunity` | Extended with entry fields + `finalRankScore` |
| `DailySymbolIntelligenceEngine` | Wires entry engine per symbol |
| `DailySwingScannerService` | Sort/filter by `finalRankScore`; excludes `AVOID` long / non-actionable puts |

### Scoring (227D)
`finalRankScore` = 40% trend quality + 40% entry quality + 20% risk quality (0–100 each).

### Ranking (227E)
Longs and shorts sorted by `finalRankScore` descending (then grade).

## APIs
Unchanged paths; JSON adds:

- `longEntryState`, `putEntryState`
- `trendQualityScore`, `entryQualityScore`, `riskQualityScore`, `finalRankScore`
- `distanceFromEma20Pct`, `distanceFromEma50Pct`, `riskLevel`, `expectedReturnPct`

## Mobile (`pk-live-trader-mobile`)
- Entry chip under grade on collapsed card
- Expand for entry quality, EMA distances, risk, expected hold/return

## Verify

```bash
mvn -q test -Dtest=EntryIntelligenceEngineTest
curl -s 'http://localhost:8180/api/swing/longs?limit=3' | jq '.opportunities[] | {symbol, dailyRegime, dailyLongGrade, longEntryState, entryQualityScore, finalRankScore}'
```

## Next
- Phase 228 — Swing Portfolio Builder
- Phase 229 — Swing Paper Trading
