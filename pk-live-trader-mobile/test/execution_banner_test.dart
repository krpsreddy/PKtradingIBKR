import 'package:flutter_test/flutter_test.dart';
import 'package:pk_live_trader_mobile/models/live_trader_snapshot.dart';
import 'package:pk_live_trader_mobile/widgets/execution_mode_banner.dart';

void main() {
  test('blocked paper policy is not shown as IBKR paper execution', () {
    final copy = executionBannerCopy(const PaperStatus(
      mode: 'OFF',
      ibkrConnected: false,
      safetyAllowed: false,
      safetyReason: 'IBKR gateway not connected',
      executionPolicyLabel: 'IBKR_PAPER_EXECUTION',
      simulatedFillsOnly: false,
    ));
    expect(copy.tone, ExecutionBannerTone.blocked);
    expect(copy.label, 'EXECUTION BLOCKED');
    expect(copy.detail, 'IBKR gateway not connected');
    expect(copy.label.contains('IBKR PAPER'), isFalse);
  });

  test('internal simulation stays distinct from IBKR paper', () {
    final copy = executionBannerCopy(const PaperStatus(
      mode: 'PAPER_RESEARCH',
      ibkrConnected: false,
      safetyAllowed: true,
      executionPolicyLabel: 'SIMULATION_MODE',
      simulatedFillsOnly: true,
    ));
    expect(copy.tone, ExecutionBannerTone.simulation);
    expect(copy.label, 'INTERNAL SIMULATION');
  });

  test('green IBKR paper requires a connected allowed paper mode', () {
    final copy = executionBannerCopy(const PaperStatus(
      mode: 'PAPER',
      ibkrConnected: true,
      safetyAllowed: true,
      executionPolicyLabel: 'IBKR_PAPER_EXECUTION',
    ));
    expect(copy.tone, ExecutionBannerTone.paper);
    expect(copy.label, 'IBKR PAPER EXECUTION');
  });
}
