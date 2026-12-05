import 'package:flutter_test/flutter_test.dart';
import 'package:pk_live_trader_mobile/models/opportunity_facts.dart';
import 'package:pk_live_trader_mobile/models/ranked_opportunity.dart';

void main() {
  test('ranked JSON keeps the score price apart from a quote', () {
    final opp = RankedOpportunity.fromJson({
      'symbol': 'SPY',
      'regime': 'TREND_UP',
      'action': 'WATCH',
      'tone': 'GREEN',
      'badge': '',
      'maturityState': 'DEVELOPING',
      'conviction': 60,
      'convictionVelocity': 1,
      'persistenceSeconds': 40,
      'institutionalPressure': 50,
      'expansionProbability': 40,
      'dominanceScore': 70,
      'whyNow': ['live'],
      'entryZoneLabel': '—',
      'riskLabel': 'LOW',
      'emergingFast': false,
      'degrading': false,
      'updatedAt': 0,
      'evaluationPrice': 101.25,
      'priceSource': 'LAST_COMPLETED_BAR',
      'priceAsOf': '2026-12-04T15:10:00-05:00',
      'price': 109.5,
    });

    expect(opp.facts.evaluationPrice, 101.25);
    expect(opp.facts.priceSource, 'LAST_COMPLETED_BAR');
    expect(opp.facts.priceAsOf, '2026-12-04T15:10:00-05:00');
    expect(opp.facts.explicitPrice, 109.5);
  });

  test('a scanner overlay without evaluationPrice does not erase it', () {
    const ranked = OpportunityFacts(
      evaluationPrice: 101.25,
      hasEvaluationPrice: true,
      priceSource: 'LAST_COMPLETED_BAR',
      hasPriceSource: true,
      priceAsOf: '2026-12-04T15:10:00-05:00',
      hasPriceAsOf: true,
    );
    final overlaid = ranked.overlay(OpportunityFacts.fromJson({
      'priceSource': 'LIVE_TICK',
      'priceAsOf': '2026-12-04T15:12:00-05:00',
    }));
    expect(overlaid.evaluationPrice, 101.25);
    expect(overlaid.priceSource, 'LIVE_TICK');
  });
}
