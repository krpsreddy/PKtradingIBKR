# Phase 230 — Swing UX Restructure

## Goal

Separate three workflows that were crowded into one tab:

1. **Opportunity discovery** — what to buy/sell
2. **Portfolio construction** — how to allocate capital
3. **Model diagnostics** — is the model working?

## Mobile changes

### Swing tab (230.1)

- Sub-tabs: **BEST** | **LONGS** | **SHORTS** | **PORTFOLIO**
- **BEST**: top 10 A+/A actionable longs + shorts (morning decisions)
- **LONGS** / **SHORTS**: collapsible sections with counts; WAIT/LATE collapsed by default
- **PORTFOLIO**: unchanged model portfolio builder

### Swing tab (230.0)

- Sub-tabs: **OPPORTUNITIES** | **PORTFOLIO** (replaces SCANNER | VALIDATION | PORTFOLIO)
- Compact **SWING RUNTIME** banner: symbols analyzed, history coverage %, last refresh, 90d accuracy
- **OPPORTUNITIES**: single scroll — Today's Best Entries, BUY NOW / BUY PULLBACK / WAIT, SHORT IDEAS (PUT NOW, WAIT FOR BOUNCE)
- Trading-focused cards: symbol, entry/trend grades, move, hold, historical WR, regime (no Q-scores on list)
- **PORTFOLIO**: model portfolio builder only (risk, cash, sector exposure, weights, rebuild)

### Monitor tab

- **AI ACCURACY** section embeds swing validation dashboard
- 30d / 90d WR, BUY NOW / PUT NOW, entry grade and regime breakdowns

## Files

| Area | Path |
|------|------|
| Swing shell | `pk-live-trader-mobile/lib/features/swing/swing_screen.dart` |
| Runtime banner | `pk-live-trader-mobile/lib/widgets/swing_runtime_banner.dart` |
| Validation (Monitor) | `pk-live-trader-mobile/lib/features/swing/swing_validation_screen.dart` |
| Monitor | `pk-live-trader-mobile/lib/features/monitor/monitor_screen.dart` |
| Cards | `pk-live-trader-mobile/lib/widgets/swing_opportunity_card.dart` |
| Groups | `pk-live-trader-mobile/lib/features/swing/swing_action_groups.dart` |

## Verify

1. Restart app (full restart after nav changes)
2. Swing → Opportunities: long + short sections without Validation tab
3. Swing → Portfolio: allocations + Rebuild
4. Monitor → AI ACCURACY: validation stats load on scroll
