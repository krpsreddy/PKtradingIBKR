# PK Trading Current Status and Roadmap

> **DRAFT for review — not committed.**
> Primary record = **Windows** (`F:\pk-research\`, `F:\pk-pkj025\`, `F:\pk-pine-research\`, `F:\pk-pkj025-evidence\`). Source codes (WJ, HO, R, PR, EV, KN ...) are defined in `SOURCE_INDEX.md` section 0. Storage and sync policy: `SYNC_GUIDE.md`.
> Scanner patterns RS1 and RS2 are **UNPROVEN** (earlier docs call them VALIDATED; see `PK_TRADING_CURRENT_STATUS_AND_ROADMAP.md` section 6).
> As of 2026-12-08 (ET). Built from the files listed in `SOURCE_INDEX.md`. Nothing here is a new test result.

## 1. Official status per strategy / module

| Item | Status | Evidence | Real-money results |
|---|---|---|---|
| PKJ-025 daily swing | SIMULATOR only; research FAIL on PIT S&P 100 | HO C2; PKJ-048 | None |
| SPY 200-day trend | RESEARCH; paper routine written | PR `tradingview\SPY200_PAPER_TRADING_SETUP.md` | None; no paper results found |
| MB2 | Promising on 300 stocks; FAIL on PIT S&P 100 | PKJ-046/047 | None |
| R1 / R2 / T1 / T2 | Passed Python holdouts; R1 edge = SPY filter; R2 fails PIT | PKJ-034..042 | None |
| Weekly reversal (PROPOSED PKJ-049) | REJECTED (V1 -11.65%, V2 -8.23% net, 1y) | `F:\pk-research\stage2_weekly_reversal_1y\out\results.json` | None |
| EAP (PROPOSED PKJ-050) | BLOCKED (15/30 dates known in advance) | `GATE_REPORT.md` | None |
| S1 (PROPOSED PKJ-054) | REJECTED (3y +22.77% vs SPY +62.49%) | `REPORT_S1_3Y.md` | None |
| S2 (PKJ-055) | REJECTED on 1y screen (-5.08%) | `F:\pk-research\stage2_swing_s1s2_1y\` | None |
| S3 / S4 (PKJ-056/057) | INSUFFICIENT SIGNALS (7 / 1) | `F:\pk-research\stage2_swing_signal_counts\REPORT.md` | None |
| S5, TOM, 12-1, low vol | BLOCKED / DROPPED / DEFERRED per chat | CHAT ONLY | None |
| Seasonality, overnight, insider (PKJ-059..061) | CANDIDATE; counting paused, folder empty | CV3 | None |
| Scanner v2 | Primary scanner; picks not better than random (+0.009R) | RR-011 | None |
| Intraday engine | IMPLEMENTED, paused; intraday research failed | HO C5 | None |
| IBKR execution | Implemented, OFF at startup, fail-closed; no live orders | HO E; 55dea45 | None |


### Update 2026-12-08 (late evening): new-edge batch C1/C2/C3 - CLOSED

| Item | Status 2026-12-08 | Evidence | Real-money results |
|---|---|---|---|
| C1 seasonality (PKJ-059) | REJECTED after 1y screen (net -3.88% vs SPY +9.52%, EW S&P 100 +13.61%) | `F:\pk-research\stage2_seasonality_c1_1y\REPORT_C1_1Y.md` | None |
| C2 overnight/daytime (PKJ-060) | REJECTED after 3y validation (net +30.09% vs SPY +67.34%, EW +66.58%; beat EW 2 of 25 rolling 12m windows); no 5y test | `F:\pk-research\stage2_overnight_c2_3y\REPORT_C2_3Y.md` | None |
| C3 insider clusters (PKJ-061) | NOT TESTED (59 S&P 100 events, too few; S&P 500 side check 266) | `F:\pk-research\stage1_new_edges_signal_counts_v2\REPORT.md` | None |

Batch closed. Lesson: making money is not an edge unless it beats holding the market (SPY and EW S&P 100) after costs and realistic execution; no rescue by tuning. Next focus: a genuinely independent stock-selection edge. Nothing approved for live trading.
## 2. Decisions (D1-D10; updated after PK's review 2026-12-08 22:30 ET)

| # | Decision |
|---|---|
| D1 | Commit uncommitted PKJ-042..048 journal and handoff (Windows)? |
| D2 | Canonical KB location: Mac `pktradingIBKR` main tree, `pk-pkj025` branch, or Windows (`F:\pk-pkj025`)? PK believes the main research lives on Windows, which is where the primary sources are |
| D3 | Accept PROPOSED PKJ-049..061 IDs? |
| D4 | Update stale index rows (PKJ-025, MB2, R1/R2)? |
| D5 | Relabel scanner RS1/RS2 from VALIDATED to unproven? |
| D6 | What to do with staging copies on the bot box (F-12)? |
| D7 | Resume paused 3-candidate signal count? |
| D8 | Old partial folders: keep untouched (default)? |
| D9 | Buy paid data (PIT membership, earnings dates)? |
| D10 | Keep "scanning after restart" fix item open (his current instruction)? |

## 3. Unfinished features and known issues

| Item | Source |
|---|---|
| 3 failing backend tests (`swing.daily.trend`) | HO G4 |
| TRA-12 Gateway / data-stream issues | `F:\pk-research\knowledge\04_open_issues` |
| `run-sim.ps1` not versioned | HO 0 |
| Flutter tests at da5e6b4 not re-run | HO G4 |
| Scanner app integration: draft plan only | `F:\pk-research\scanner\INTEGRATION_PLAN.md` |
| Java swing outcome validation (phase 228): NOT AVAILABLE | KN swing audit |
| PROJECT_MEMORY.md outdated (2026-05-25) | REPO docs |
| No Development History doc (G-1) | `00_AUDIT_AND_GAPS.md` |

## 4. Roadmap (proposal only, needs PK approval at each step)

```mermaid
flowchart TD
  A[Review this KB draft] --> B[Decide D1-D10]
  B --> C[Commit KB after approval]
  C --> D[Sync to Windows via git, SHA256 check]
  D --> E[Resume research only with<br/>frozen rules + data gate first]
  E --> F[Staged tests 1y -> 3y -> 5y<br/>approval at each stage]
```

Rules for any next study: pre-register, freeze rules with SHA256, PIT universe, realistic costs, SPY and equal-weight benchmarks, record failures.

**Answered so far:** PKJ-042..048 are preserved from Windows (D1: merge done in this draft; the commit itself still needs approval). PKJ-049..061 accepted only where evidence exists (D3, journal section 6). PKJ-025/MB2/R1/R2 updated with dated history (D4, journal section 7). RS1/RS2 relabelled UNPROVEN (D5). No paid data (D9). Storage policy hybrid (D2): Windows primary; repo `F:\pk-pkj025`, branch `feature/pkj025-daily-swing` (see `SYNC_GUIDE.md`). Still open: D6 (bot-box staging copies), D7 (three-candidate count is **in progress**, run separately in `F:\pk-research\stage1_new_edges_signal_counts\`), D8, D10 (restart bug stays OPEN).

## 4. Known failing backend tests (documented, NOT fixed)

Source: `F:\pk-pkj025\target\surefire-reports\` (run 2026-12-08 14:52 ET) and `F:\pk-pkj025\docs\PK_TRADING_HANDOFF.md` G4. They predate the PKJ-025 work. Full suite: 402 tests, 3 failing.

| Test | File | Error in report |
|---|---|---|
| `DailyTrendComputationEngineBenchmarkTest.load` (1 error) | `F:\pk-pkj025\src\test\java\com\tradingbot\swing\daily\trend\DailyTrendComputationEngineBenchmarkTest.java` line 34 | `NullPointerException` at `InputStreamReader.<init>`: the test resource stream is null (resource file not found on the classpath). Cause not confirmed |
| `DailyTrendPersistenceServicePartialTest.benchmarkUnavailable_doesNotWriteScoreOrRsRows` (error) | `...\DailyTrendPersistenceServicePartialTest.java` line 55 | `NullPointerException: Cannot invoke "java.util.List.stream()" because the return value of "java.util.Map.get(Object)" is null` at `DailyTrendComputationEngineBenchmarkTest.stock` line 55. Probably the same missing resource; not confirmed |
| `DailyTrendPersistenceServicePartialTest.shortHistory_persistsRegimeWithWarning_only` (failure) | same file, line 42 | Mockito: wanted `dailyRegimeRepository.save(DailyRegime)` but there were zero interactions with the mock |

## 5. Verification flags and open bugs

| Item | Status |
|---|---|
| Flutter tests | **REQUIRES VERIFICATION**. 91 passed at `9bb6e90` (+ local changes); at `da5e6b4` not re-run |
| Scanning OFF after backend restart | **OPEN** (owner's instruction). Fix `0592ef7` was verified on 3 restarts; not closed. No fix was made in this work |
| `PROJECT_MEMORY.md` | Verified update block inserted at the top on 2026-12-08 (uncommitted); original kept as `F:\pk-pkj025\docs\PROJECT_MEMORY.md.bak-2026-12-08` |
| Weekly reversal | New report written: `F:\pk-research\stage2_weekly_reversal_1y\REPORT_WEEKLY_REVERSAL_1Y.md` |
| Development History | Now exists: `PK_TRADING_DEVELOPMENT_HISTORY.md` (this folder). Earlier journal references to a "Development History" document pointed to nothing |

## 6. RS1 / RS2: UNPROVEN, and non-KB documents that still say VALIDATED

The scanner library calls RS1-60d and RS2-10d "VALIDATED". The Dec 3 research (`F:\pk-research\research\*_20261203`) found v2 picks do not beat random entries (+0.009R) and no price-action pattern survived, so this KB treats them as **UNPROVEN**. These files need a relabel by PK's decision; **none was edited**:

| File | Why listed |
|---|---|
| `F:\pk-research\scanner\LIBRARY.md` | Pattern library labels (frozen backup scanner) |
| `F:\pk-research\knowledge\02_scanners.md` | Says RS1-60d and RS2-10d VALIDATED |
| `F:\pk-research\scanner_v2\` (README, CHANGES, report templates, code constants) | Not searched line by line; may carry the same label. Code and runtime config must not be edited |

## 7. Audit findings folded in (full audit stays in `F:\pk-research\knowledge_base_draft\00_AUDIT_AND_GAPS.md`)

### Gaps (G-1 ... G-14)

| # | Gap | Impact |
|---|---|---|
| G-1 | No Development History document exists anywhere | Implementation history must be rebuilt from git + phase docs (done in PK_TRADING_IMPLEMENTATION_HISTORY.md) |
| G-2 | 2026-12-08 evening research (Stage 1 screening, weekly reversal 1y, EAP gate, S1-S4 counts, S1/S2 1y, S1 3y, trader research, new-edge candidates) is not in the journal | Proposed PKJ-049..061 |
| G-3 | Scripts and raw results for PKJ-001..PKJ-041 are not on Windows or Mac. Journal cites `/workspace/overnight_research/` (bot box); that folder no longer exists on the box. Reports, Pine and TV results survive in PR `overnight\` | Results cannot be re-run from source |
| G-4 | Pre-journal research (29 Nov - 5 Dec: audit, dip patterns, overnight pattern discovery, scanner library, AI LEAPS study, target validation, Dec 3 deep research) is not in the journal | Added to register RR-001..RR-016 |
| G-5 | Stage 1 screening (TOM, 12-1 momentum, weekly reversal, low vol, EAP) has **no report file**. Decisions exist only in chat (t259u-t261u) | CHAT ONLY |
| G-6 | Weekly reversal 1y: no REPORT.md; only `F:\pk-research\stage2_weekly_reversal_1y\PREREGISTRATION.txt` and `out\results.json` | Figures taken from results.json |
| G-7 | Trader/YouTube research and new-edge candidate research exist only as Grok Bot pages (CV1-CV3) | Secondary; no file on his machines |
| G-8 | `F:\pk-research\stage1_new_edges_signal_counts\` is **empty** (counting run paused before any output) | Nothing to record yet |
| G-9 | Real-money results: **none found**. Paper results: intraday `paper_execution_records` holds 1 old record (HO G5); PKJ-025 is simulator-only (HO C2) | No live or meaningful paper track record exists |
| G-10 | App history before 2026-05-25 (phases 1-136) is not in git; initial commit `e92d756` already contains phases 137-169 | Early history NOT AVAILABLE |
| G-11 | TRA-12 (Gateway reconnect, 8-stream cap, backfill gap, signal engine stuck) has no doc on disk (`F:\pk-research\knowledge\04_open_issues_and_next_steps.md` says so) | Status unknown |
| G-12 | `F:\pk-research\research\second_opinion_20261203\` has no .md report | Content not reviewed |
| G-13 | Flutter tests at `da5e6b4` not re-run (HO G4 "REQUIRES VERIFICATION") | Mobile test status unverified |

### Conflicts (C-1 ... C-17)

| # | Topic | Version A | Version B | Which is authoritative and why |
|---|---|---|---|---|
| C-1 | Journal copies differ | WJ: 1,197 lines, PKJ-001..048, uncommitted | MJ: 904 lines, PKJ-001..041 (+PKJ-025 replay notes), committed 6aba699 | WJ is the latest content; MJ is the latest **committed** version. Both stay until PK approves a commit |
| C-2 | PKJ-025 status | WJ index row: "Validated ... recommended paper-trading config" | WJ PKJ-048 + HO R9: "FAIL at realistic costs and execution"; PK official status: "failed latest S&P 100 validation" | PKJ-048 / PK official status. Index row was never updated |
| C-3 | MB2 status | WJ PKJ-043: "PROMISING" | WJ PKJ-047: "FAIL", drop | PKJ-047 (later test, PIT universe) |
| C-4 | R1, T1, T2, R2 | WJ PKJ-034..037: "Passed holdouts (Python)"; PKJ-034 update: "Passed independent v[alidation]" | PK official: "historical research only, not validated strategies"; WJ PKJ-037 update: R2 "Fail as a standalone sleeve"; PKJ-042: SPY trend preferred over R1 | PK official status |
| C-5 | Scanning off after restart | HO section 0: fixed in `0592ef7`, verified across 3 restarts | PK official: bug stays **open** until verified across multiple restarts | PK official status |
| C-6 | "Validated" scanner patterns | `F:\pk-research\scanner\LIBRARY.md` / `F:\pk-research\knowledge\02_scanners.md`: RS1-60d and RS2-10d **VALIDATED** | `F:\pk-research\overnight\README.md` (30 Nov): "NO validated pattern" (RS2 tier-2 failed holdout); `F:\pk-research\research\*` (3 Dec): Scanner v2 picks do not beat random entry | Later, stricter tests (30 Nov, 3 Dec). Treat RS1/RS2 as unproven |
| C-7 | Name collision "S1" | PKJ-022 "Supertrend swing (S1)" | PKJ-039 "S1 Turn of the month"; 2026-12-08 "S1 Leader Breakout" | Different strategies. Use PKJ IDs only |
| C-8 | Name collision MR1/MR2/MR3, R1/R2, P1, T1 | Scanner patterns MR1-40d, MR2-20d, MR3-60d, RS1/RS2, P1-10d, target T1 | Journal MR1/MR2 (PKJ-044), R1/R2 (PKJ-034/037), P1 (PKJ-041), T1 (PKJ-036) | Different things. Use PKJ / pattern IDs with suffix |
| C-9 | "Scanner V2" location | `F:\pk-research\scanner_v2\README.md`: primary scanner at `F:\pk-research\scanner_v2` | `F:\pk-research\knowledge\SWING_SCANNER_AUDIT_2026-12-05.md`: "Python Scanner V2 ... under `research\momentum_discovery_20261203`" | `F:\pk-research\scanner_v2` (the README of the tool itself). The audit's sentence refers to the research replay of v2 |
| C-10 | Canonical working copy | HO 0a: canonical = branch `feature/pkj025-daily-swing`; Mac copy `/Users/pk/IdeaProjects/pk-pkj025` | This knowledge base was written to `/Users/pk/IdeaProjects/pktradingIBKR/docs/knowledge-base/` (main tree, branch `backup/mac-flutter-wip-2026-12-08`) as instructed | Decision for PK (see SYNC_GUIDE.md) |
| C-11 | Journal PKJ-038 vs Stage 2 weekly reversal | PKJ-038 O1 weekly reversal on U17: "Watch" | 2026-12-08 PIT S&P 100 weekly reversal 1y: rejected by PK | Different universe and rules; both kept |
| C-12 | Journal PKJ-039 vs Stage 1 TOM | PKJ-039 TOM on SPY/QQQ/IWM: "Watch" | Stage 1 TOM (SPY/OEF): dropped by PK (CHAT ONLY) | Both kept; PK decision is later |
| C-13 | PROJECT_MEMORY.md | "Last updated 2026-05-25, latest phase 212"; dual runtime :8080/:4200 + :8180/:4300 | Phase docs go to 241 (added 2026-06-07); current runtime is :8180/:4300 only (HO B3) | **Outdated.** Phase docs + HO are newer |
| C-14 | Old partial folders contain results | `F:\pk-research\earnings_premium\out\results.json`, `F:\pk-research\turn_of_month\out\results.json`, `F:\pk-research\weekly_reversal\out\trades_V*_5y.csv` exist | These runs were stopped (five-track run replaced by staged plan) and never reviewed by PK; EAP ran before any date-quality gate | **Not reviewed - do not use.** Numbers intentionally not copied here |
| C-15 | Box journal mirror | HO G1: box mirror `/workspace/pk_strategy_journal/JOURNAL.md` (924 lines) | Not present on the box now | Gone. Not authoritative anyway |
| C-16 | Default IBKR port | `F:\pk-research\knowledge\01_system_map.md`: bundle scripts default 4002 (paper); 30 Nov session used live 4001 | HO B3: live Gateway on 4001; simulator uses blocked ports 1-6 | HO (newer, verified) for the simulator; Gateway unchanged |

### Other findings (F-1 ...)

| # | Finding |
|---|---|
| F-1 | `F:\pktradingIBKR` = May code (`phase-181-paper-execution-research`, 6006c6f). Do not develop there (HO 0a) |
| F-2 | `docs/SESSION_HANDOFF.md` on develop had a plaintext DB credential; rotated and removed in `3f69dc8`, but still in older git history (HO 0a, G6). Value not copied here |
| F-3 | PKJ-001..041 scripts lived on the bot box; not reproducible from his machines (G-3) |
| F-4 | `run-sim.ps1`, `ROLLBACK.md`, `gb64\universe-u3.txt` are outside git (HO 0) |
| F-5 | Backend tests: 402, 3 known failures in `swing.daily.trend` (HO G4). Counted 846 main / 78 test Java files on the Mac pkj025 worktree |
| F-6 | Flutter: 124 Dart files under `pk-live-trader-mobile/lib`, 11 test files; 91 tests passed at 9bb6e90 (HO G4) |
| F-7 | Nothing merged into `main` (last 2026-05-26) or `develop` (last 2026-12-06) since; feature branches are unmerged (HO F) |
| F-8 | 49 `.sh` files show as modified with 0 content change (mode/line-ending noise) on Windows (HO B2) |
| F-9 | `refs/stash` exists on the Mac (`ae57563`, WIP on feature/scanner-session-quality, 2026-12-08) |
| F-10 | Mac also has `/Users/pk/IdeaProjects/pktradingIBKR-research` (older dip pipeline: fetch/analyze/backtest/dip.py), `pktrading`, `pkZerodhaTrading` (not inspected; likely other brokers) |
| F-11 | Journal header says "all entries recorded 2026-12-08". Research before that date is outside the journal |
| F-12 | The bot box holds small earlier staging copies (`/workspace/strategy_discovery` 128K, `mb2_validation` 92K, `stock300` 16K, `pk-strategy-research` 1.9M PDFs/urls, `swing-research`, `r1alt` 1.1M, zips). This conflicts with PK's "don't copy to your computer" rule. Not opened in this audit. **Decision for PK** |

| C-17 (added at finalisation) | Handoff: Windows `F:\pk-pkj025\docs\PK_TRADING_HANDOFF.md` (D2523153...) differs from Mac `pk-pkj025` copy = HEAD (c26fa610...). Windows copy equals the Downloads file. See Source Index |

| G-14 (added 2026-12-08 22:30) | Windows re-check found folders not in the first pass: `F:\pk-research\mac-original`, `F:\pk-research\web_ui` (Scanner v2 phone UI, tailnet :8765), `F:\pk-research\swing`, `F:\pk-research\out`, `F:\pk-research\data_long`, `F:\pk-research\_t80_work`, and 7 extra git worktrees (`F:\pk-pkj025-baseline`, `-fixes`, `pk-pine-faithful`, `pk-barbuilder-fix`, `pk-session-quality`, `pk-deploy-candidate`, `pk-scan-off-fix`). Indexed in Source Index s5. No new strategy results found; contents of raw outputs and worktree code not audited in depth |


Gap G-1 status: now closed by `PK_TRADING_DEVELOPMENT_HISTORY.md`. Weekly-reversal report gap: closed by `REPORT_WEEKLY_REVERSAL_1Y.md`.
