# Phase 227.2 — Separate Trend Grade from Entry Grade

## Problem

High **entry** quality (e.g. NVDA BUY NOW, Entry Q 100) with moderate **trend** grade (B) ranked at the top, but the UI showed a single grade — users asked why a B stock beat A+ trends.

## Solution

| Concept | Field | Meaning |
|---------|--------|---------|
| Trend Grade | `dailyLongGrade` / `dailyShortGrade` | Historical regime quality (unchanged) |
| Entry Grade | `longEntryGrade` / `putEntryGrade` | Today's setup quality |

### Entry grade rules (longs)

- **ENTRY_A_PLUS**: Entry Q ≥ 90, BUY_NOW, EMA20 ≤ 4%, risk LOW/MEDIUM
- **ENTRY_A**: Entry Q ≥ 80, BUY_NOW or BUY_PULLBACK
- **ENTRY_B**: Entry Q ≥ 70
- **ENTRY_C**: Entry Q ≥ 55
- **ENTRY_D**: else

### Ranking

Within each operational bucket: **Entry Grade** → **Final Rank** (40% entry / 40% trend / 20% risk).

### Mobile

Cards: `Trend: B` · `Entry: A+`. Section headers show opportunity count and A+/A/B entry breakdown.

## Verify

```bash
mvn test -Dtest=EntryGradeEngineTest,OperationalRankingTest
curl -s 'http://localhost:8180/api/swing/longs?limit=3' | jq '.[0] | {symbol, dailyLongGrade, longEntryGrade, longEntryState, finalRankScore}'
```

Restart backend after deploy: `./start-evolution.sh`
