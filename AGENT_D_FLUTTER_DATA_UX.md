# Agent D — Flutter scanner price source and missing data

Worktree: `C:\Users\Purushotham\intraday_recovery_backfill\ws_d_flutter`  
Branch: `agent-d-flutter-data-ux`  
Base: `6006c6f23530d61faca51ce937c8ac9cb7362dec`  
App: `pk-live-trader-mobile` only. No Java, no deploy, no IBKR, no production database, no push.

Production baseline was not touched: PID 7208, port 8180, JAR SHA-256 `3C41C29B49928EDBB9A52DCB322DF203FD1A89C42E2A9773E8D43C02844076CC`.

## Data-flow audit

```
ScannerOpportunityDto
  priceSource: LIVE_TICK | LAST_COMPLETED_BAR | NONE | null
  priceAsOf: ISO-8601 America/New_York, or null
        |
        +-- GET /api/live-scanner/snapshot
        |     (and /api/live-scanner/opportunities)
        |     Flutter did not call this. AppConfig.scannerInterval (4s) was unused.
        |
        +-- LiveTraderRankingService.fromScanner
              drops priceSource and priceAsOf
              |
              RankedOpportunityDto  (tier1 / snapshot)
              GET /api/live-trader/tier1
              GET /api/live-trader/snapshot
                    |
                    RankedOpportunity.fromJson
                    did not read priceSource or priceAsOf
                    |
                    ScannerScreen + TraderScreen
                    OpportunityRow + DominantHeroCard
                    price number from a different call: GET /api/quotes
```

Confirmed gap before this change: `RankedOpportunity` had symbol, regime, scores, `whyNow`, and `updatedAt` only. `updatedAt` is not the price time. `SymbolQuote.stale` is the quote-feed flag. Nothing in the Flutter models read `priceSource` or `priceAsOf`. The scanner header said `LIVE SCANNER` even when the payload had no live tick.

Separate quote path, unchanged as a source of LIVE:

`GET /api/quotes` → `SymbolQuote` (`price`, `changePercent`, `stale`, `timestamp` in epoch seconds). `QuoteCache` sets `quoteDelayed` when any quote is stale or the fetch fails. That flag is not `priceSource`.

## What the UI does now

The app polls `GET /api/live-scanner/snapshot` on the existing 4-second scanner interval and merges that card onto the ranked row with the same symbol. If tier1 JSON itself contains `priceSource` / `priceAsOf`, those keys are kept. A missing key is not filled in. A 200 response is not treated as LIVE.

Badge rules:

| Payload | Badge | Subtitle |
| --- | --- | --- |
| `priceSource == LIVE_TICK`, parseable `priceAsOf`, age ≤ 10 minutes, freshness not STALE/DELAYED | LIVE | Fresh tick |
| `priceSource == LAST_COMPLETED_BAR`, parseable time, age ≤ 10 minutes, freshness not STALE/DELAYED | LAST COMPLETED BAR | Last completed candle |
| `historical: true`, `mode` / `priceSource` / `priceKind` of `HISTORICAL`, `HISTORICAL_AS_OF`, or `AS_OF` | HISTORICAL | Historical as-of |
| LIVE_TICK or last bar older than 10 minutes, or `dataFreshness` of STALE or DELAYED | STALE | Too old / marked stale or delayed |
| `priceSource` NONE or null | NO PRICE | Scanner has no price |
| LIVE_TICK or last bar with no parseable `priceAsOf` | TIME MISSING | Source was sent without a bar time |
| key absent | SOURCE UNKNOWN | Price source not in this response |

`dataFreshness: LIVE` does not produce the LIVE badge.

`priceAsOf` is shown as `yyyy-MM-dd HH:mm:ss ET (America/New_York)`. A value with `Z` or a numeric offset is converted to Eastern. A value with no offset is read as Eastern wall time. The zone label is always printed. `updatedAt` is not shown as the price time.

The dollar and percent stay on the quote feed and are labeled `Quote feed`. A non-positive or null quote price is `Price unavailable`, not `$0.00`. `quote.stale` still shows `DELAYED` on the hero and a `Quote delayed` chip. That chip does not change a real LIVE_TICK into LIVE, and it does not invent LIVE.

Chips, when the payload says so: Price missing, Price time missing, Quote price missing, Quote delayed, RVOL missing, RVOL not in this response, VWAP missing, VWAP not in this response, Not enough price history, Session incomplete, Market closed, Scanner response stale.

A scanner snapshot older than 12 seconds, or a received snapshot with no `generatedAt`, shows `Scanner response stale` on the trader and scanner screens. `windowLabel` / `sessionStatus` / `marketClosed` of CLOSED shows `Market closed`.

Conviction, dominance, velocity, the DOMINANT badge, and the pressure bar are replaced with **Score unavailable** unless all of these hold:

- badge is LIVE or LAST COMPLETED BAR
- RVOL is present (label such as `1.8x`, or a positive `rvol` when the label is absent)
- VWAP is an explicit number greater than 0
- history is not flagged short and `historyBars` is not under 50
- session is not INCOMPLETE or PARTIAL
- market is not closed
- the scanner snapshot is not stale

An explicit missing label wins over a number. `rvolLabel: "—"` with `rvol: 1.0` is missing RVOL.

Codes already on the payload are shown in words. Examples: `BLOCK` → `Long suppression: Blocked`, `NO_VWAP` → `Excluded: VWAP missing`, `INCOMPLETE_SESSION` → `Not scored: Session incomplete`, `FOO_BAR` → `Foo bar`. `NONE`, `HEALTHY`, and `NEUTRAL` are not shown as problems. The list and the hero use wrapping chips so a 320-wide screen does not need a horizontal scroll for the badge, time, or reasons.

## Current vs proposed UI

Current list row: symbol, rank, quote price, percent, `C` `P` `V` `D`, maturity, regime. No source, no time, no missing-input state. Hero: same scores, plus a yellow `DELAYED` box only when `quote.stale` is true. Header: `LIVE SCANNER`.

Proposed list row and hero: the same identity line, the quote number labeled `Quote feed`, then the source badge and subtitle (fresh tick vs last completed candle), then the Eastern timestamp, then chips for missing inputs and readable exclusion reasons. When the score inputs are missing or the price is not a current tick or completed bar, the numbers are replaced by `Score unavailable`. Rank order is still the backend dominance order. Header on the scanner tab: `SCANNER`.

## Missing fields the UI can and cannot see

The scanner card JSON that Flutter can read today, on the regime-v3 contract:

- Present: `priceSource`, `priceAsOf`, `rvolLabel` (`—` when relative volume is null or ≤ 0), `windowLabel` (`CLOSED`, `PRE-RTH`, `OPENING`, `MORNING`, `MIDDAY`, `AFTERNOON`), bearish `suppressionLevel` and `deteriorationLevel`.
- Not on the card: numeric price, VWAP, bar count, session completeness, an exclusion/unscored list, and a historical-mode flag.

Tier1 ranked JSON on this worktree's Java does not include `priceSource` or `priceAsOf`. The newer regime-v3 ranked record adds `dataFreshness`, `rvol`, and `lastTickMs`, and still omits `priceSource` and `priceAsOf`.

## Backend defects (not fixed)

1. `LiveTraderRankingService.fromScanner` and `LiveTraderOpportunityEnricher` copy scanner fields into `RankedOpportunityDto` and drop `priceSource` and `priceAsOf`. `/api/live-trader/tier1` cannot tell a tick from a completed bar.
2. `LiveTraderOpportunityEnricher.freshness` returns `LIVE` when the eval is under 15 seconds and the symbol update is under 8 seconds. It never reads `priceSource`. `DELAYED` and `STALE` are the other values. Flutter does not trust `LIVE` from this field.
3. The same enricher parses RVOL only when `rvolLabel` contains `x`. Otherwise it stores `1.0`, including when the label is `—`. A ranked-only payload can hide a missing RVOL. Flutter trusts `rvolLabel` when that key exists.
4. `ScannerOpportunityDto` has provenance and no price number and no VWAP. The on-screen dollar is still the quote feed, which can be a different print from the bar that supplied `priceSource`.
5. Indicator history under 50 bars and incomplete session state stay inside `IntradaySessionBars` / `ScanInputHydrator`. They are not fields on the opportunity. The UI can show them only when a key or a reason code actually arrives (`historyBars`, `insufficientHistory`, `sessionStatus`, `INSUFFICIENT_HISTORY`, `INCOMPLETE_SESSION`).
6. `GET /api/scanner/opportunities?mode=historical` is not labeled historical on the DTO. `ScannerOpportunityDto.base` sets `priceSource` to `NONE` and `priceAsOf` to null. Flutter will not print HISTORICAL for that response unless the JSON itself carries `mode`, `historical`, or an as-of token. The live snapshot used by the app does not send `mode`.
7. There is no exclusion or unscored list on the scanner card. Audit penalty codes stay off this payload. `suppressionLevel` and `deteriorationLevel` are the codes the newer card does send. Flutter renders those when they are not `NONE` or `HEALTHY`.
8. `LiveQuoteService` uses an 8-second tick threshold (`STALE_MS = 8_000`) and can fall back to the last candle close while still returning a price. That clock is not `priceAsOf`. The quote `timestamp` is epoch seconds of the tick, or "now" when the tick time is missing.

## Assumptions and limitations

- The Flutter app had no numeric price-age threshold. Quote staleness is a boolean from the 8-second tick rule. `priceAsOf` is a bar-open time. The scanner emits `LIVE_TICK` only when that open is within 10 minutes (`ScanInputHydrator.LIVE_BAR_MAX_AGE_MIN`). The UI uses that same 10-minute bound: older than 10 minutes is STALE instead of LIVE or LAST COMPLETED BAR. Exactly 10 minutes stays fresh.
- Scanner-response staleness is 12 seconds, matching `requestRefreshIfStale(12_000)` on the tier1 path. The ops monitor warns at 10 seconds. The banner uses 12 seconds.
- A reliable score requires an explicit positive VWAP field. The current scanner JSON does not have one, so scores stay unavailable until a payload includes VWAP, even when the tick, time, and RVOL are good. The chip says `VWAP not in this response`.
- Eastern time is computed in the app (US DST: second Sunday in March 07:00 UTC through first Sunday in November 06:00 UTC). No timezone package was added. The ambiguous fallback hour prefers the daylight instant when that instant is still in DST.
- Rank order still uses the backend dominance value while the number is hidden.
- Tests were not executed. `flutter` and `dart` are not on PATH. A search under the user profile and common SDK roots did not find `flutter.bat`.

## Tests

Not run. No pass/fail count.

- `pk-live-trader-mobile/test/price_provenance_test.dart` — source mapping, Eastern formatting, 10-minute boundary, missing RVOL/VWAP/history/session, historical only when explicit, exclusion codes, snapshot merge.
- `pk-live-trader-mobile/test/opportunity_provenance_view_test.dart` — narrow (320) row: LIVE vs last completed candle, score hidden when RVOL is missing, no LIVE badge when `priceSource` is absent.
- Existing `test/widget_test.dart` was not run either.

Command that could not be started: `flutter test` in `pk-live-trader-mobile`.
