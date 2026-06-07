# Phase 239 — Paper Orders Only + Manual Exit Controls

## Policy

- `paper-execution.simulated-fills-only=false` (evolution profile default)
- Open positions filtered to `executionSource=IBKR_PAPER` (no simulated fills in active list)
- Auto execution blocked when simulation mode is active
- Manual exit cooldown: `paper-execution.manual-exit-cooldown-minutes=30` (default)

## Position lifecycle

```
Scanner → Paper Order → IBKR Ack → Submitted → Filled → Position
```

Simulated fill path is rejected when IBKR-paper-only policy is active.

## APIs

| Method | Path | Body |
|--------|------|------|
| POST | `/api/positions/{id}/exit-market` | — |
| POST | `/api/positions/{id}/exit-limit` | `{ "limitPrice": 123.45 }` |
| POST | `/api/positions/{id}/exit-cancel` | — |

IBKR: SELL, qty = position size, MKT or LMT.

## Mobile

- **Monitor**: Execution mode banner (IBKR PAPER vs red SIMULATION)
- **Positions**: tap card → detail with EXIT MARKET / EXIT LIMIT, open exit orders + cancel
- **Telegram**: exit submitted + position closed alerts

## Deploy

1. Rebuild evolution JAR (`mvn package -Pevolution` or project convention)
2. Rebuild iOS: `./install-ios-release.sh`
3. Ensure TWS/Gateway paper session is sole live client (avoid 10197)
