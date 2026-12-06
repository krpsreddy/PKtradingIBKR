import 'package:flutter_test/flutter_test.dart';
import 'package:pk_live_trader_mobile/core/util/formatters.dart';
import 'package:pk_live_trader_mobile/models/live_trader_snapshot.dart';
import 'package:pk_live_trader_mobile/models/paper_position.dart';
import 'package:pk_live_trader_mobile/models/ranked_opportunity.dart';

void main() {
  test('simulated and IBKR positions stay distinct', () {
    final simulated = PaperPosition.fromJson({
      'symbol': 'AAPL',
      'orderType': 'SIM_LIMIT',
      'simulatedFill': true,
    });
    final ibkr = PaperPosition.fromJson({
      'symbol': 'NVDA',
      'executionSource': 'IBKR',
      'ibkrOrderId': '99',
    });
    final blank = PaperPosition.fromJson({'symbol': 'MSFT'});
    expect(simulated.recordKind, 'Simulated research');
    expect(ibkr.recordKind, 'IBKR paper');
    expect(blank.recordKind, isNull);
  });

  test('unavailable P&L stays blank and an available zero stays zero', () {
    expect(dashboardNumber(null, 'UNAVAILABLE', formatR), '—');
    expect(dashboardNumber(0, 'UNAVAILABLE', formatR), '—');
    expect(dashboardNumber(0, 'AVAILABLE', formatR), '0.000');
    expect(dashboardNumber(null, null, formatR), '—');
  });

  test('snapshot status and provenance fields parse without inventing VWAP', () {
    final snap = LiveTraderSnapshot.fromJson({
      'snapshotStatus': 'UNAVAILABLE',
      'pnl': {'realizedSumR': 0},
    });
    expect(snap.pnl.snapshotStatus, 'UNAVAILABLE');
    expect(snap.pnl.realizedSumR, 0);

    final opp = RankedOpportunity.fromJson({
      'symbol': 'CSCO',
      'rvol': 1.4,
      'rvolStatus': 'AVAILABLE',
      'vwapStatus': 'VWAP_UNAVAILABLE',
      'vwapReason': 'NO_SESSION_BARS',
      'priceSource': 'LAST_COMPLETED_BAR',
      'quoteFreshness': 'DELAYED',
      'dataFreshness': 'LAST_SESSION_CLOSE',
    });
    expect(opp.rvolStatus, 'AVAILABLE');
    expect(opp.vwap, isNull);
    expect(opp.vwapStatus, 'VWAP_UNAVAILABLE');
    expect(opp.priceSource, 'LAST_COMPLETED_BAR');
    expect(opp.quoteFreshness, 'DELAYED');
    expect(opp.dataFreshness, 'LAST_SESSION_CLOSE');
    expect(opp.sessionFreshnessLabel, 'LAST_SESSION_CLOSE');
  });

  test('null RVOL stays null and display freshness wins', () {
    final opp = RankedOpportunity.fromJson({
      'symbol': 'NVDA',
      'rvol': null,
      'rvolStatus': 'INSUFFICIENT_HISTORY',
      'dataFreshness': 'STALE',
      'displayFreshness': 'LAST_SESSION_CLOSE',
      'executionFreshness': 'STALE',
      'quoteFreshness': 'MISSING',
      'vwapStatus': 'VWAP_UNAVAILABLE',
      'vwapReason': 'NO_BARS',
      'marketClosed': true,
    });
    expect(opp.rvol, isNull);
    expect(opp.rvolStatus, 'INSUFFICIENT_HISTORY');
    expect(opp.sessionFreshnessLabel, 'LAST_SESSION_CLOSE');
    expect(opp.executionFreshness, 'STALE');
    expect(opp.marketClosed, isTrue);
    expect(opp.vwap, isNull);
  });

  test('entry-price fraction stays distinct from R', () {
    expect(
      excursionCaption('Avg favorable', 'ENTRY_PRICE_FRACTION'),
      'Avg favorable (entry-price fraction)',
    );
    expect(excursionCaption('Avg favorable', 'R'), 'Avg favorable (R)');
  });

  test('a closed session does not paint a flat move as live', () {
    final closed = sessionMoveLabel(
      changePercent: 0,
      marketClosed: true,
      freshness: 'STALE',
    );
    expect(closed.live, isFalse);
    expect(closed.lastSession, isTrue);
    expect(closed.text, 'Market closed');

    final lastSession = sessionMoveLabel(
      changePercent: 1.2,
      marketClosed: null,
      freshness: 'LAST_SESSION_CLOSE',
    );
    expect(lastSession.live, isFalse);
    expect(lastSession.lastSession, isTrue);
    expect(lastSession.text, 'Last session +1.20%');

    final live = sessionMoveLabel(
      changePercent: 0,
      marketClosed: false,
      freshness: 'CURRENT',
    );
    expect(live.live, isTrue);
    expect(live.text, '0.00%');

    final staleFlat = sessionMoveLabel(
      changePercent: 0,
      marketClosed: null,
      freshness: 'STALE',
    );
    expect(staleFlat.live, isFalse);
    expect(staleFlat.lastSession, isFalse);
    expect(staleFlat.text, 'STALE');

    final staleMove = sessionMoveLabel(
      changePercent: -2.11,
      marketClosed: null,
      freshness: 'STALE',
    );
    expect(staleMove.live, isFalse);
    expect(staleMove.text, 'STALE -2.11%');

    final missing = sessionMoveLabel(
      changePercent: 1,
      marketClosed: null,
      freshness: '',
    );
    expect(missing.live, isFalse);
    expect(missing.lastSession, isFalse);
    expect(missing.text, 'Not live +1.00%');
  });
}
