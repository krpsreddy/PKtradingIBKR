# Phase 238 — Intraday False Negative Validation

## Goal

Measure whether scanner **bullish rejections** (strong raw bullish, bearish regime selected) actually missed profitable moves.

## Capture rule

Every scan cycle where:

- `rawBullishScore >= 90`
- `selectedRegime != bullishLeader` (e.g. `COMPRESSION_BREAKOUT` rejected for `EARLY_WEAKNESS`)

Stored: symbol, timestamp, leaders, scores, penalties, effective bullish, capture price.

## Forward validation

Scheduler updates every 60s:

| Horizon | Metric |
|---------|--------|
| 30m | `forwardReturn30m` |
| 60m | `forwardReturn60m` |
| 120m | `forwardReturn120m` + classification |

Tracks `highWaterMark` / `maxMovePct` from capture price through 120m.

## Classification (`maxMovePct`)

| Move | Class |
|------|-------|
| &lt; 2% | `CORRECT_REJECTION` |
| 2–5% | `NEUTRAL` |
| &gt; 5% | `FALSE_NEGATIVE` |
| &gt; 10% | `SEVERE_FALSE_NEGATIVE` |

## API

`GET /api/scanner/false-negative-outcomes?limit=50`

Returns week-to-date captures, counts, `topPenaltyPatterns` (which penalty stacks correlate with false negatives).

```bash
curl -s http://localhost:8180/api/scanner/false-negative-outcomes | jq '.outcomes[0:5], .topPenaltyPatterns'
```

## Mobile

Monitor → **TOP FALSE NEGATIVES THIS WEEK**

## Requirements

- Scanner enabled (regime audit ticks)
- Live prices via IBKR for forward measurement
- **2 hours** after capture for finalized classification
