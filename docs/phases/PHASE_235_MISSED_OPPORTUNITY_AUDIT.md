# Phase 235 — Missed Opportunity Audit

## APIs

- `GET /api/scanner/audit/{symbol}` — full audit for one symbol
- `GET /api/scanner/missed-opportunities?limit=50` — top missed (valid regime, not Tier1)

## Stored per symbol (in-memory, latest scan + Tier1 pass)

`symbol`, `finalRank`, `scannerRank`, `scannerScore`, `entryScore`, `trendScore`, `riskScore`, `regime`, `lifecycle`, `dominance`, `persistence`, `rvol`, `integrity`, `streamVerified`, `rejectionReason(s)`, `opportunityStatus`

## Cutoffs

- **Top20** — scanner sort position ≤ 20 (mobile visibility band)
- **Tier1** — merged feed+scanner rank ≤ 8 (intraday hero list)

## Rejection reasons (examples)

- Ranked below Top20 / Tier1 cutoff
- RVOL &lt; 1.5
- Not stream verified
- Active slot occupied
- Extended lifecycle
- Long support warning
- Operational Action WAIT/WATCH (removed from BUY_NOW)

## Cycle telemetry

Each scanner refresh stores: `top20Selected`, `top20Rejected`, `rankChanges` (promotion/demotion vs prior cycle).

## Mobile

Monitor → **MISSED OPPORTUNITIES** section from `/api/mobile/dashboard` field `missedOpportunities`.

## Verify

```bash
curl -s http://localhost:8180/api/scanner/audit/MRVL | jq .
curl -s http://localhost:8180/api/scanner/audit/ADBE | jq .
curl -s http://localhost:8180/api/scanner/missed-opportunities | jq '.[0:5]'
```

Requires scanner running (`scanningEnabled=true`) for at least one refresh cycle.
