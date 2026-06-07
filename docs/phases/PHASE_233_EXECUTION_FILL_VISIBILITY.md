# Phase 233 — Execution Fill Visibility + Telegram Entry Alerts

## Problems addressed

1. Positions showed limit/plan entry without current price or PnL.
2. No one-time Telegram when a paper/live position opens.
3. Entry price could reflect signal/limit rather than simulated or IBKR fill.

## Entry price audit

| Path | `entryPrice` after open | Display (API) |
|------|-------------------------|---------------|
| Simulated intelligence (`PaperExecutionIntelligenceCoordinator`) | `fill.avgFillPrice()` | `ActivePositionViewService` prefers fill |
| IBKR fill (`PaperExecutionMetricsService.onOrderFilled`) | `avgFillPrice` | Same |
| Pre-submit probe (`PaperExecutionResearchService.submitProbe`) | Request/plan until fill | Not shown as open until OPEN |

`limitEntryPrice` retains the planned limit; `entryPriceSource` is `FILL` or `LIMIT`.

## Backend

- **`ActivePositionViewService`** — enriches open positions: `currentPrice`, `unrealizedPnL`, `unrealizedPnLPercent`, `daysOpen`, `entryTimestamp`, `entryPriceSource`, `limitEntryPrice`.
- **`ExecutionEntryAlertService`** — Telegram on first OPEN with fill; `telegram_entry_alert_sent` on `PaperExecutionRecord`.
- **`MobileDashboardPublisher`** — enriched `activePositions` + `currentPositionSlot` (slot occupancy + telegram sent flag).
- **`GET /api/paper-execution/active`** and **`/monitor`** — enriched DTOs.

## Mobile

- **Positions** — `PositionCard`: Entry, Current, PnL $, PnL %, Days open.
- **Monitor** — `CurrentPositionSlotCard` under execution readiness.

## Telegram format

- Paper: `🟢 PAPER ENTRY`
- Live: `🚨 LIVE ENTRY`

Requires runtime **Telegram enabled**. No resend when `telegramEntryAlertSent=true`.

## Verify

```bash
mvn -q test -Dtest=ActivePositionViewServiceTest,ExecutionEntryAlertServiceTest
curl -s http://localhost:8180/api/mobile/dashboard | jq '.activePositions[0], .currentPositionSlot'
curl -s http://localhost:8180/api/paper-execution/active | jq '.[0]'
```
