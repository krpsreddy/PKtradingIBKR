# Phase 224 — Daily Autonomous Discovery

Mines **1Y daily candles** for regime structures parallel to 5m historical bulk discovery.

## API

| Method | Path |
|--------|------|
| GET | `/api/discovery/daily-bulk/bullish?days=252` |
| GET | `/api/discovery/daily-bulk/bearish?days=252` |
| POST | `/api/discovery/daily-bulk/refresh?days=252&direction=bullish\|bearish` |

## Discovers

- Bullish / bearish regime clusters with **explainable conditions**
- Regime families (trend continuation, pullback, breakout, failed trend, distribution)
- Failure clusters, RS leaders, sector DNA, trend maturity
- Historical win rate / avg hold (~18d forward return proxy)

## Frontend

Autonomous Discovery Lab tabs: **Daily Discovery** · **Daily Bearish** (separate from 5m tabs).

## Package

`com.tradingbot.swing.discovery`
