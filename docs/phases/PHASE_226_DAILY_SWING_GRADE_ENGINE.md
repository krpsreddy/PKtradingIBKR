# Phase 226 — Daily Swing Grade Engine + Symbol Intelligence

## Delivered

### 226A — Swing Grade Engine
- `SwingGradeInputs` — WR, avg return, RS, persistence, EMA50/200 slope, volume expansion, maturity, bearish conflict, regime family
- Grades: `SWING_A_PLUS` (A+), `SWING_A`, `SWING_B`, `AVOID`
- Bearish PUT grades: `PUT_A_PLUS`, `PUT_A`, `PUT_B`
- **PARABOLIC** always → `AVOID` with collapse note (WR ~8%, avg return ~-49%)

### 226B — DailySymbolIntelligenceService
- Per-symbol regime, grade, score, historical WR/hold/return, live metrics, **why this grade** gates

### 226C — Daily Explainability
- Explainable regime rows expand to: structural summary, exact triggers, confidence, failure conditions, historical outcome
- Symbol lookup on Daily Explainable Regimes tab

### 226D–226F — APIs (mobile prep)
| Endpoint | Description |
|----------|-------------|
| `GET /api/swing/intelligence/symbol/{symbol}` | Full symbol intelligence |
| `GET /api/swing/intelligence/top-bullish` | Ranked long candidates (A+/A/B) |
| `GET /api/swing/intelligence/top-bearish` | Ranked PUT candidates |
| `GET /api/swing/intelligence/grade/{symbol}` | Grade + gates |
| `GET /api/swing/intelligence/explain/{symbol}` | Legacy explain DTO |

## Deploy
Restart backend after JAR rebuild. Frontend-only: copy `browser/` dist.

## Verify
```bash
curl -s http://localhost:8180/api/swing/intelligence/symbol/NVDA | jq .
curl -s http://localhost:8180/api/swing/intelligence/top-bullish?limit=10 | jq .
```
