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
  });

  test('entry-price fraction stays distinct from R', () {
    expect(
      excursionCaption('Avg favorable', 'ENTRY_PRICE_FRACTION'),
      'Avg favorable (entry-price fraction)',
    );
    expect(excursionCaption('Avg favorable', 'R'), 'Avg favorable (R)');
  });
}
