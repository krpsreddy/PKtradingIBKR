# Phase 241 — Trading Readiness Center

Single operational answer for autonomous paper trading.

## API

```bash
curl -s http://localhost:8180/api/system/trading-readiness | jq .
```

`tradingReady` is true only when:

- IBKR connected, ready, and verified streams active
- Scanner running (enabled + fresh cache)
- Data integrity `LIVE` and execution allowed
- IBKR paper execution enabled
- At least one qualified opportunity

`blockingReasons` lists all detected blockers (including market closed, position limit, auto-exec off).

## Telegram

`TradingReadinessAlertService` sends on readiness transitions every 5s poll.

## Mobile

Monitor screen top card: **TRADING READINESS** (polls `/api/system/trading-readiness`).
