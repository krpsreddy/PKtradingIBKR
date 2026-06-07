# Phase 228 — Swing Outcome Validation Engine

Closed-loop tracking: every actionable swing recommendation is stored and measured against daily candles.

## Registry

Table `swing_prediction_registry` (JPA `ddl-auto=update`).

Captured on each `DailySwingScannerService.refresh()` for:

- `BUY_NOW`, `BUY_PULLBACK` (long)
- `PUT_NOW`, `WAIT_FOR_BOUNCE` (short)

One row per symbol / day / side / action (deduped).

## Validation

`SwingOutcomeValidationEngine` — scheduled daily (`swing.validation.cron`, default 6 PM ET).

Windows: 5 / 10 / 20 / 30 / 45 days. Metrics: return, MFE, MAE, target/stop hit, days held.

Status: `OPEN`, `SUCCESS`, `PARTIAL_SUCCESS`, `FAILURE`.

## APIs

| Endpoint | Purpose |
|----------|---------|
| `GET /api/swing/validation/summary?days=30` | Overall stats |
| `GET /api/swing/validation/regimes?days=90` | Per-regime |
| `GET /api/swing/validation/entry-grades` | Per entry grade |
| `GET /api/swing/validation/actions` | Per operational action |
| `GET /api/swing/validation/dashboard?days=30` | Mobile bundle |
| `GET /api/swing/validation/feedback` | Historical vs realized WR |

## Feedback (228H)

`SwingValidationFeedbackService` scales trend quality when realized WR lags historical by 15%+.

## Mobile

Swing tab: **SCANNER** (90d accuracy banner) + **VALIDATION** dashboard.

## Verify

```bash
mvn test -Dtest=SwingOutcomeValidationEngineTest,SwingPredictionCaptureServiceTest
curl -s 'http://localhost:8180/api/swing/validation/summary?days=30' | jq .
```

Restart backend after deploy.
