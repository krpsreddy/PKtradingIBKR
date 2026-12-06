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

  test('a missing runtime payload does not turn SCAN or PUT ASSIST on', () {
    final parsed = RuntimeControls.fromJson(<String, dynamic>{});
    expect(parsed.scanningEnabled, isFalse);
    expect(parsed.bearishAssistMode, 'LONG_ONLY');
    expect(parsed.putAssistEnabled, isFalse);
    expect(parsed.reportedOnOff('scanningEnabled'), '—');
    expect(parsed.reportedPutAssist(), '—');
    expect(parsed.reportedOnOff('backgroundHydrationEnabled'), '—');
    expect(parsed.backgroundHydrationEnabled, isFalse);
  });

  test('LONG_ONLY is off and LONG_PLUS_PUT_ASSIST is on', () {
    final off = RuntimeControls.fromJson({'bearishAssistMode': 'LONG_ONLY', 'scanningEnabled': false});
    final on = RuntimeControls.fromJson({
      'bearishAssistMode': 'LONG_PLUS_PUT_ASSIST',
      'scanningEnabled': false,
    });
    expect(off.putAssistEnabled, isFalse);
    expect(on.putAssistEnabled, isTrue);
  });

  test('null P&L sums stay dashes and zero stays zero', () {
    final missing = PnlSummary.fromJson({});
    expect(formatR(missing.unrealizedSumR), '—');
    expect(formatR(missing.realizedSumR), '—');
    final zero = PnlSummary.fromJson({'unrealizedSumR': 0, 'realizedSumR': 0});
    expect(formatR(zero.unrealizedSumR), '0.000');
    expect(formatR(zero.realizedSumR), '0.000');
    final unavailable = PnlSummary.fromJson({'snapshotStatus': 'UNAVAILABLE'});
    expect(unavailable.openPositions, isNull);
    expect(unavailable.closedToday, isNull);
  });
}
