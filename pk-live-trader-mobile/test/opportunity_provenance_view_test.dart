import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:pk_live_trader_mobile/core/theme/pk_theme.dart';
import 'package:pk_live_trader_mobile/core/util/price_provenance.dart';
import 'package:pk_live_trader_mobile/models/ranked_opportunity.dart';
import 'package:pk_live_trader_mobile/widgets/opportunity_row.dart';

void main() {
  const now = '2026-07-15T10:05:00-04:00';

  RankedOpportunity opp(Map<String, dynamic> extra) {
    return RankedOpportunity.fromJson({
      'symbol': 'AAPL',
      'regime': 'EARLY_CONTINUATION',
      'action': 'ENTER',
      'tone': 'GREEN',
      'maturityState': 'CONFIRMED',
      'conviction': 81,
      'convictionVelocity': 4,
      'persistenceSeconds': 30,
      'dominanceScore': 88,
      'whyNow': ['INSUFFICIENT_HISTORY'],
      ...extra,
    });
  }

  Future<void> pumpCard(WidgetTester tester, RankedOpportunity row, ProvenanceView view) async {
    tester.view.physicalSize = const Size(320, 900);
    tester.view.devicePixelRatio = 1;
    addTearDown(tester.view.resetPhysicalSize);
    addTearDown(tester.view.resetDevicePixelRatio);
    await tester.pumpWidget(
      MaterialApp(
        theme: PkTheme.dark(),
        home: Scaffold(
          body: ListView(
            children: [
              OpportunityCardBody(
                opp: row,
                rank: 1,
                priceText: 'Price unavailable',
                pctText: '—',
                priceUp: true,
                provenance: view,
              ),
            ],
          ),
        ),
      ),
    );
    expect(tester.takeException(), isNull);
  }

  testWidgets('list row shows a fresh tick and the Eastern timestamp', (tester) async {
    final row = opp({
      'priceSource': 'LIVE_TICK',
      'priceAsOf': now,
      'rvolLabel': '1.5x',
      'vwap': 190,
      'whyNow': <String>[],
    });
    final view = resolveOpportunityProvenance(facts: row.facts, now: DateTime.utc(2026, 7, 15, 14, 10));
    await pumpCard(tester, row, view);
    expect(find.text('LIVE'), findsOneWidget);
    expect(find.text('Fresh tick'), findsOneWidget);
    expect(find.text('2026-07-15 10:05:00 ET (America/New_York)'), findsOneWidget);
    expect(find.text('C81'), findsOneWidget);
    expect(find.text('Score unavailable'), findsNothing);
    expect(find.textContaining('LIVE SCANNER'), findsNothing);
  });

  testWidgets('missing RVOL hides the numeric score on a narrow row', (tester) async {
    final row = opp({
      'priceSource': 'LAST_COMPLETED_BAR',
      'priceAsOf': now,
      'rvolLabel': '—',
      'vwap': 190,
      'exclusionReason': 'BLOCK',
    });
    final view = resolveOpportunityProvenance(facts: row.facts, now: DateTime.utc(2026, 7, 15, 14, 10));
    await pumpCard(tester, row, view);
    expect(find.text('LAST COMPLETED BAR'), findsOneWidget);
    expect(find.text('Last completed candle'), findsOneWidget);
    expect(find.text('LIVE'), findsNothing);
    expect(find.text('RVOL missing'), findsOneWidget);
    expect(find.text('Score unavailable'), findsOneWidget);
    expect(find.text('C81'), findsNothing);
    expect(find.text('D88'), findsNothing);
    expect(find.text('Excluded: Blocked'), findsOneWidget);
    expect(find.text('Not enough price history'), findsWidgets);
    expect(find.text('Price unavailable'), findsOneWidget);
  });

  testWidgets('a successful-looking payload without priceSource is not labeled LIVE', (tester) async {
    final row = opp({'dataFreshness': 'LIVE', 'conviction': 90});
    final view = resolveOpportunityProvenance(facts: row.facts, now: DateTime.utc(2026, 7, 15, 14, 10));
    await pumpCard(tester, row, view);
    expect(find.text('LIVE'), findsNothing);
    expect(find.text('SOURCE UNKNOWN'), findsOneWidget);
    expect(find.text('Price source not in this response'), findsOneWidget);
    expect(find.text('Score unavailable'), findsOneWidget);
  });
}
