# Phase 237.1 — Penalty Impact Audit

## Problem

Regime audits showed raw bullish scores of 95–100, but after penalties effective bullish dropped to 50–80 while bearish stayed ~94 — so **EARLY_WEAKNESS** won on most symbols. Unclear whether the bullish score was wrong or penalties were over-suppressing valid setups.

## Solution

Every scan cycle now stores explicit **penalty diagnostics** alongside Phase 237 regime audit data.

### Per-cycle fields

| Field | Description |
|-------|-------------|
| `rawBullishScore` | Top bullish candidate before penalties |
| `effectiveBullishScore` | After all penalties |
| `totalPenalty` | Sum of breakdown |
| `penaltyBreakdown` | pm, rvol, support, integrity, other |

### Penalty rules (current)

| Penalty | Amount | Condition |
|---------|--------|-----------|
| PM | 15–25 | `WEAK_DRIFT`, failed gap, distribution, etc. |
| RVOL | 15 | RVOL < 1.5 |
| Support | 10 | Long suppression `WARNING` |
| Integrity | 5–10 | Trigger integrity < 60 |
| Other | 5 | Bullish deterioration active |

## APIs

### `GET /api/scanner/penalty-impact`

Returns:
- `symbols[]` — latest per symbol: raw/effective/bearish/totalPenalty/breakdown/winner
- `topPenaltiesToday[]` — aggregate count + avg deduction (ET session day)
- `falseNegativeCount` — ticks today matching false-negative rule

### `GET /api/scanner/false-negatives`

Symbols where **latest** tick has:
- `rawBullish >= 90`
- `effectiveBullish <= 60`

Sorted by `totalPenalty` descending.

## Example

```bash
curl -s http://localhost:8180/api/scanner/penalty-impact | jq '.symbols[] | select(.symbol=="MRVL")'
curl -s http://localhost:8180/api/scanner/false-negatives | jq .
```

## Interpretation

| Observation | Likely cause |
|-------------|--------------|
| High raw, low effective, high totalPenalty | **Penalties** suppressing valid bullish (check RVOL/PM) |
| Low raw and low effective | **Bullish score** genuinely weak |
| In `false-negatives` list | Strong compression signal penalized into bearish win |

## Verify

Requires scanning enabled; data is in-memory (resets on JVM restart).
