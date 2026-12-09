# PK Trading Strategy Journal (consolidated)

> **DRAFT for review — not committed.**
> Primary record = **Windows** (`F:\pk-research\`, `F:\pk-pkj025\`, `F:\pk-pine-research\`, `F:\pk-pkj025-evidence\`). Source codes (WJ, HO, R, PR, EV, KN ...) are defined in `SOURCE_INDEX.md` section 0. Storage and sync policy: `SYNC_GUIDE.md`.
> Scanner patterns RS1 and RS2 are **UNPROVEN** (earlier docs call them VALIDATED; see `PK_TRADING_CURRENT_STATUS_AND_ROADMAP.md` section 6).
> Consolidates WJ (PKJ-001..048) and the 2026-12-08 evening research (PROPOSED PKJ-049..061).
> Existing PKJ numbers are kept. Source codes (WJ, MJ, HO, R, PR, EV, CV1-3) are defined in `00_AUDIT_AND_GAPS.md`.
> Figures are copied from the cited file. **NOT AVAILABLE** = not in any source. Nothing is estimated.
> Detailed rules for PKJ-001..048 stay in WJ (`F:\pk-pkj025\docs\strategies\STRATEGY_DISCOVERY_JOURNAL.md`); this file does not replace it. **PKJ-042..048 exist only in the Windows working copy of WJ (uncommitted). Windows content wins; the older Mac copy (MJ) ends at PKJ-041 and must never overwrite it. WJ was read only.**

## 0. Official status (PK's correction, chat 2026-12-08)

| Item | Status |
|---|---|
| Production integration | Not merged |
| Live IBKR trading | OFF |
| Auto execution | OFF |
| Paper/simulator strategy | PKJ-025 (simulator only, no broker route; HO C4) |
| Proven profitable strategy | **None** |
| R1, T2, T1, R2 | Historical research only, not validated |
| PKJ-025, MB2 | Failed latest S&P 100 validation (WJ PKJ-047/048) |
| SPY Trend A | Failed (WJ PKJ-048, C4 concentration) |
| Scanning-off-after-restart bug | Open until verified across multiple restarts |
| Active research | Strategy discovery; daily swing, individual S&P 100 stocks only (scope set 2026-12-08) |

Status words used below: **REJECTED**, **BLOCKED**, **DEFERRED**, **DROPPED** (not tested), **INSUFFICIENT SIGNALS**, **CANDIDATE** (not tested), **HISTORICAL ONLY**, **SIMULATOR**.

## 1. Index of existing entries (PKJ-001..PKJ-048)

"Journal status" = text in WJ index or entry. "Current status" = after later tests and PK's official status.

| ID | Name | TF | Journal status | Key figure (source) | Current status |
|---|---|---|---|---|---|
| PKJ-001 | RSI-2 mean reversion in uptrend (C) | 1D | Validated (Python + TV); not paper traded | Val PF 2.29 (124) Py / 2.40 TV (WJ idx) | HISTORICAL ONLY; superseded by PKJ-025 |
| PKJ-002 | C on 60m (H1) | 60m | Validated (Python + TV) | Val PF 2.46 (124) / 2.59 TV (WJ idx) | HISTORICAL ONLY (variant of C) |
| PKJ-003 | C + no-bear gate (C-G) | 1D | Validated; gate partly informed by validation | Val PF 2.89 (114) / 3.05 TV (WJ idx) | HISTORICAL ONLY |
| PKJ-004 | Gap >=2% + 30-min range break (E) | 60m | Near-miss | Val PF 1.08 (207) (WJ idx) | REJECTED (intraday out of scope) |
| PKJ-005 | GB-49 Quality Entry V1/V2/V2.1 | 5-30m | Rejected | TV PF 0.1-0.97 (WJ idx) | REJECTED |
| PKJ-006 | ORB 30m | 30m | Rejected | PF 0.53-0.99 (WJ idx) | REJECTED |
| PKJ-007 | PK Strat original (Pine) | 5m-1D | Rejected as executable | PF 0.60-1.04 real candles (WJ idx) | REJECTED (profits came from Heikin Ashi fills; `docs/strategies/research/PHASE1_REPORT.md`) |
| PKJ-008..021 | Intraday families F01-F14 | 5m-60m | Rejected | Dev PF 0.30-1.24 (WJ idx) | REJECTED |
| PKJ-022 | Supertrend swing ("S1") | 60m/1D | Rejected | PF 0.77 / 0.48 (WJ idx) | REJECTED |
| PKJ-023 | Donchian + SMA200 swing (S3) | 60m/1D | Rejected | PF 0.72 / 0.56 (WJ idx) | REJECTED |
| PKJ-024 | Heikin Ashi swing, real fills (S4) | 1D | Rejected | PF 0.99 (WJ idx) | REJECTED |
| PKJ-025 | PKJ-001 + SPY SMA50-rising filter | 1D | Validated; recommended paper config | Holdout A 1.64 (2308), B 1.15 (2702) (WJ idx) | **SIMULATOR; FAILED S&P 100 validation** (PKJ-048) |
| PKJ-026 | RS rotation weekly top-5 (N4) | 1D | Passed screening; TV inconclusive | B 1.23 (893) (WJ idx) | HISTORICAL ONLY (survivorship-exposed universe) |
| PKJ-027 | Regime 100-day breakout (N6) | 1D | Passed screening; not selected | B 1.18 (767) (WJ idx) | HISTORICAL ONLY |
| PKJ-028 | Pullback to EMA20 (N2) | 1D | Passed (weak); not selected | B 1.13 (1613) (WJ idx) | HISTORICAL ONLY |
| PKJ-029 | Volatility squeeze breakout (N3) | 1D | Watch | Seen val 0.39 (WJ idx) | HISTORICAL ONLY |
| PKJ-030 | IBS < 0.1 (N1) | 1D | Rejected | B 1.04 (3800) (WJ idx) | REJECTED |
| PKJ-031 | Capitulation volume reversal (N5) | 1D | Rejected | dev 0.19-0.73 (WJ idx) | REJECTED |
| PKJ-032 | PKJ-001 + ATR stop | 1D | Rejected as default | A 1.28-1.42 vs 1.47 (WJ idx) | REJECTED |
| PKJ-033 | Other bear filters for PKJ-001 | 1D | Rejected on dev | dev 1.46-1.55 vs 1.55 (WJ idx) | REJECTED |
| PKJ-034 | R1 sector ETF rotation | 1D/monthly | Passed holdouts; phase-4 update "passed independent v[alidation]" | A 1.92 (170), B 1.51 (224) (WJ PKJ-034) | **HISTORICAL ONLY** (PK). Edge = SPY>SMA200 filter, not sector pick (WJ PKJ-034 decomposition) |
| PKJ-035 | T2 dual momentum | monthly | Passed holdouts; experimental | dev 1.81 on 16 trades (WJ PKJ-035) | HISTORICAL ONLY |
| PKJ-036 | T1 6-month TSMOM | monthly | Passed holdouts | A 3.88 (88), B 1.83 (355) (WJ PKJ-036) | HISTORICAL ONLY |
| PKJ-037 | R2 monthly stock RS rotation | monthly | Passed with caveat; phase-4: **Fail as standalone** | PIT PF 1.50 / CAGR 11.4% vs survivor-only 2.52 / 42.7% (WJ PKJ-037) | REJECTED as standalone; HISTORICAL ONLY |
| PKJ-038 | O1 weekly reversal (U17) | 1D | Watch | B 1.10 (2039) (WJ PKJ-038) | Watch; see PROPOSED PKJ-049 (different test, rejected) |
| PKJ-039 | S1 Turn of the month (SPY/QQQ/IWM) | 1D | Watch | A 1.33 (609), B 1.11 (3945) (WJ PKJ-039) | Watch; Stage 1 TOM dropped by PK (PKJ-051) |
| PKJ-040 | H2 bear-regime short fade | 1D | Rejected | 2008-only edge (WJ PKJ-040) | REJECTED |
| PKJ-041 | M1, P1, P2, P3, V1, H1 | 1D | Rejected | see WJ table | REJECTED |
| PKJ-042 | R1 vs SPY 200-day trend (SPYT) | monthly | SPY trend preferred | FULL CAGR R1 8.2 / SPYT 8.1 / SPY 8.7%; DD 22.2 / 25.9 / 55.2% (WJ PKJ-042) | HISTORICAL ONLY (uncommitted) |
| PKJ-043 | MB2 Donchian 100/50; MB1 | 1D | MB2 PROMISING; MB1 EXPERIMENTAL | MB2 OOS 15.6% / DD 32.4% / PF 2.34 (WJ PKJ-043) | **REJECTED** (PKJ-047) |
| PKJ-044 | MR2 RSI14<30; MR1 Bollinger | 1D | EXPERIMENTAL | 88% / 81% of entries inside a PKJ-025 trade (WJ PKJ-044) | Not independent; do not pursue |
| PKJ-045 | SH1 / SH2 shorts | 1D | REJECTED | SH1 OOS -6.1%; SH2 -4.4% (WJ PKJ-045) | REJECTED |
| PKJ-046 | VE2 / VE1 volatility expansion | 1D | EXPERIMENTAL | VE2 OOS 10.9% / PF 1.31 (WJ PKJ-046) | Not independent |
| PKJ-047 | MB2 on PIT S&P 100 | 1D | FAIL | 5y 2.66% / DD 25.8% vs SPY 11.17% (WJ PKJ-047) | REJECTED |
| PKJ-048 | PKJ-025 + SPY Trend A on PIT S&P 100 | 1D | both FAIL | PKJ-025 5y 3.91%; SPY Trend A 8.43% vs SPY 11.17% (WJ PKJ-048) | FAILED |

## 2. Key existing entries in more detail

### PKJ-025 (simulator strategy)

| Field | Value | Source |
|---|---|---|
| Hypothesis | Short-term dips in long-term uptrends revert; avoid entries while SPY's SMA50 is falling | WJ PKJ-025 |
| Rules | close > SMA200 and RSI(2) < 15; SPY SMA50 > its value 10 sessions earlier; buy next open; exit next open when close > SMA5 or after 10 sessions; no stop | WJ PKJ-025; HO C1 |
| Python holdouts | dev 496 trades PF 1.64; holdout A 2308 PF 1.64; seen 273 PF 2.39; holdout B 2702 PF 1.15; portfolio 2005-2026 CAGR 4.8%, DD 8.2% | WJ PKJ-025 item 6 |
| TV full history (corrected costs) | NVDA 243 trades PF 1.291; SPY 344 trades PF 2.097 | WJ changelog |
| Cost bug | Pine v1 `slippage=2` gave invalid NVDA PF 0.071; fixed to 0.06% per side | WJ PKJ-025 |
| Simulator (Jun 1-Dec 7 2026) | Original universe 138 trades PF 1.22 $7,373.34; U3 14 ETFs 81 trades PF 1.17 $744.22 | HO C2 |
| U3 long run 2007-2026 (independent Python) | 2,413 trades PF 1.35, DD 12.5%, CAGR 2.11%, exposure 17.3% | HO C3; `F:\pk-pkj025-evidence\ETF_VALIDATION.md` |
| 300-stock OOS 2016-26 | CAGR 11.3%, DD 24%, PF 1.24; 2.4%/yr at stress costs | HO R4 |
| PIT S&P 100 | 5y 3.91% / DD 22.1% / PF 1.09 / 1,905 trades; stress -4.56%; break-even +0.05%/side | WJ PKJ-048 |
| Current state | SPY filter blocking since 2026-10-26: 0 entries, 29 blocked setups | HO C4 |
| Verdict | FAIL at realistic costs; stays the simulator strategy only | HO R9; PK official |

### SPY Trend A / SPYT (SPY 200-day trend)

| Field | Value | Source |
|---|---|---|
| SPY-only rule | Hold SPY when month-end close > SMA200, else cash; next-open fill | PR `tradingview\SPY200_PAPER_TRADING_SETUP.md` |
| SPY-only result 2001-2026 | Research (total return) CAGR 8.06%, DD 25.90%, PF 5.02, 17 trades; TV price-only CAGR 7.09% | PR `tradingview\SPY200_TV_RECONCILIATION.md` |
| Stock version (A) 10-slot | FAIL: no better than random 10 stocks | HO R5 |
| A 1/N overlay | MORE VALIDATION REQUIRED; drawdown overlay only | HO R5 |
| PIT S&P 100 | 5y 8.43% / DD 23.8% / PF 1.92; trails SPY; top 10 trades > 100% of P&L | WJ PKJ-048 |
| Paper trading | Setup written; **no paper trade log results found** (`SPY200_paper_trade_log.csv` named but no results reported) | PR setup doc |

## 3. 2026-12-08 evening research - PROPOSED new entries

Common setup unless noted: individual S&P 100 stocks, point-in-time membership from Wikipedia revision history, Yahoo adjusted daily prices, next-open fills, $100,000, max 10 positions x 10%, rules pre-registered before data.

### Summary

| PROPOSED ID | Name | Stage reached | Status | Source |
|---|---|---|---|---|
| PKJ-049 | Weekly short-term reversal V1/V2 (PIT S&P 100) | 1-year backtest | **REJECTED** by PK | `F:\pk-research\stage2_weekly_reversal_1y\` |
| PKJ-050 | Earnings announcement premium (EAP) V1/V2 | Data-quality gate | **BLOCKED** (gate failed) | `F:\pk-research\stage2_earnings_premium_1y\GATE_REPORT.md` |
| PKJ-051 | Turn of the month (SPY/OEF) | Stage 1 screen | **DROPPED** by PK, untested | CHAT ONLY (t261u); CV1 |
| PKJ-052 | 12-1 cross-sectional momentum (PIT S&P 100) | Stage 1 screen | **DEFERRED** | CHAT ONLY (t261u); CV1 |
| PKJ-053 | Low-volatility top 10 | Stage 1 screen | **DROPPED** by PK, untested | CHAT ONLY (t261u); CV1 |
| PKJ-054 | S1 Leader Breakout | 3-year backtest | **REJECTED** by PK | `F:\pk-research\stage2_swing_s1_3y\REPORT_S1_3Y.md` |
| PKJ-055 | S2 Leader Pullback-Reclaim | 1-year backtest | **REJECTED** by PK | `F:\pk-research\stage2_swing_s1s2_1y\REPORT_S2.md` |
| PKJ-056 | S3 Tight-Base Breakout | Signal count | **INSUFFICIENT SIGNALS** (7 in ~7y) | `F:\pk-research\stage2_swing_signal_counts\REPORT.md` |
| PKJ-057 | S4 Daily Momentum Breakout (ADR-gated) | Signal count | **INSUFFICIENT SIGNALS** (1 in ~7y) | same |
| PKJ-058 | S5 Earnings-gap breakout | Not started | **BLOCKED** (same date gap as PKJ-050) | same; chat t266u-t267u |
| PKJ-059 | Same-month seasonality | Research only | **CANDIDATE**; counting approved, paused | CV3 |
| PKJ-060 | Overnight vs daytime (gap-up then intraday fade) | Research only | **CANDIDATE**; counting approved, paused | CV3 |
| PKJ-061 | Insider cluster buys (SEC Form 4) | Research only | **CANDIDATE**; counting approved, paused | CV3 |

### PKJ-049 (PROPOSED) - Weekly short-term reversal - REJECTED

| Field | Value |
|---|---|
| Hypothesis | Last week's biggest losers among the 100 largest stocks rebound (de Groot, Huij & Zhou 2012; CV1 rank 3) |
| Rules | Week-end close, 5-day return. V1: buy 10 worst, sell next week's open (rebalance). V2: hold until 5d rank in top half or 20 days max (`PREREGISTRATION.txt`, registered 21:07:56) |
| Window / costs | Fills 2025-12-08 to 2026-12-07; IBKR tiered $0.0035/sh + 5 bps/side (15 bps sensitivity) |
| V1 | 461 trades; net **-11.65%**; gross -7.14%; at 15 bps -19.66%; PF 0.89; DD -29.4%; win 49.0%; avg hold 5.4 days |
| V2 | 277 trades; net **-8.23%**; gross -5.52%; at 15 bps -13.27%; PF 0.90; DD -25.1%; win 54.2%; avg hold 9.0 days |
| Benchmarks | SPY +6.17% (DD -11.5%); EW S&P 100 +9.06% (DD -6.0%) |
| Exposure | NOT AVAILABLE (`avg_pos` null) |
| Source | `F:\pk-research\stage2_weekly_reversal_1y\out\results.json`; no REPORT.md |
| Status | **REJECTED** by PK (chat t263u): no 3-year test, no tuning; files kept as rejected research |
| Reason | Negative before and after costs in both versions; PF < 1 |
| Note | Different from PKJ-038 (U17, above SMA200, 10-day hold) |

### PKJ-050 (PROPOSED) - Earnings announcement premium - BLOCKED

| Field | Value |
|---|---|
| Hypothesis | Stocks earn a premium around scheduled earnings (Frazzini & Lamont 2007; CV1 rank 5) |
| Rules | V1: buy open 5 days before reaction day, sell close of reaction day. V2: buy open the day before (`PREREG_GATE.md`) |
| Gate rule (fixed first) | V1 runs only if >=80% of sampled events were public >=1 day before entry; V2 >=90%; >=20 resolvable events |
| Gate result | Public before V1 entry 15/30 (50%); confirmed non-estimate 14/30 (47%); no snapshot 12/30; 3 mismatches (ABBV, PEP, INTU); 8-K date announcements 0/30 |
| Source | `F:\pk-research\stage2_earnings_premium_1y\GATE_REPORT.md`, `PREREG_GATE.md` |
| Backtest | **Not run** |
| Status | **BLOCKED** (chat t267u). No paid calendar for now |
| What would unblock | Point-in-time earnings calendar (e.g. Wall Street Horizon) or daily archived calendar (chat summary of gate) |
| Warning | Old folder `F:\pk-research\earnings_premium\` has an unreviewed backtest run before any gate. Do not use |

### PKJ-051..053 (PROPOSED) - Stage 1 screen only

| ID | Draft rule (CV1) | Evidence cited in CV1 | PK decision |
|---|---|---|---|
| PKJ-051 TOM | Buy SPY/OEF around last trading days, exit day 3 of new month | McConnell & Xu (FAJ 2008) | Dropped (t261u). Old partial folder `F:\pk-research\turn_of_month\` has unreviewed results - do not use |
| PKJ-052 12-1 momentum | Month-end rank PIT S&P 100 by t-12..t-1 return, top 10 | Jegadeesh & Titman; Alpha Architect OOS check | Deferred (t261u). Partial folder `F:\pk-research\momentum_12_1\` has prereg + membership only |
| PKJ-053 Low volatility | Monthly lowest-10 by 252-day volatility | Blitz & van Vliet (2007) | Dropped (t261u). Partial folder `F:\pk-research\low_volatility\` has prereg + data only |

Stage 1 report: **NOT FOUND ON DISK** (CHAT ONLY).

### PKJ-054 (PROPOSED) - S1 Leader Breakout - REJECTED

| Field | Value |
|---|---|
| Origin | Minervini Trend Template + breakout; draft from CV2 |
| Rules (frozen) | SPY > SMA200; Trend Template incl. RS_rank >= 70 (within S&P 100); close > prior 20-day high close and volume >= 1.5x 50-day avg. Stop A = 8% below next open (declared in prereg; confirmed by PK t265u). Fixed 20-session hold (assumption) |
| Frozen rules hash | `RULES_FROZEN.txt` SHA256 `9EE6BD21A575E28DEF2B8A0D0C2312B77F2CBF63A180B320F9EAF82DDF8BD3E9` (same file in all three S1-S4 folders) |
| Signal count 2020-2026 | 647 dedup signals; 483 after rank + max-10 (H=20); 110 stocks (`REPORT.md`) |
| 1y (2025-12-08..2026-12-07) | net **+6.73%**; gross +8.19%; 15 bps +5.04%; PF 1.21; DD -9.7%; win 40.0%; 85 trades; hold 15.4; exposure 52.1%. SPY +6.62%, EW S&P 100 +11.19%. Top-5 trades = 319% of net P&L (`REPORT_S1.md`) |
| 1y sensitivity | H=10 +4.87%; H=40 +6.51% (DD -16.1%) (`REPORT_S1.md`) |
| 3y (2023-12-08..2026-12-07) | net **+22.77%**, CAGR **7.08%**; gross +26.28%; 15 bps +16.36% (CAGR 5.18%); PF 1.28; DD -11.7%; win 50.0%; 268 trades; hold 17.1; exposure 61.0%. SPY +62.49% (17.58%/yr); EW +62.68% (`REPORT_S1_3Y.md`) |
| By year | Y1 +20.68% vs SPY +33.17%; Y2 -5.03% vs +14.43%; Y3 +7.12% vs +6.62% |
| Concentration | 5 best trades $26,317 = 116% of $22,768 net; other 263 trades -$3,549, PF 0.96 |
| Regime | SPY > 200d at entry: 264 trades, PF 1.31; <= 200d: 4 trades, PF 0.36; SPY above 200d on 92% of days |
| Status | **REJECTED** by PK (t266u): underperformed SPY and EW; profit from 5 trades; no independent edge. No 5-year test |

### PKJ-055 (PROPOSED) - S2 Leader Pullback-Reclaim - REJECTED

| Field | Value |
|---|---|
| Origin | Shannon / Kell style pullback to rising EMA then reclaim (CV2) |
| Rules (frozen) | SPY > SMA200; close > SMA50 > SMA200; EMA10 > EMA20 > SMA50; RS_rank >= 80; low within 1% of EMA20 in last 5 days; close > EMA10 and > prior high; stop = 5-day low; skip if stop > 1.5 ATR |
| 1y | net **-5.08%**; gross -4.26%; 15 bps -6.31%; PF 0.77; DD -9.0%; win 24.0%; 75 trades; hold 7.7; exposure 23.3%; 49 of 75 stopped (`REPORT_S2.md`) |
| Overlap with S1 | 23 S1 / 22 S2 trades held the same stock concurrently; books not combined (`OVERLAP_S1_S2.md`) |
| Status | **REJECTED as defined** by PK (t265u). No tuning |

### PKJ-056 / PKJ-057 (PROPOSED) - S3, S4 - INSUFFICIENT SIGNALS

| ID | Signals 2020-2026 | Binding filter | Source |
|---|---|---|---|
| PKJ-056 S3 Tight-Base | 7 | Stop-width test (10-day-low stop usually > 8% or > 2 ATR) | `F:\pk-research\stage2_swing_signal_counts\REPORT.md` |
| PKJ-057 S4 ADR Momentum | 1 | Top-10% leadership on 3 lookbacks + ADR20 >= 3.5% | same |

Not backtested. Loosening = a new pre-registered rule set (REPORT.md).

### PKJ-059..061 (PROPOSED) - New-edge candidates (research only)

| ID | Draft rule (CV3) | Edge source | Main risk (CV3) |
|---|---|---|---|
| PKJ-059 Seasonality | Monthly: buy top 10 stocks for this calendar month by past same-month performance; hold ~21 days | Calendar | Unproven in large caps; 12 cohorts/year are not 120 independent observations |
| PKJ-060 Overnight vs daytime | Monthly: buy 10 stocks that most often gapped up then faded intraday over 21 days | Split of overnight vs intraday returns | 2025 paper says effect faded; Yahoo open-price quality must be checked |
| PKJ-061 Insider clusters | Buy when >=2 insiders buy outside routine (Form 4); hold 20 days, 8% stop | Insider information | ~5-25 signals/yr in S&P 100 (estimate); evidence mostly small caps |

Counting run approved (t268u) then paused for this audit (t269u). `F:\pk-research\stage1_new_edges_signal_counts\` is empty. No counts exist.

## 4. Trader / YouTube research vs independent evidence

| Source type | What was found | Evidence value | Source |
|---|---|---|---|
| Shannon, Kullamagi, Soreide | Own words (YouTube, blog) read; rules mostly discretionary | Self-reported; no audited record | CV2 |
| Minervini, O'Neil, Weinstein, Kell, Luk | Secondary summaries of books / profiles | Secondary (S) or unverified (U) | CV2 |
| Academic | TOM, momentum, reversal, low-vol, EAP, PEAD decay, pairs | Peer-reviewed; decay ~58% after publication (McLean & Pontiff) | CV1 |
| Practitioner blogs | ripbacktest, EdgeLab, Robot Wealth, CXO | Costed, skeptical; self-published | CV1 |
| X / Reddit / Stocktwits | Pointers and promotion; Stocktwits sentiment no next-day edge on average | Low | CV1 |
| Rejected in CV1 | PEAD, buy-close-sell-open, pre-FOMC drift, index inclusion, social sentiment, options signals (no data), CANSLIM/SEPA/VCP as discretionary, Connors TPS, long-only value, day trading | Reasons in CV1 | CV1 |

What the tests showed: trader-derived breakout/pullback rules (S1, S2) did not beat SPY on PIT S&P 100 (PKJ-054/055).

## 5. Lessons (from sources)

| # | Lesson | Evidence |
|---|---|---|
| L-1 | Survivorship inflates results hugely; use PIT membership | R2 CAGR 42.7% survivor vs 11.4% PIT (WJ PKJ-037); MB2 17.0% vs 2.7% (WJ PKJ-047) |
| L-2 | Most "edges" are SPY beta or the SPY>SMA200 filter | R1 decomposition (WJ PKJ-034); SPY Trend A (WJ PKJ-048) |
| L-3 | Profits often come from a few outliers | MB2 top 10 = 437% (WJ PKJ-047); S1 top 5 = 116% (REPORT_S1_3Y.md) |
| L-4 | Costs and execution delay kill thin edges | PKJ-025 stress -4.56%, delay PF 0.96 (WJ PKJ-048) |
| L-5 | Heikin Ashi fills are not proof | PKJ-007; HO hard rule 8 |
| L-6 | Fixed-$ slippage on split-adjusted history is invalid | PKJ-025 Pine v1 PF 0.071 (WJ) |
| L-7 | Scanner picks did not beat random entries with the same plan | `F:\pk-research\research\universe_compare_20261203\FINAL_RECOMMENDATION.md` (+0.009R, CI -0.015..+0.035) |
| L-8 | Free data cannot prove earnings dates were known in advance | PKJ-050 gate |
| L-9 | Intraday 5m strategies lose after costs | PKJ-008..021; `docs/strategies/research/PHASE1_REPORT.md` |
| L-10 | Shorts on daily bars lost money | PKJ-040, PKJ-045 |


## 6. Review of the PROPOSED IDs PKJ-049..061 (2026-12-08 review)

Rule applied: accept an ID only if it maps to a real research activity with a file on Windows. Decisions without a test are flagged, not accepted as research results.

| ID | Item | Status | Evidence on Windows | Review result |
|---|---|---|---|---|
| PKJ-049 | Weekly reversal 1y (V1, V2) | REJECTED | `F:\pk-research\stage2_weekly_reversal_1y\` (PREREGISTRATION.txt, out\results.json); new report `F:\pk-research\stage2_weekly_reversal_1y\REPORT_WEEKLY_REVERSAL_1Y.md` | ACCEPT (V1 -11.65% / V2 -8.23% net vs SPY +6.17%, EW +9.06%) |
| PKJ-050 | EAP earnings-announcement premium gate | BLOCKED | `F:\pk-research\stage2_earnings_premium_1y\GATE_REPORT.md` | ACCEPT (15/30 dates public before entry = 50%, gate failed; no backtest valid) |
| PKJ-051 | Turn of the month (Stage 1) | DROPPED | No test folder. Decision only (chat). Older TOM work is PKJ-039 | FLAG: decision, not research. Keep as note on PKJ-039 |
| PKJ-052 | 12-1 momentum | DEFERRED | No result. `F:\pk-research\momentum_12_1\` is an old partial run, unreviewed | FLAG: decision only |
| PKJ-053 | Low volatility | DROPPED | No result. `F:\pk-research\low_volatility\` old partial run, unreviewed | FLAG: decision only |
| PKJ-054 | S1 swing rule, 1y and 3y | REJECTED | `F:\pk-research\stage2_swing_s1s2_1y\`, `F:\pk-research\stage2_swing_s1_3y\REPORT_S1_3Y.md` (SHA256 16F781ED...) | ACCEPT (3y +22.77% net, CAGR 7.08% vs SPY +62.49%; top 5 trades = 116% of profit) |
| PKJ-055 | S2 swing rule, 1y | REJECTED | `F:\pk-research\stage2_swing_s1s2_1y\REPORT_S2*` | ACCEPT as 1y screen only (-5.08%) |
| PKJ-056 | S3 | INSUFFICIENT SIGNALS | `F:\pk-research\stage2_swing_signal_counts\REPORT.md` (7 signals) | ACCEPT |
| PKJ-057 | S4 | INSUFFICIENT SIGNALS | same report (1 signal) | ACCEPT |
| PKJ-058 | S5 | BLOCKED | Rule draft only (CV2 page). No count or data gate file | FLAG: no evidence of a test; reason for BLOCKED not in a file |
| PKJ-059 | Seasonality | CANDIDATE | Counting **in progress**: `F:\pk-research\stage1_new_edges_signal_counts\` (run separately; not touched by this work) | HOLD: no result yet |
| PKJ-060 | Overnight vs daytime | CANDIDATE | same folder | HOLD |
| PKJ-061 | Insider clusters | CANDIDATE | same folder | HOLD |

## 7. Dated updates for PKJ-025, MB2, R1, R2 (earlier results kept as history)

| ID | Earlier result (date, source) | Latest verified result (date, source) | Decision history |
|---|---|---|---|
| PKJ-025 | Dec 7-8: validated on Python holdouts A 1.64 (2308 trades), B 1.15 (2702); TV corrected-cost NVDA PF 1.291, SPY PF 2.097 (WJ PKJ-025) | 2026-12-08: simulator Jun 1-Dec 7 2026: 138 trades PF 1.22 $7,373.34; U3 81 trades PF 1.17 $744.22; U3 2007-2026: 2,413 trades PF 1.35, CAGR 2.11% (HO C2/C3). PIT S&P 100 5y: 3.91% / DD 22.1% vs SPY 11.17% / DD 18.46% = FAIL; fails with ATR-scaled slippage or 1-day delay (WJ PKJ-048, HO) | Recommended as paper config (Dec 8 am) -> simulator only; research does not support live use |
| MB2 | Dec 8 pm: PROMISING on survivor-biased 300 stocks, OOS 15.6% / DD 32.4% / PF 2.34 (WJ PKJ-043) | 2026-12-08 19:05-19:20: PIT S&P 100 5y 2.66% / DD 25.8% vs SPY 11.17% = FAIL (WJ PKJ-047, HO) | Promising -> REJECTED, dropped |
| R1 | Dec 8: holdouts A 1.92 (170), B 1.51 (224), "passed independent validation" (WJ PKJ-034) | Phase 4/5: edge comes from the SPY > SMA200 filter, not sector picks; FULL CAGR R1 8.2% / SPY-trend 8.1% / SPY 8.7%; DD 22.2 / 25.9 / 55.2% (WJ PKJ-042, `F:\pk-pine-research\phase5_r1_vs_spy\R1_VS_SPY200_REPORT.md`) | Passed -> HISTORICAL ONLY (PK) |
| R2 | Dec 8: survivor-only PF 2.52 / CAGR 42.7% (WJ PKJ-037) | PIT: PF 1.50 / CAGR 11.4%; phase 4 verdict "Fail as standalone" (WJ PKJ-037; `F:\pk-pine-research\phase4\r2_report.txt`) | Passed with caveat -> REJECTED as standalone |

## 8. Update 2026-12-08 (late evening): new-edge batch C1/C2/C3 - CLOSED

Updates the PROPOSED PKJ-059..061 rows in sections 3 and 6 (earlier rows kept as history).

| ID | Candidate | Count (frozen rules SHA256 A5044E6D...1B0474) | Test results | Status 2026-12-08 |
|---|---|---|---|---|
| PKJ-059 | C1 Same-calendar-month seasonality | 84 monthly cohorts | 1y: net -3.88% vs SPY +9.52%, EW S&P 100 +13.61%; max DD -34.2%; PF 0.99 | **REJECTED** by PK after 1y screen |
| PKJ-060 | C2 Overnight vs daytime | 84 monthly cohorts | 1y: net +13.94%, PF 1.36, max DD -15.3%. 3y: net +30.09% (CAGR 9.16%) vs SPY +67.34%, EW +66.58%; yearly vs EW -6.6, -20.1, +0.5 pts; beat EW 2 of 25 rolling 12m windows; without top 5 trades +6.2% | **REJECTED** by PK after 3y validation; no 5-year test |
| PKJ-061 | C3 Insider opportunistic cluster buys | 59 S&P 100 events (too few); S&P 500 side check 266 | not tested | **NOT TESTED** - too few signals |

Data quality passed for counting. Batch closed. Lesson: a strategy making money is not an edge unless it beats holding the market (SPY and EW S&P 100) after costs and realistic execution; no rescue by tuning; next focus is a genuinely independent stock-selection edge. Nothing approved for live trading; no production changes.

Sources: `F:\pk-research\stage1_new_edges_signal_counts_v2\REPORT.md`, `F:\pk-research\stage2_seasonality_c1_1y\REPORT_C1_1Y.md`, `F:\pk-research\stage2_overnight_c2_1y\REPORT_C2_1Y.md`, `F:\pk-research\stage2_overnight_c2_3y\REPORT_C2_3Y.md`.
