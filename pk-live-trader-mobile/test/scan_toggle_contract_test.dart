import 'package:flutter_test/flutter_test.dart';
import 'package:pk_live_trader_mobile/core/util/formatters.dart';
import 'package:pk_live_trader_mobile/models/paper_position.dart';
import 'package:pk_live_trader_mobile/models/runtime_controls.dart';

void main() {
  RuntimeControls sample() => const RuntimeControls(
        scanningEnabled: false,
        telegramEnabled: false,
        autoExecutionEnabled: false,
        executionMode: 'OFF',
        backgroundHydrationEnabled: true,
        backgroundHydrationPending: 0,
        killSwitchActive: false,
      );

  test('scanning response updates only scanningEnabled', () {
    final next = sample().applyConfirmed({'scanningEnabled': true});
    expect(next.scanningEnabled, isTrue);
    expect(next.telegramEnabled, isFalse);
    expect(next.autoExecutionEnabled, isFalse);
    expect(next.executionMode, 'OFF');
    expect(next.killSwitchActive, isFalse);
  });

  test('missing scanning key keeps the prior flag', () {
    final next = sample().applyConfirmed(<String, dynamic>{});
    expect(next.scanningEnabled, isFalse);
  });

  test('null P&L sums stay dashes and zero stays zero', () {
    final missing = PnlSummary.fromJson({});
    expect(formatR(missing.unrealizedSumR), '—');
    expect(formatR(missing.realizedSumR), '—');
    final zero = PnlSummary.fromJson({'unrealizedSumR': 0, 'realizedSumR': 0});
    expect(formatR(zero.unrealizedSumR), '0.000');
    expect(formatR(zero.realizedSumR), '0.000');
  });
}
