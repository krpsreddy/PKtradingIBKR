import 'package:flutter_test/flutter_test.dart';
import 'package:pk_live_trader_mobile/models/mark_provenance.dart';
import 'package:pk_live_trader_mobile/models/paper_position.dart';
import 'package:pk_live_trader_mobile/models/swing_validation.dart';

void main() {
  test('undefined accuracy is not shown as 0%', () {
    final missing = SwingValidationSummary.fromJson({'overallWinRate': 0, 'signalsEvaluated': 8});
    expect(missing.accuracyText, 'Undefined');
    final flagged = SwingValidationSummary.fromJson({
      'overallWinRate': 0,
      'accuracyDefined': false,
      'accuracyDenominator': 0,
      'unresolvedSignals': 3,
      'excludedSignals': 2,
    });
    expect(flagged.accuracyText, 'Undefined');
    expect(flagged.unresolvedSignals, 3);
    expect(flagged.excludedSignals, 2);
  });

  test('a genuine 0% requires a positive denominator', () {
    final zero = SwingValidationSummary.fromJson({
      'overallWinRate': 0,
      'accuracyDefined': true,
      'accuracyDenominator': 4,
      'completedTrades': 4,
      'unresolvedSignals': 1,
      'excludedSignals': 0,
    });
    expect(zero.accuracyText, '0%');
    expect(countOrDash(zero.excludedSignals), '0');
    expect(countOrDash(null), '—');
  });

  test('LONG and SHORT accuracy stay separate', () {
    final long = SwingBucketStats.fromJson({'bucket': 'BUY_NOW', 'predictions': 2, 'winRate': 50});
    final short = SwingBucketStats.fromJson({
      'bucket': 'PUT_NOW',
      'predictions': 0,
      'winRate': 0,
      'accuracyDefined': false,
      'unresolvedSignals': 5,
    });
    expect(long.side, 'LONG');
    expect(long.accuracyText, '50%');
    expect(short.side, 'SHORT');
    expect(short.accuracyText, 'Undefined');
    expect(short.unresolvedSignals, 5);
  });

  test('live IBKR marks stay distinct from candle-close and stale marks', () {
    final live = PaperPosition.fromJson({
      'symbol': 'AAPL',
      'markSource': 'IBKR',
      'markFreshness': 'LIVE',
      'markAsOfEpochMs': 1700000000000,
      'currentPrice': 100,
      'unrealizedPnL': 0,
      'ibkrOrderId': '8841',
      'simulatedFill': false,
      'executionSource': 'IBKR',
    });
    final candle = PaperPosition.fromJson({
      'symbol': 'NVDA',
      'markSource': 'CANDLE_CLOSE',
      'markFreshness': 'LAST_BAR',
      'currentPrice': 140,
      'unrealizedPnL': 0,
      'quantity': 0,
    });
    final stale = PaperPosition.fromJson({
      'symbol': 'AMD',
      'markSource': 'IBKR',
      'markFreshness': 'STALE',
      'currentPrice': 90,
    });
    final missing = PaperPosition.fromJson({'symbol': 'MSFT', 'unrealizedPnL': null});
    expect(MarkProvenance.from(live).live, isTrue);
    expect(MarkProvenance.from(live).caption, contains('Live IBKR mark'));
    expect(live.unrealizedPnL, 0);
    expect(live.ibkrOrderId, '8841');
    expect(MarkProvenance.from(candle).candleClose, isTrue);
    expect(MarkProvenance.from(candle).live, isFalse);
    expect(candle.quantity, 0);
    expect(MarkProvenance.from(stale).stale, isTrue);
    expect(MarkProvenance.from(stale).live, isFalse);
    expect(MarkProvenance.from(missing).caption, 'Mark source unavailable');
    expect(missing.unrealizedPnL, isNull);
    expect(missing.ibkrOrderId, isNull);
  });

  test('a simulated fill is not labeled as an IBKR order', () {
    final simulated = PaperPosition.fromJson({
      'symbol': 'AAPL',
      'simulatedFill': true,
      'executionSource': 'SIMULATED',
      'orderType': 'SIM_LIMIT',
      'ibkrOrderId': '',
    });
    expect(simulated.recordKind, 'Simulated research');
    expect(simulated.ibkrOrderId!.trim().isEmpty, isTrue);
  });
}
