# PKJ-025 reconciliation fixes (GB-60) — report for review

Worktree `F:\pk-pkj025-fixes`, branch `fix/pkj025-reconciliation` from 3a5c655. Not committed, pushed or deployed. No IBKR orders.
Candidate jar: `F:\pk-pkj025-fixes\target\pktradingIBKR-1.0.0-SNAPSHOT.jar` (not deployed). Diff: `fixes\fixes.diff`.
Note: :8180 is now PID 8384 (not 1576). GB-60 did not stop or restart it.

## Code changes (10 files, +618 / -7)
| File | Change |
|---|---|
| Pkj025DailyService | fillBuy marks a new position at its fill price (entry-time info only). New per-session benchmark record + blocked-setup record (observability only). benchmarkHistory / blockedSetups read methods. |
| StrategyBenchmarkSession(+Repository), StrategyBlockedSetup(+Repository) | New tables strategy_benchmark_session, strategy_blocked_setup (ddl-auto update; additive). |
| StrategyController, Pkj025Dtos | GET /api/strategies/PKJ-025/benchmark-history and /blocked-setups (read-only; 400 for other ids). |
| Pkj025ReconciliationFixesTest (3), StrategyControllerBenchmarkTest (1) | New tests. Pkj025DailyServiceIntegrationTest: constructor args only. |
Unchanged: SPY filter, entry/exit, costs (0.04% + $0.02/sh), 10 positions, 10% sizing.

## DB changes (public.daily_candle, 753 rows)
| Symbol | Split | Rows | Example |
|---|---|---|---|
| CRWD | 4:1 | 251 (2025-05-30..2026-05-29) | 05-29 close 731.00 -> 182.75; vol 2,599,542 -> 10,398,168 |
| KLAC | 10:1 | 251 | 05-29 close -> 192.171 |
| MNST | 2:1 | 251 | 05-29 close -> 44.04 |
- Backup: table gb60_backup.daily_candle_split + `fixes\db\backup_public_daily_candle_split.csv` (sha256 0b7201b0...).
- Scripts: `fixes\db\backup.sql, apply.sql, rollback.sql, verify.sql` (apply/rollback commit only if exactly 753 rows change).
- Dry run on test schema: apply 753; re-apply 0; rollback restored checksum 32642afa...; re-apply -> e4adbb09... (= live table now).
- Split scan after fix: no unadjusted splits. Ambiguous, not fixed: HON (DB = 0.9535 x yfinance, spin-off adjustment), CBRS 1 day 0.5%.
- Cause: pre-split rows were hydrated 2026-05-29 and never back-adjusted. Re-run the scan after future hydrations.

## Verification (isolated instance :8190, schema pkj025_fixtest, IBKR ports blocked, no local config; public strategy_* untouched)
| Check | Result |
|---|---|
| New code, data before fix | 136 trades, $4,756.32, PF 1.145; = independent reference 136/136, 0 qty diffs |
| vs old sim | same 136 trades; 17 qty diffs (1-2 sh), +$37.72 (sizing fix only) |
| New code, data after fix | 138 trades, $7,373.34, PF 1.221; = reference exactly; same set as yfinance (-$114 open-price diffs) |
| 136 -> 138 | +4 CRWD trades (+$1,303.24), CSCO/DDOG/INTC shifted; AMD 08-25, ASTS 06-08 drop out |
| Sizing proof | 06-02 qty = floor(10000/price) for all buys (RKLB 79, not 80). Old line restored -> test fails "expected 199 but was 219" |
| Blocked setups persisted | 131 session rows (102 pass / 29 fail); 83 blocked setups after fix (77 before) |
| Filter still blocks | last pass 2026-10-23; fail every session 10-26..12-07; 12-07 SMA50 752.89 vs 760.18, TEAM blocked, 0 entries |
| Restart | signals 344 / orders 276 / positions 138 unchanged; no duplicates |
| Intraday | switch back OK; runtime, intraday dashboard, system status, daily health = 200 |
| Tests | targeted 28/28; full H2 suite 376 run, only the 3 known swing.daily.trend failures |

## Needs PK
1. HON adjustment decision. 2. Universe choice (see UNIVERSE_PROPOSAL.md) and hydration approval. 3. Keep/drop test schema pkj025_fixtest (keep gb60_backup for rollback). 4. Commit/deploy approval.
