# Phase 237.2 — Penalty Legitimacy Audit

## Problem

Phase 237.1 showed nearly every symbol receiving the same stack:

- PM = -20 (WEAK_DRIFT)
- RVOL = -15 (RVOL &lt; 1.5, often 0.0x when IBKR offline)
- Support = -10 (WARNING)

Total **-45** → raw bullish ~95, effective ~50, bearish ~94 → **EARLY_WEAKNESS** wins everywhere.

Unclear whether penalties are **legitimately earned** per symbol or **regime-wide suppression**.

## Solution

Each scan tick now stores **observed value vs threshold** for every applied penalty, plus session aggregates for pattern frequency and regime-wide flags.

### Per-penalty fields (`PenaltyLegitimacyDetail`)

| Field | Example (RVOL) |
|-------|----------------|
| penaltyName | RVOL |
| penaltyValue | 15 |
| triggerCondition | Relative volume below minimum threshold |
| observedValue | 0.80 |
| threshold | >= 1.5 required |
| valid | true |

### Thresholds (centralized in `PenaltyLegitimacyRules`)

| Penalty | Trigger | Amount |
|---------|---------|--------|
| PM | WEAK_DRIFT, FAILED_GAP, etc. | 15–25 |
| RVOL | observed &lt; **1.5** | 15 |
| Support | suppression = **WARNING** | 10 |
| Integrity | &lt; 50 / &lt; 60 | 10 / 5 |
| Other | deterioration != HEALTHY | 5 |

## API

### `GET /api/scanner/penalty-legitimacy`

```json
{
  "universeSize": 147,
  "symbols": [{
    "symbol": "MRVL",
    "pmPenalty": 20,
    "pmReason": "Premarket State=WEAK_DRIFT, Score=43, ...",
    "rvolPenalty": 15,
    "actualRvol": 0.0,
    "requiredRvol": 1.5,
    "supportPenalty": 10,
    "supportReason": "Long suppression=WARNING, ...",
    "totalPenalty": 45,
    "penaltyPattern": "PM20+RVOL15+SUP10",
    "penalties": [ ... ]
  }],
  "penaltyPatternFrequency": [
    { "pattern": "PM20+RVOL15+SUP10", "count": 123, "percent": 83.7 }
  ],
  "suspiciousFlags": [
    { "pattern": "PM20+RVOL15+SUP10", "count": 123, "percent": 83.7,
      "message": "FLAG: pattern ... applied to 84% of universe — possible regime-wide suppression" }
  ]
}
```

### Regime-wide FLAG

Emitted when a **penalty pattern** appears on **&gt; 50%** of the scanned universe (latest tick per symbol).

## Interpretation

| Question | How to answer |
|----------|----------------|
| Are penalties legitimately earned? | Check `penalties[].valid` and `observedValue` vs `threshold` per symbol |
| Are thresholds too strict? | If RVOL=0.0x for most symbols, IBKR/data issue — not symbol-specific weakness |
| Market-wide suppression? | `suspiciousFlags` + high % on `PM20+RVOL15+SUP10` |

## Verify

```bash
curl -s http://localhost:8180/api/scanner/penalty-legitimacy | jq '.suspiciousFlags, .penaltyPatternFrequency[0:3]'
curl -s http://localhost:8180/api/scanner/penalty-legitimacy | jq '.symbols[] | select(.symbol=="MRVL")'
```

Requires scanning enabled; in-memory until Phase 238 persistence.
