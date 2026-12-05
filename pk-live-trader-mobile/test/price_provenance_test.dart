import 'package:flutter_test/flutter_test.dart';
import 'package:pk_live_trader_mobile/core/util/price_provenance.dart';
import 'package:pk_live_trader_mobile/core/util/row_provenance.dart';
import 'package:pk_live_trader_mobile/models/opportunity_facts.dart';
import 'package:pk_live_trader_mobile/models/quote.dart';
import 'package:pk_live_trader_mobile/models/ranked_opportunity.dart';
import 'package:pk_live_trader_mobile/models/scanner_snapshot.dart';

void main() {
  final fresh = DateTime.utc(2026, 7, 15, 14, 15);
  final asOf = '2026-07-15T10:05:00-04:00';

  OpportunityFacts facts(Map<String, dynamic> json) => OpportunityFacts.fromJson(json);

  ProvenanceView viewOf(Map<String, dynamic> json, {DateTime? now, bool scannerReceived = false}) {
    return resolveOpportunityProvenance(
      facts: facts(json),
      now: now ?? fresh,
      scannerReceived: scannerReceived,
      scannerGeneratedAtMs: fresh.millisecondsSinceEpoch,
      scannerHasGeneratedAt: scannerReceived,
    );
  }

  test('Eastern time keeps the July offset and labels the zone', () {
    expect(
      EasternClock.formatInstant(DateTime.utc(2026, 7, 15, 18)),
      '2026-07-15 14:00:00 ET (America/New_York)',
    );
    expect(
      EasternClock.formatInstant(DateTime.utc(2026, 1, 15, 18)),
      '2026-01-15 13:00:00 ET (America/New_York)',
    );
    expect(
      EasternClock.formatIso('2026-07-15T10:15:00-04:00'),
      '2026-07-15 10:15:00 ET (America/New_York)',
    );
    expect(
      EasternClock.formatIso('2026-01-15T10:15:00'),
      '2026-01-15 10:15:00 ET (America/New_York)',
    );
  });

  test('LIVE_TICK inside 10 minutes is LIVE and a fresh tick', () {
    final view = viewOf({
      'priceSource': 'LIVE_TICK',
      'priceAsOf': asOf,
      'rvolLabel': '1.8x',
      'vwap': 101.2,
    });
    expect(view.badge, 'LIVE');
    expect(view.subtitle, 'Fresh tick');
    expect(view.priceTimeLabel, '2026-07-15 10:05:00 ET (America/New_York)');
    expect(view.scoreReliable, isTrue);
  });

  test('LIVE_TICK older than 10 minutes is STALE and hides the score', () {
    final view = viewOf(
      {
        'priceSource': 'LIVE_TICK',
        'priceAsOf': asOf,
        'rvolLabel': '1.8x',
        'vwap': 101.2,
      },
      now: DateTime.utc(2026, 7, 15, 14, 16),
    );
    expect(view.badge, 'STALE');
    expect(view.badge, isNot('LIVE'));
    expect(view.scoreReliable, isFalse);
  });

  test('exactly 10 minutes is still the fresh tick', () {
    final view = viewOf(
      {
        'priceSource': 'LIVE_TICK',
        'priceAsOf': asOf,
        'rvolLabel': '1.8x',
        'vwap': 101.2,
      },
      now: DateTime.utc(2026, 7, 15, 14, 15),
    );
    expect(view.badge, 'LIVE');
  });

  test('LAST_COMPLETED_BAR is the candle, not a live tick', () {
    final view = viewOf({
      'priceSource': 'LAST_COMPLETED_BAR',
      'priceAsOf': asOf,
      'rvolLabel': '2x',
      'vwap': 50,
    });
    expect(view.badge, 'LAST COMPLETED BAR');
    expect(view.subtitle, 'Last completed candle');
    expect(view.scoreReliable, isTrue);
  });

  test('an old last completed bar is STALE', () {
    final view = viewOf(
      {
        'priceSource': 'LAST_COMPLETED_BAR',
        'priceAsOf': '2026-07-15T09:00:00-04:00',
        'rvolLabel': '2x',
        'vwap': 50,
      },
      now: fresh,
    );
    expect(view.badge, 'STALE');
    expect(view.subtitle, 'Last completed candle is too old');
  });

  test('dataFreshness LIVE without priceSource is not LIVE', () {
    final view = viewOf({
      'dataFreshness': 'LIVE',
      'rvolLabel': '2x',
      'vwap': 50,
    });
    expect(view.badge, 'SOURCE UNKNOWN');
    expect(view.badge, isNot('LIVE'));
    expect(view.issues, contains('Price source not in this response'));
    expect(view.scoreReliable, isFalse);
  });

  test('a null priceSource is missing price, not a live tick', () {
    final view = viewOf({
      'priceSource': null,
      'priceAsOf': null,
    });
    expect(view.badge, 'NO PRICE');
    expect(view.issues, contains('Price missing'));
    expect(view.issues, contains('Price time missing'));
    expect(view.scoreReliable, isFalse);
  });

  test('NONE is missing price', () {
    final view = viewOf({
      'priceSource': 'NONE',
      'priceAsOf': null,
      'rvolLabel': '1.2x',
      'vwap': 10,
    });
    expect(view.badge, 'NO PRICE');
    expect(view.issues, contains('Price missing'));
    expect(view.scoreReliable, isFalse);
  });

  test('explicit historical is HISTORICAL even when a tick label is absent', () {
    final view = viewOf({
      'historical': true,
      'priceSource': 'LAST_COMPLETED_BAR',
      'priceAsOf': asOf,
      'rvolLabel': '1.2x',
      'vwap': 10,
    });
    expect(view.badge, 'HISTORICAL');
    expect(view.subtitle, 'Historical as-of');
    expect(view.scoreReliable, isFalse);
  });

  test('priceSource HISTORICAL is historical and is not guessed from the field name priceAsOf', () {
    final namedOnly = viewOf({
      'priceSource': 'LIVE_TICK',
      'priceAsOf': asOf,
      'rvolLabel': '1.2x',
      'vwap': 10,
    });
    expect(namedOnly.badge, 'LIVE');

    final marked = viewOf({
      'priceSource': 'HISTORICAL',
      'priceAsOf': asOf,
    });
    expect(marked.badge, 'HISTORICAL');
  });

  test('missing RVOL, VWAP, history, and an incomplete session block the score', () {
    final view = viewOf({
      'priceSource': 'LIVE_TICK',
      'priceAsOf': asOf,
      'rvolLabel': '—',
      'vwap': null,
      'historyBars': 12,
      'sessionStatus': 'INCOMPLETE',
    });
    expect(view.issues, contains('RVOL missing'));
    expect(view.issues, contains('VWAP missing'));
    expect(view.issues, contains('Not enough price history'));
    expect(view.issues, contains('Session incomplete'));
    expect(view.scoreReliable, isFalse);
  });

  test('VWAP omitted from the payload is not treated as present', () {
    final view = viewOf({
      'priceSource': 'LIVE_TICK',
      'priceAsOf': asOf,
      'rvolLabel': '1.4x',
    });
    expect(view.issues, contains('VWAP not in this response'));
    expect(view.scoreReliable, isFalse);
  });

  test('a ranked rvol of 1.0 does not override an explicit missing label', () {
    final view = viewOf({
      'priceSource': 'LIVE_TICK',
      'priceAsOf': asOf,
      'rvolLabel': '—',
      'rvol': 1.0,
      'vwap': 10,
    });
    expect(view.issues, contains('RVOL missing'));
    expect(view.scoreReliable, isFalse);
  });

  test('market closed and a stale scanner response are visible', () {
    final generated = fresh.subtract(const Duration(seconds: 13)).millisecondsSinceEpoch;
    final view = resolveOpportunityProvenance(
      facts: facts({
        'priceSource': 'LIVE_TICK',
        'priceAsOf': asOf,
        'rvolLabel': '1.4x',
        'vwap': 10,
        'windowLabel': 'CLOSED',
      }),
      now: fresh,
      scannerReceived: true,
      scannerGeneratedAtMs: generated,
      scannerHasGeneratedAt: true,
    );
    expect(view.marketClosed, isTrue);
    expect(view.issues, contains('Market closed'));
    expect(view.scannerResponseStale, isTrue);
    expect(view.issues, contains('Scanner response stale'));
    expect(view.scoreReliable, isFalse);
  });

  test('exclusion and unscored codes are readable', () {
    expect(readableCode('BLOCK'), 'Blocked');
    expect(readableCode('INSUFFICIENT_HISTORY'), 'Not enough price history');
    expect(readableCode('FOO_BAR'), 'Foo bar');
    final view = viewOf({
      'priceSource': 'NONE',
      'suppressionLevel': 'BLOCK',
      'deteriorationLevel': 'HEALTHY',
      'exclusionReason': 'NO_VWAP',
      'unscoredReason': 'INCOMPLETE_SESSION',
      'reasons': ['FOO_BAR'],
    });
    expect(view.reasons, contains('Long suppression: Blocked'));
    expect(view.reasons, isNot(contains('Deterioration: Healthy')));
    expect(view.reasons, contains('Excluded: VWAP missing'));
    expect(view.reasons, contains('Not scored: Session incomplete'));
    expect(view.reasons, contains('Foo bar'));
  });

  test('ranked JSON does not invent priceSource, and the scanner snapshot does parse it', () {
    final ranked = RankedOpportunity.fromJson({
      'symbol': 'AAPL',
      'dataFreshness': 'LIVE',
      'conviction': 80,
    });
    expect(ranked.facts.hasPriceSource, isFalse);
    expect(ranked.facts.dataFreshness, 'LIVE');

    final snap = ScannerSnapshot.fromJson({
      'generatedAt': fresh.millisecondsSinceEpoch,
      'opportunities': [
        {
          'symbol': 'AAPL',
          'priceSource': 'LAST_COMPLETED_BAR',
          'priceAsOf': asOf,
          'rvolLabel': '3.0x',
          'vwap': 190.5,
          'windowLabel': 'MORNING',
        },
      ],
    });
    final merged = provenanceForOpportunity(
      opp: ranked,
      scanner: snap,
      now: fresh,
    );
    expect(merged.badge, 'LAST COMPLETED BAR');
    expect(merged.subtitle, 'Last completed candle');
    expect(merged.scoreReliable, isTrue);
  });

  test('snapshot mode historical is honored and a plain priceAsOf is not', () {
    final ranked = RankedOpportunity.fromJson({'symbol': 'MSFT', 'conviction': 10});
    final snap = ScannerSnapshot.fromJson({
      'mode': 'historical',
      'generatedAt': fresh.millisecondsSinceEpoch,
      'opportunities': [
        {
          'symbol': 'MSFT',
          'priceSource': 'LAST_COMPLETED_BAR',
          'priceAsOf': asOf,
          'rvolLabel': '1.1x',
          'vwap': 20,
        },
      ],
    });
    final view = provenanceForOpportunity(opp: ranked, scanner: snap, quote: null, now: fresh);
    expect(view.badge, 'HISTORICAL');
    expect(view.issues, contains('Quote price missing'));
  });

  test('quote delay is not promoted to a live tick', () {
    final ranked = RankedOpportunity.fromJson({
      'symbol': 'NVDA',
      'priceSource': 'LIVE_TICK',
      'priceAsOf': asOf,
      'rvolLabel': '2.2x',
      'vwap': 400,
    });
    final view = provenanceForOpportunity(
      opp: ranked,
      quote: const SymbolQuote(
        price: 401.25,
        change: 1,
        changePercent: 0.25,
        stale: true,
        timestamp: 1784124300,
      ),
      now: fresh,
    );
    expect(view.badge, 'LIVE');
    expect(view.issues, contains('Quote delayed'));
    expect(view.quoteTickLabel, contains('ET (America/New_York)'));
  });

  test('dataFreshness STALE overrides a fresh LIVE_TICK', () {
    final view = viewOf({
      'priceSource': 'LIVE_TICK',
      'priceAsOf': asOf,
      'dataFreshness': 'STALE',
      'rvolLabel': '1.2x',
      'vwap': 10,
    });
    expect(view.badge, 'STALE');
  });
}
