# Session Handoff — pktradingIBKR

> **Purpose:** Everything needed to continue in a fresh chat.  
> **Refresh:** Say **"prepare session handoff"** to update this file. Nightly Grok handoff is 9:00 PM or 9:30 PM America/Toronto.  
> **Long-term memory:** [`PROJECT_MEMORY.md`](./PROJECT_MEMORY.md) is older than this file. Prefer this handoff for 5 Dec 2026.  
> **Research copy:** `F:\pk-research\knowledge\SESSION_HANDOFF_2026-12-05.md`

**Handoff date:** 2026-12-05, about 12:20 PM America/Toronto  
**Previous handoff:** 2026-05-25, phase 169. That phase is not the current production state.

No passwords or tokens belong in this file.

---

## Production right now

Windows laptop. PID 8996. Port 8180. Directory `F:\pk-windows-production`.

Started 12:06 PM America/Toronto on 5 Dec 2026.

JAR SHA-256 `76FFC10E72B9A00098D5B867738AC256DA292F65DD8126ECA0AB4884DFD860CC`.

Backup of the previous JAR: `C:\Users\Purushotham\intraday_recovery_backfill\deploy_backup_20261205_scanner\`, SHA-256 `3C41C29B49928EDBB9A52DCB322DF203FD1A89C42E2A9773E8D43C02844076CC`.

Process flags that must stay: `MANUAL_ASSIST`, auto-paper false, live execution false, paper research false, IBKR host `127.0.0.1`, every IBKR port `1`. Do not use `run-production.ps1` or `run-backend-jar.ps1` for a restart.

`GET /api/scanner/contract` returns ranking `dominance-v1` version `1.0.0` and contract `ranked-opportunity-v1`.

This deploy is scanner correctness. It is not a claim that the scanner is profitable.

---

## Code that is current

| Work | Where | Commit |
|---|---|---|
| Regime v3, ranking correctness, null-safe RVOL, versioned ranking and patterns | Local git `C:\Users\Purushotham\intraday_recovery_backfill\ws2_regime_v3`, branch `scanner-ranking-correctness` | `e407448` |
| Flutter score price versus quote | This repo, branch `agent-d-flutter-data-ux` | `f105f80` plus the `rvolStatus` parse committed with this handoff |
| Mac checkout | `~/IdeaProjects/pktradingIBKR` on Purushotham's MacBook Air, worker `07de9b78-b2de-5ed5-9c85-7d1215014b9f` | Pull this branch from GitHub before an iPhone simulator run |

The scanner git at `ws2_regime_v3` does not share history with this GitHub repo. Do not merge `scanner-ranking-correctness` into `main` as a normal branch merge.

`F:\pktradingIBKR` stays on `phase-181-paper-execution-research`. Do not switch it.

---

## Scanner behavior now

Dominance formula, unchanged:

`conviction + max(0, velocity)*2 + expansion/4 + persistence/5 + rvolBoost`

Boost is 12 when RVOL is at least 2.5, 6 when at least 1.5, and 0 otherwise. Null RVOL adds no bonus. A measured 0 stays 0.

Sort is higher dominance, then higher conviction, then symbol A–Z.

Same-time RVOL uses the cumulative volume of completed 5-minute slots versus the same cumulative on earlier NYSE sessions. Missing data stays null. Statuses include OK, NO_SESSION, MISSING_INTERVALS, and INSUFFICIENT_HISTORY.

Price: `LIVE_TICK` only for a fresh tick. `LAST_COMPLETED_BAR` is never labeled live. Official close remains the bar that opens five minutes before the calendar close.

Ranked JSON adds `rankingAlgorithmId` and `contractVersion`. Clients that ignore unknown fields stay compatible.

---

## Live check, 12:13 PM America/Toronto

Market closed. Tier-1 cards were `LAST_COMPLETED_BAR`, freshness `STALE`, price time `2026-12-04T15:55:00-05:00`. Score price and quote price matched. Quotes were stale. ELF, ORCL, and NOW had a missing RVOL label on the 40-name snapshot and were not in the top cards.

---

## Flutter

Windows cannot build the iPhone simulator. Tests under `pk-live-trader-mobile/test` have not been run. `rvolStatus` is parsed and preserved. Provenance still decides missing RVOL from `rvolLabel` first, then numeric `rvol`. It does not read `rvolStatus`. A measured 0.0 with no label is treated as missing.

---

## Explicitly not in production

Option C and its migration. Historical recovery. Profitability, discrimination, corrected-input replay, and tie-economics. Ranking weight changes. Unverified Flutter. Automatic execution.

Tie economics, research only: ties showed no demonstrated material impact. Do not retune weights from that file.

---

## Next

1. Push this branch and pull it on the MacBook Air.
2. Run the Flutter tests and the app in an iPhone simulator. Point it at the Windows backend on port 8180. Do not start a second backend with execution enabled.
3. Leave execution manual and IBKR disconnected.

---

## Cursor instructions

When starting a fresh chat, read this file before `PROJECT_MEMORY.md`.

When the user says **"prepare session handoff"**, or at the nightly 9:00 PM or 9:30 PM America/Toronto handoff, replace the production, commit, and next sections with what is actually running. Do not copy passwords into this file.
