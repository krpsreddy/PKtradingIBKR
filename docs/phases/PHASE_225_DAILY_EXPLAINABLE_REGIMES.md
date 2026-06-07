# Phase 225 — Daily Explainable Regimes + Swing Intelligence

## Delivered

### 225A — Daily Explainable Regimes
- Tab: **Daily Explainable Regimes** in Autonomous Discovery Lab
- API: `GET /api/discovery/daily-intelligence/explainable?days=252&direction=bullish|bearish`
- Per cluster: samples, win rate, avg hold, avg return, **exact engineering gates** (RS, EMA slopes, persistence, pullback, volume, distribution, etc.)

### 225B — Daily Bullish Intelligence
- Tab: **Daily Bullish Intelligence**
- API: `GET /api/discovery/daily-intelligence/bullish?days=252`
- Regimes: EARLY_TREND, HEALTHY_CONTINUATION, PULLBACK_CONTINUATION, SECOND_LEG, PARABOLIC, EXTENDED (+ SWING_BREAKOUT via classifier)

### 225C — Daily Bearish Intelligence
- Expanded `DailySwingRegime`: ROLL_OVER, CLIMAX_TOP, LATE_STAGE_FAILURE
- `DailyBearishSubRegimeClassifier` re-balances FAILED_TREND-dominated mining
- API: `GET /api/discovery/daily-intelligence/bearish?days=252`

### 225D — Swing Grade Engine
- `SwingGradeEngine`: SWING_A_PLUS, SWING_A, SWING_B, AVOID
- Evidence-based thresholds (WR, RS, persistence, bearish conflict)

### 225E — Discovery quality
- Shared `DailyDiscoverySampleMiner` with multi-dimensional bearish refinement
- `DailyBulkDiscoveryService` uses same miner (aligned counts)

### Mobile APIs (no scanner UI)
- `GET /api/swing/intelligence/top-bullish`
- `GET /api/swing/intelligence/top-bearish`
- `GET /api/swing/intelligence/explain/{symbol}`
- `GET /api/swing/intelligence/grade/{symbol}`

## Deploy
- **Backend**: rebuild JAR and restart when Java changes
- **Frontend**: `frontend/dist/trading-dashboard/browser/` for lab tabs only

## Verify
1. Open Discovery Lab → Daily Explainable Regimes → Refresh (252d)
2. Daily Bearish Intelligence → confirm multiple families (not only FAILED_TREND)
3. `curl http://localhost:8180/api/swing/intelligence/grade/AAPL`
