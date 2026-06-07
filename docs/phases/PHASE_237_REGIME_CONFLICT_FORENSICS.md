# Phase 237 — Regime Conflict Forensics

## Problem

MRVL/ADBE were scanned continuously but TradingView showed bullish regimes (COMPRESSION_BREAKOUT / CONFIRMING) while the backend selected **EARLY_WEAKNESS** with **AVOID** — contradictory outcomes with no per-cycle audit trail.

## Solution

Per-symbol **regime decision audit** on every live scanner tick (~2s), stored in-memory (240 cycles per symbol ≈ 8 minutes).

### Captured per cycle

| Group | Fields |
|-------|--------|
| Header | symbol, timestampMs, scanGeneration, scannerRank |
| Winner | finalRegime, winningEngine, winningScore |
| Bullish | compressionBreakoutScore, earlyExpansionScore, continuationScore, secondLegScore |
| Bearish | earlyWeaknessScore, failedTrendScore, distributionScore, rolloverScore |
| Premarket | pmState, pmScore, pmPenalty, gapPct |
| Ranking | conviction, dominance, persistence, rvol, integrity |
| Trace | selectedRegime, rejectedRegimes[], penaltyReasons[], summaryReason |

### APIs

- `GET /api/scanner/decision-audit/{symbol}` — latest detail + ET timeline
- `GET /api/scanner/regime-conflicts` — symbols where top bullish **and** top bearish scores > 70

### Mobile

- Tap any missed-opportunity card → **Regime Forensics** screen (timeline + score breakdown)
- Missed list shows up to **50** symbols (was 12)

## Key classes

| Class | Role |
|-------|------|
| `RegimeDecisionAuditEngine` | Scores candidates, applies PM/RVOL/suppression penalties |
| `RegimeDecisionAuditStore` | Ring buffer per symbol |
| `RegimeDecisionAuditService` | Record + query |
| `LiveScannerService` | Records after each `recordScanCycle` |

## Answering forensics questions

1. **Why EARLY_WEAKNESS?** — `trace.summaryReason` + bearish candidate scores vs effective bullish max
2. **Which bullish regime lost?** — `bullishLeader` + `rejectedRegimes` / bullish candidate block
3. **What penalty caused the loss?** — `trace.penaltyReasons` (PM Weak Drift, RVOL, long support)
4. **Did classification change later?** — `timeline[]` shows regime evolution (e.g. 09:30 EARLY_WEAKNESS → 09:45 COMPRESSION_BREAKOUT)

## Limitation

Audit is **in-memory** until restart. For historical 9:30 replay after JVM restart, persist to DB in a follow-up phase.

## Verify

```bash
# After scanning enabled + a few ticks:
curl -s http://localhost:8180/api/scanner/decision-audit/MRVL | jq .
curl -s http://localhost:8180/api/scanner/regime-conflicts | jq .
```
