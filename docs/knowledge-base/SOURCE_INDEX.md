# PK Trading Source Index

> **DRAFT for review — not committed.**
> Primary record = **Windows** (`F:\pk-research\`, `F:\pk-pkj025\`, `F:\pk-pine-research\`, `F:\pk-pkj025-evidence\`). Source codes (WJ, HO, R, PR, EV, KN ...) are defined in `SOURCE_INDEX.md` section 0. Storage and sync policy: `SYNC_GUIDE.md`.
> Scanner patterns RS1 and RS2 are **UNPROVEN** (earlier docs call them VALIDATED; see `PK_TRADING_CURRENT_STATUS_AND_ROADMAP.md` section 6).


> Legend: R = `F:\pk-research` (Windows). PR = `F:\pk-pine-research` (Windows). WJ/HO on Windows = `F:\pk-pkj025\docs\...`. MAC = Mac. Hashes are SHA256, taken 2026-12-08, full length.


## 0. Source codes (full Windows paths)

| Code | Path |
|---|---|
| WJ | `F:\pk-pkj025\docs\strategies\STRATEGY_DISCOVERY_JOURNAL.md` (Windows working copy, uncommitted, contains PKJ-042..048; READ ONLY here) |
| MJ | Mac `/Users/pk/IdeaProjects/pk-pkj025/docs/strategies/STRATEGY_DISCOVERY_JOURNAL.md` (= commit 6aba699, ends at PKJ-041) |
| HO | `F:\pk-pkj025\docs\PK_TRADING_HANDOFF.md` |
| R | `F:\pk-research\` |
| PR | `F:\pk-pine-research\` |
| EV | `F:\pk-pkj025-evidence\` |
| KN | `F:\pk-research\knowledge\` |
| REPO | Windows `F:\pk-pkj025` (branch `feature/pkj025-daily-swing`, remote `https://github.com/krpsreddy/PKtradingIBKR.git`); same commit 6aba699 on Mac `pk-pkj025` |
| CV1-CV3 | Grok Bot pages (secondary): evidence-based discovery, swing-trader rules, three new candidates |
| This file's name | `SOURCE_INDEX.md` (renamed from PK_TRADING_SOURCE_INDEX.md per PK's policy) |

## 1. Hashed sources

| Code | Path | SHA256 |
|---|---|---|
| WJ | `F:\pk-pkj025\docs\strategies\STRATEGY_DISCOVERY_JOURNAL.md` (1,197 lines, uncommitted) | DDC467FBF096E5E239E37A8BAB832DFD893BA81A25D228FDAEDBBFBBA4B54EAB |
| MJ | MAC `/Users/pk/IdeaProjects/pk-pkj025/docs/strategies/STRATEGY_DISCOVERY_JOURNAL.md` (904 lines, = commit 6aba699) | 3e69df3a1a166b65a90cf84e8ba41c58fc4a1628ca9e4199030e657272f7d934 |
| HO (Windows) | `F:\pk-pkj025\docs\PK_TRADING_HANDOFF.md` (48,446 bytes, uncommitted) | D25231538F9B2422F0DB48E973A0A97DB64FBC57DF524D6AA916752FA69FAED7 |
| HO (Downloads) | MAC `~/Downloads/PK_TRADING_HANDOFF_2026-12-08.md` | d25231538f9b2422f0db48e973a0a97db64fbc57df524d6aa916752fa69faed7 |
| HO (Mac repo) | MAC `/Users/pk/IdeaProjects/pk-pkj025/docs/PK_TRADING_HANDOFF.md` (= HEAD) | c26fa61096c70d71648cf677c255bb3c22dc3aab6b4224660813fe368607f8c7 |
| Frozen rules | `F:\pk-research\stage2_swing_signal_counts\RULES_FROZEN.txt` | 9EE6BD21A575E28DEF2B8A0D0C2312B77F2CBF63A180B320F9EAF82DDF8BD3E9 |
| S1 3y report | `F:\pk-research\stage2_swing_s1_3y\REPORT_S1_3Y.md` | 16F781ED7237CCCD8A2691F5649ACEF50F214BE730CFD155FA1D8B4EEB9FA4C4 |
| EAP gate | `F:\pk-research\stage2_earnings_premium_1y\GATE_REPORT.md` | 2A1C4AC11769A4A759E872D6FBB7EC642F9D14F82E84FF9E87FAE21F7C5B32D3 |
| Weekly reversal results | `F:\pk-research\stage2_weekly_reversal_1y\out\results.json` | 8F98F5286A3752E1268634CA4466E292B65A5FBDB9D0254ACDFC28608DBAECDB |
| Weekly reversal prereg | `F:\pk-research\stage2_weekly_reversal_1y\PREREGISTRATION.txt` | 1DE9B0F2F079C703EC6023D25AAB868CE7735056A33CB0FE13D4988B86F30B60 |

Note: the Windows and Mac journals differ (C-1); the Windows and Mac repo handoffs differ (new finding, C-17 proposed). The Mac Downloads handoff equals the Windows one.

## 2. Repositories and worktrees

| Location | Branch | Note |
|---|---|---|
| MAC `/Users/pk/IdeaProjects/pktradingIBKR` | backup/mac-flutter-wip-2026-12-08 | main tree; this KB folder |
| MAC `/Users/pk/IdeaProjects/pk-pkj025` | feature/pkj025-daily-swing | canonical per HO |
| MAC `...pk-pkj025-mobile`, `...pktradingIBKR-restore-scanners` | feature/pkj025-mobile, develop | other worktrees |
| Windows `F:\pk-pkj025` | feature/pkj025-daily-swing | has uncommitted WJ and HO |
| Windows `F:\pk-windows-production` | - | READ ONLY, never touched |
| Windows `F:\pktradingIBKR` | - | older project copy |
| GitHub | krpsreddy/PKtradingIBKR | 45 commits, 2026-05-25..2026-12-08 |

## 3. Research folders (Windows, no hashes taken)

| Folder | Content |
|---|---|
| `F:\pk-research\audit`, `F:\pk-research\patterns`, `F:\pk-research\overnight` | Nov 29-30 audit and pattern discovery |
| `F:\pk-research\scanner` (frozen backup), `F:\pk-research\scanner_v2`, `F:\pk-research\catalyst_scanner`, `F:\pk-research\ai_scanner`, `F:\pk-research\ai_leaps`, `F:\pk-research\sector_pulse`, `F:\pk-research\investigations` | Scanners |
| `F:\pk-research\target_validation`, `F:\pk-research\price_action_integration` | Dec 2 validation |
| `F:\pk-research\research\*_20261203` | Dec 3 deep research |
| `F:\pk-research\stock300_validation`, `F:\pk-research\strategy_discovery`, `F:\pk-research\mb2_validation` | Stock-300 and PIT work |
| `F:\pk-research\stage2_*` | Dec 8 stage 2 tests |
| `F:\pk-research\stage1_new_edges_signal_counts` | Empty |
| `F:\pk-research\earnings_premium`, `turn_of_month`, `momentum_12_1`, `weekly_reversal`, `low_volatility` | Old partial runs, unreviewed, do not use |
| `F:\pk-pine-research\overnight`, `phase4`, `phase5_r1_vs_spy`, `tradingview`, `new_strategy` | Pine research |
| `F:\pk-pkj025-evidence\*.md` | Reconciliation, fixes, ETF validation, universe proposal |
| `F:\pk-research\knowledge\C:\AgcoProjects\knowledge` is a DIFFERENT (AGCO) project; do not mix | - |

## 4. Other
Mac phase docs `docs/phases/137..241`; `PROJECT_MEMORY.md` (outdated); canvases CV1 (top-10), CV2 (trader rules), CV3 (new edges); chat-only items listed in the register.

## 5. New files created 2026-12-08 (this work)

| File | Note |
|---|---|
| `F:\pk-research\stage2_weekly_reversal_1y\REPORT_WEEKLY_REVERSAL_1Y.md` | New concise report; SHA256 1ED7E70955F21F719B7F08CF4F08A81FF1C8A52DB9C14565A90004C16096CC44 |
| `F:\pk-pkj025\docs\PROJECT_MEMORY.md.bak-2026-12-08` | Byte copy of the original PROJECT_MEMORY.md (SHA256 1B6BC525D57F958893249F0AF35B3CA70EB07019740BE2182A573962A252F64C) |
| `F:\pk-research\stage1_new_edges_signal_counts\` | In progress (separate run). Not touched |

## 6. Windows re-check for missed folders (2026-12-08 22:30 ET, read-only listing)

All 40 folders in `F:\pk-research` and all `F:\pk*` roots were listed. Previously not covered, now indexed (contents NOT AUDITED in depth unless noted):

| Path | What it is | Note |
|---|---|---|
| `F:\pk-research\mac-original` | Original Mac-era research tool README (created 2026-11-29): Yahoo universe ~988 symbols, DB export notes, setups backtest | README read. DB `daily_candle` 138 symbols stale since 2026-05-29; CRWD/KLAC/MNST/HON unadjusted (matches HO G2) |
| `F:\pk-research\web_ui` | Scanner v2 phone web UI on tailnet :8765; `README.md`, `INSPECTION.md` (2 Dec) | READMEs read. `pin.txt`, `session_secret.txt` exist and were NOT opened |
| `F:\pk-research\swing`, `F:\pk-research\out`, `F:\pk-research\data`, `F:\pk-research\data_long` | Early swing scan outputs, 29 Nov dip/backtest stdout, data caches (data_long 1,178 files) | Raw outputs, no summary read |
| `F:\pk-research\_t80_work` | Morning-block render work files (1 Dec) | Not audited |
| `F:\pk-research\routine_logs`, `F:\pk-research\laptop_fixes`, `F:\pk-research\tailscale_fix` | Ops logs / laptop and Tailscale fixes | Not trading research |
| `F:\pk-research\knowledge` | KN hub | Counted in KN |
| `F:\pk-pkj025-baseline` (detached, 55dea45), `F:\pk-pkj025-fixes` (fix/pkj025-reconciliation, ae7d050), `F:\pk-pine-faithful` (feature/pine-faithful-strategy, 55dea45), `F:\pk-barbuilder-fix` (fix/live-bar-builder-trades-volume, 18b8bb7), `F:\pk-session-quality` (fix/gb46-java-bugs-f1-f13, 55dea45), `F:\pk-deploy-candidate` and `F:\pk-scan-off-fix` (detached, e407448) | Git worktrees of the same repo | Branch heads read only; code not audited |
| `F:\pktradingIBKR` | Older project copy on `phase-181-paper-execution-research` (6006c6f, 2026-05-26) | Stale, last write 2026-12-02 |
| `F:\pk-windows-production` | Production build | READ ONLY, not opened |
| `F:\clone-tools`, `F:\GKMinistries`, `F:\marrage` etc. | Unrelated personal / tool folders | Out of scope |

## 7. New-edge batch C1/C2/C3 reports (2026-12-08 late evening)

| File | Note | SHA256 |
|---|---|---|
| `F:\pk-research\stage1_new_edges_signal_counts_v2\REPORT.md` | Counting only: C1/C2 84 cohorts each; C3 59 S&P 100 / 266 S&P 500 events; RULES_FROZEN SHA256 A5044E6D...1B0474 | 54CF45F2A76A071B1BEF0CE90FA5994E89917C47E92099434A3B874312EB7C43 |
| `F:\pk-research\stage2_seasonality_c1_1y\REPORT_C1_1Y.md` | C1 1y: REJECTED | 7F7F98C1147D7AE3F8E7F80F24AAE8074A3B685411474B82D6271586EB7B8524 |
| `F:\pk-research\stage2_overnight_c2_1y\REPORT_C2_1Y.md` | C2 1y screen | CA614990A29132CB95A3E09484DF62B6B5F11B06D3029DB6C1F617A1032FD4AD |
| `F:\pk-research\stage2_overnight_c2_3y\REPORT_C2_3Y.md` | C2 3y: REJECTED; batch closed | 8B12FD7D35A4B76E5CBC1FCB5FCE284C55C523123711A9D738851680598B4C59 |
