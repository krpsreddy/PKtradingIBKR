> **DRAFT for review — not committed.**
> Primary record = **Windows** (`F:\pk-research\`, `F:\pk-pkj025\`, `F:\pk-pine-research\`, `F:\pk-pkj025-evidence\`). Source codes (WJ, HO, R, PR, EV, KN ...) are defined in `SOURCE_INDEX.md` section 0. Storage and sync policy: `SYNC_GUIDE.md`.
> Scanner patterns RS1 and RS2 are **UNPROVEN** (earlier docs call them VALIDATED; see `PK_TRADING_CURRENT_STATUS_AND_ROADMAP.md` section 6).

# PK Trading Development History

Stand-alone chronological history, 2026-05-25 to 2026-12-08 (ET). Built from `git log --all` (45 commits), `docs/phases/*.md`, `F:\pk-pkj025\docs\PK_TRADING_HANDOFF.md` and the Windows research folders. Phases 1-136 are **not in git** (NOT AVAILABLE). Research results are in `PK_TRADING_RESEARCH_REGISTER.md`; module detail in `PK_TRADING_IMPLEMENTATION_HISTORY.md`.

| Date | Event | Type | Source |
|---|---|---|---|
| before 2026-05-25 | Phases 1-136 built on the Mac; no history in git | Build | NOT AVAILABLE |
| 2026-05-25 | Initial commit e92d756 (already includes phases 137-169: dual runtime, execution intelligence, autonomous paper) | Build | git |
| 2026-05-26 | f73b7f2 paper execution research + live trader + Flutter app (phases 181-185); 40057c5 terminology doc | Build | git |
| 2026-05-29 | db87d63 intraday scanner, dual runtime, IBKR stream stabilisation (phases 186-221) | Build | git |
| 2026-06-07 | e1f96a6 swing intelligence, trading readiness, mobile viewer mode (phases 222-241) | Build | git |
| 2026-11-29 | Strategy audit and Monday plan; dip-pattern discovery starts (RR-001, RR-002) | Research | `F:\pk-research\audit\`, `patterns\` |
| 2026-11-30 | Overnight pattern discovery: no validated pattern (RR-003); scanner library, AI scanner, AI LEAPS v2 (RR-004..006); investigations | Research | `F:\pk-research\overnight\`, `scanner\`, `ai_leaps\` |
| 2026-12-01 | Scanner v2 becomes primary; catalyst scanner added; sector pulse | Build/Research | `F:\pk-research\scanner_v2\`, `catalyst_scanner\` |
| 2026-12-02 | WIP scanner/telemetry commit 5d098ed; Flutter scanner screen starts (c109b5e..be10b20); target validation (RR-010); scanner web UI on tailnet :8765 | Build/Research | git; `F:\pk-research\web_ui\` |
| 2026-12-03 | Universe comparison, price-action research, deep research, momentum discovery (RR-011..014): change nothing in production | Research | `F:\pk-research\research\*_20261203` |
| 2026-12-04 | 08ab4be READY badge fixes | Build | git |
| 2026-12-05 | Session-aware freshness (41cc0b8), Flutter data UX (ac4fe5d, f105f80, 916a3dc), three-scanner restore (9732619); Java swing scanner audit (RR-016) | Build/Audit | git; `F:\pk-research\knowledge\SWING_SCANNER_AUDIT_2026-12-05.md` |
| 2026-12-05/06 | develop: startup safety, drop unusable bars, **55dea45 fail closed before every broker order** | Build | git |
| 2026-12-07 | 18b8bb7 live candle OHLC/volume from trade data; overnight Pine research phase 1 (PKJ-001..024) | Build/Research | git; WJ |
| 2026-12-08 early | Phase 2 and 3 research (PKJ-025..041); PKJ-025 chosen as paper config | Research | WJ |
| 2026-12-08 | PKJ-025 integrated: 3a5c655, c7edee6, ae7d050, ad4a2ed, 729fdad, 5a1df23, f2ad167; scanning-on-startup 554a546 and fix 0592ef7; plaintext password removed 3f69dc8 (credential rotated); Flutter 9bb6e90, da5e6b4; merge c98b6cc; handoff 6aba699 | Build | git |
| 2026-12-08 day | Phase 4/5: R1/R2 validation, SPY200 TradingView reconciliation; stock-300 phases 1-3; strategy discovery PKJ-043..046; PIT S&P 100 validation PKJ-047/048: PKJ-025, MB2, SPY Trend A all FAIL (19:05-19:20) | Research | WJ; `F:\pk-research\stock300_validation\`, `mb2_validation\` |
| 2026-12-08 20:50-21:07 | Five-track run stopped; partial folders kept, unreviewed | Research | `F:\pk-research\earnings_premium\`, `turn_of_month\`, `momentum_12_1\`, `weekly_reversal\`, `low_volatility\` |
| 2026-12-08 21:07-21:55 | Weekly reversal 1y REJECTED; EAP gate FAILED; S1-S4 counts; S1/S2 1y; S1 3y REJECTED | Research | `F:\pk-research\stage2_*` |
| 2026-12-08 22:08 | Three-candidate counting started; run separately, **in progress** | Research | `F:\pk-research\stage1_new_edges_signal_counts\` |
| 2026-12-08 evening | Knowledge-base draft written; PROJECT_MEMORY.md update block added (original backed up); weekly reversal report written | Documentation | this folder |

## Known problems along the way
| Problem | When | Status |
|---|---|---|
| Plaintext DB password found in docs | 2026-12-08 | Removed in 3f69dc8; credential rotated (HO) |
| Pine v1 `slippage=2` gave invalid NVDA PF 0.071 | 2026-12-08 | Fixed to 0.06% per side (WJ PKJ-025) |
| DB splits not adjusted: CRWD 4:1, KLAC 10:1, MNST 2:1 | 2026-11-29..12-08 | 753 rows fixed (HO G2); HON excluded |
| Scanning OFF after restart | 2026-12-08 | **OPEN** (fix 0592ef7 verified on 3 restarts) |
| 3 failing backend tests | before 2026-12-08 | Open, documented in the status file |
| Flutter tests at da5e6b4 | 2026-12-08 | REQUIRES VERIFICATION |
