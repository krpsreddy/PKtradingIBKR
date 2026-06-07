# Phase 234 — Order Lifecycle Visibility

## Goal

Every open position answers: simulated vs IBKR paper/live, order status, broker ids, fill vs limit, and why IBKR may show no order.

## API fields (positions + dashboard)

| Field | Values / notes |
|-------|----------------|
| `executionSource` | `SIMULATED`, `IBKR_PAPER`, `IBKR_LIVE` |
| `orderStatus` | `NEW`, `SUBMITTED`, `PENDING`, `PARTIAL_FILL`, `FILLED`, `CANCELLED`, `REJECTED` |
| `brokerOrderId` | IBKR order id or null → UI shows N/A |
| `brokerPermId` | IBKR perm id when filled via gateway |
| `submittedTime` / `filledTime` | Instants |
| `fillPrice` / `limitPrice` | From fill and `limitEntryPrice` |

Mapped by `PositionLifecycleMapper`; enriched in `ActivePositionViewService`.

## Execution readiness

`ExecutionReadinessSnapshot.simulatedFillsOnly` drives Monitor banner:

- **true** → `PAPER SIMULATION MODE` (no IBKR orders)
- **false** → `IBKR PAPER EXECUTION MODE`

## Audit endpoint

`GET /api/execution/position-audit/{symbol}`

Returns active/recent position audit for symbol (404 if none).

## AAPL @ 324.27 with no IBKR order

When `simulatedFill=true` and `orderType=SIM_LIMIT`:

- `executionSource=SIMULATED`
- `orderStatus=FILLED`
- `brokerOrderId` null → **N/A** in UI

## Verify

```bash
mvn -q test -Dtest=PositionLifecycleMapperTest,ActivePositionViewServiceTest
curl -s http://localhost:8180/api/paper-execution/active | jq '.[0] | {executionSource,orderStatus,brokerOrderId}'
curl -s http://localhost:8180/api/execution/position-audit/AAPL | jq .
```
