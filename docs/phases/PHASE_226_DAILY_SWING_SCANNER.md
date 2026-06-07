# Phase 226 — Daily Swing Scanner (Actionable Symbol Intelligence)

## Goal
Move from historical regime research to **actionable symbol selection**: which symbols are in HEALTHY_CONTINUATION today, ranked for 2–6 week holds, and which are PUT candidates.

## Backend (`com.tradingbot.swing.scanner`)

| Component | Role |
|-----------|------|
| `DailySymbolIntelligenceEngine` | Per hydrated symbol: live regime + lifecycle + historical stats |
| `DailyLongGrade` / `DailyShortGrade` | A+ / A / B / C / AVOID · PUT A+ / PUT A / PUT B / WATCH |
| `DailyLongGradeEngine` | Regime-aware long grades (PARABOLIC → AVOID always) |
| `DailyShortGradeEngine` | Bearish family priority (ROLL_OVER → PUT A+, etc.) |
| `DailySwingRankingEngine` | Long/short normalized ranking scores |
| `DailySwingOpportunity` | Operational DTO per symbol |
| `DailySwingScannerService` | Cached ranked longs + shorts |

## APIs

```
GET  /api/swing/longs?limit=40
GET  /api/swing/shorts?limit=40
GET  /api/swing/intelligence/{symbol}
POST /api/swing/refresh
GET  /api/swing/scanner          (legacy snapshot)
```

## Mobile (`pk-live-trader-mobile`)

- Bottom nav: **Trader · Scanner · Swing · Positions · PnL · Monitor**
- **Swing** tab: LONG SWINGS + SHORT SWINGS cards with grade colors
- Pull-to-refresh → `POST /api/swing/refresh` + reload longs/shorts

## Deploy (Mac)

```bash
./start-evolution.sh
# Flutter: cd pk-live-trader-mobile && flutter run
```

## Verify

```bash
curl -s 'http://localhost:8180/api/swing/longs?limit=5' | jq '.opportunities[0]'
curl -s 'http://localhost:8180/api/swing/shorts?limit=5' | jq '.opportunities[0]'
curl -s http://localhost:8180/api/swing/intelligence/PLTR | jq .
```
