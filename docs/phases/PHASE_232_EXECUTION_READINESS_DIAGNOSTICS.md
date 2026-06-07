# Phase 232 — Execution Readiness Diagnostics

## Problem

Runtime logs showed paper research enabled, but mobile Monitor only displayed system ops — users could not see **why** auto paper did not fire.

## Solution

### Backend

- `ExecutionReadinessService` — evaluates every gate on the auto-paper path (mirrors `LiveTraderAutoExecutionHook`).
- `ExecutionBlockingReason` — stable blocker codes for UI.
- `GET /api/live-trader/execution-readiness` — on-demand snapshot.
- Mobile dashboard publisher includes `executionReadiness` every 5s (no extra scan).

### Snapshot fields

| Field | Description |
|-------|-------------|
| `ready` | System clear + orchestration selected a `READY_TO_EXECUTE` symbol |
| `paperEnabled` | Research + auto-paper profile + `PAPER_RESEARCH` mode |
| `liveEnabled` | Live execution profile flag |
| `qualifiedOpportunityCount` | Ranked symbols passing auto gates |
| `blockingReasons` | Enum names (e.g. `NO_QUALIFIED_OPPORTUNITY`) |
| `passedChecks` | Human-readable passed gates |
| `qualifiedOpportunities` | Top rows with `executionState` |
| `lastEvaluationTime` / `nextEvaluationTime` | Eval window (5s) |

### Mobile

- Monitor → **PAPER EXECUTION STATUS** card: `READY` / `BLOCKED`, reasons, qualified symbols.

## Verify

```bash
curl -s http://localhost:8180/api/live-trader/execution-readiness | python3 -m json.tool
```

Open mobile Monitor tab; card should update with dashboard poll.
