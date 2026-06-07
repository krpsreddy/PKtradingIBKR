# Phase 225 — Swing Scanner

On-demand swing opportunity scanner — **no 2s polling**.

## API

| Method | Path |
|--------|------|
| GET | `/api/swing/scanner` |
| POST | `/api/swing/scanner/refresh` |

## Ranking inputs

Trend score · daily regime · relative strength · discovery confidence · sector strength · bearish trend score

## Grades

`A+` · `A` · `B` · `WATCH` · `AVOID`

## Schedule

`swing.daily.scanner-cron` — default **06:30 ET** (after daily candle + trend refresh)

## Mobile

Bottom nav: **Scanner · Swing · Positions · Monitor** — Swing tab manual refresh only.

## Package

`com.tradingbot.swing.scanner`
