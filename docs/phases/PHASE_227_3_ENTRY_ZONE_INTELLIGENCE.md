# Phase 227.3 — Entry Zone Intelligence

Swing scanner adds **trade plans**: entry zones, stops, targets, expected move/hold, and risk/reward.

## Backend

| Component | Role |
|-----------|------|
| `ExpectedMoveEngine` | Regime + historical return + ATR → move range & hold |
| `EntryZoneEngine` | Long plans by `EntryState` (BUY_NOW, PULLBACK, WAIT, TAKE_PROFITS) |
| `PutEntryZoneEngine` | Put plans (PUT_NOW, WAIT_FOR_BOUNCE, LATE_SHORT) |
| `SwingTradePlan` | Nested on `DailySwingOpportunity` as `longTradePlan` / `putTradePlan` |

### API

- `GET /api/swing/trade-plan/{symbol}` → `SwingTradePlanResponse` (plan + grades + full opportunity)

## Mobile

- Collapsed card: **Expected Move**
- Expanded: trade plan fields (pullback first on WAIT)
- **TODAY'S BEST ENTRIES**: BUY_NOW + Entry A+, top 5, above action sections

## Verify

```bash
mvn test -Dtest=EntryZoneEngineTest
curl -s 'http://localhost:8180/api/swing/trade-plan/NVDA' | jq '{symbol, operationalAction, plan: .plan | {idealEntryRange, expectedMove, riskReward}}'
```

Restart: `./start-evolution.sh`
