import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../core/theme/pk_theme.dart';
import '../../core/util/list_padding.dart';
import '../../models/broker_profile.dart';
import '../../models/runtime_controls.dart';
import '../../models/trading_readiness.dart';
import '../../services/polling/broker_repository.dart';
import '../../services/polling/live_trader_repository.dart';
import '../../services/polling/monitor_repository.dart';
import '../../widgets/backend_connection_panel.dart';
import '../../widgets/broker_status_panel.dart';
import '../../widgets/position_card.dart';
import '../../widgets/integrity_badge.dart';
import '../../widgets/current_position_slot_card.dart';
import '../../widgets/missed_opportunities_panel.dart';
import '../../widgets/execution_mode_banner.dart';
import '../../widgets/paper_execution_status_card.dart';
import '../../widgets/runtime_controls_panel.dart';
import '../../widgets/false_negative_outcomes_panel.dart';
import '../../widgets/scanner_health_panel.dart';
import '../../widgets/trading_readiness_card.dart';
import '../../widgets/strategy_health_panel.dart';
import '../../widgets/stream_utilization_panel.dart';
import '../swing/swing_validation_screen.dart';

/// System health + paper execution + telemetry + swing model diagnostics.
class MonitorScreen extends ConsumerWidget {
  const MonitorScreen({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final mon = ref.watch(monitorProvider);
    final readiness = mon.tradingReadiness ??
        (mon.ops != null ? TradingReadiness.fromOperationalMonitor(mon.ops!) : null);
    final paper = ref.watch(liveTerminalProvider).snapshot?.paperStatus;
    final rt = ref.watch(liveTerminalProvider).runtime;
    final broker = ref.watch(brokerConnectionProvider).status;
    final ops = mon.ops;

    return ListView(
      padding: screenListPadding(context),
      children: [
        const _SectionTitle('Active strategy and platform health'),
        const SizedBox(height: 6),
        const StrategyHealthPanel(),
        const SizedBox(height: 16),
        const _SectionTitle('Runtime'),
        const SizedBox(height: 6),
        _RuntimeBoard(runtime: rt),
        const SizedBox(height: 16),
        const _SectionTitle('Broker connectivity'),
        const SizedBox(height: 4),
        const Text(
          'Broker profile is the IBKR connection. It is separate from execution mode.',
          style: TextStyle(fontSize: 11, height: 1.3, color: PkTheme.muted),
        ),
        const SizedBox(height: 8),
        const BackendConnectionPanel(),
        const SizedBox(height: 8),
        const BrokerStatusPanel(),
        const SizedBox(height: 16),
        const _SectionTitle('Execution eligibility'),
        const SizedBox(height: 6),
        _InfoRow('Execution mode', rt?.reportedText('executionMode') ?? '—'),
        _InfoRow('Broker profile', broker?.mode ?? '—'),
        _InfoRow('Broker link', broker == null ? '—' : (broker.connected ? 'Connected' : 'Offline')),
        const SizedBox(height: 8),
        ExecutionModeBanner(paperStatus: paper),
        if (paper?.safetyReason != null && paper!.safetyReason!.trim().isNotEmpty) ...[
          const SizedBox(height: 6),
          Text(
            'Blocked because: ${paper.safetyReason}',
            style: const TextStyle(fontSize: 12, height: 1.3, color: PkTheme.red),
          ),
        ],
        const SizedBox(height: 16),
        const _SectionTitle('Safety controls'),
        const SizedBox(height: 4),
        const Text(
          'These switches send runtime updates. The states above are the last payload.',
          style: TextStyle(fontSize: 11, height: 1.3, color: PkTheme.muted),
        ),
        const SizedBox(height: 8),
        const RuntimeControlsPanel(),
        const SizedBox(height: 16),
        TradingReadinessCard(
          readiness: readiness,
          loading: mon.loading && readiness == null,
          error: mon.error != null && readiness == null ? mon.error : null,
        ),
        const SizedBox(height: 12),
        const Text('PAPER EXECUTION STATUS', style: TextStyle(fontSize: 11, fontWeight: FontWeight.w700, color: PkTheme.muted, letterSpacing: 1.2)),
        const SizedBox(height: 8),
        PaperExecutionStatusCard(readiness: mon.executionReadiness),
        const SizedBox(height: 12),
        CurrentPositionSlotCard(slot: mon.currentPositionSlot),
        const SizedBox(height: 12),
        const Text('MISSED OPPORTUNITIES', style: TextStyle(fontSize: 11, fontWeight: FontWeight.w700, color: PkTheme.muted, letterSpacing: 1.2)),
        const SizedBox(height: 8),
        MissedOpportunitiesPanel(items: mon.missedOpportunities),
        if (mon.streamState != null) ...[
          StreamUtilizationPanel(state: mon.streamState!),
          const SizedBox(height: 12),
        ],
        const Text('SCANNER HEALTH', style: TextStyle(fontSize: 11, fontWeight: FontWeight.w700, color: PkTheme.muted, letterSpacing: 1.2)),
        const SizedBox(height: 8),
        ScannerHealthPanel(health: mon.rvolHealth, loading: mon.loading),
        const SizedBox(height: 12),
        const Text('TOP FALSE NEGATIVES THIS WEEK', style: TextStyle(fontSize: 11, fontWeight: FontWeight.w700, color: PkTheme.muted, letterSpacing: 1.2)),
        const SizedBox(height: 8),
        FalseNegativeOutcomesPanel(report: mon.falseNegativeOutcomes, loading: mon.loading),
        const SizedBox(height: 12),
        const Text('SYSTEM OPS', style: TextStyle(fontSize: 11, fontWeight: FontWeight.w700, color: PkTheme.muted, letterSpacing: 1.2)),
        const SizedBox(height: 8),
        if (ops != null) ...[
          Row(
            children: [
              const Text('Data integrity', style: TextStyle(fontSize: 11, color: PkTheme.muted)),
              const Spacer(),
              IntegrityBadge(state: ops.dataIntegrityState, score: ops.dataIntegrityScore),
            ],
          ),
          const SizedBox(height: 6),
          _InfoRow('Quote feed', ops.quoteFreshness),
          _InfoRow('IBKR phase', ops.ibkrPhase),
          _InfoRow('Verified streams', '${ops.verifiedActiveStreams} (reg ${ops.registrySubscriptions})'),
          if (ops.lastTickAgeMs >= 0)
            _InfoRow('Last tick age', '${(ops.lastTickAgeMs / 1000).toStringAsFixed(0)}s'),
          if (ops.staleStreamCount > 0 || ops.deadStreamCount > 0)
            _InfoRow('Stale / dead', '${ops.staleStreamCount} / ${ops.deadStreamCount}'),
          if (ops.reconnectAttempts > 0)
            _InfoRow('Stream recoveries', '${ops.reconnectAttempts}'),
          _InfoRow('Intraday scan', ops.scannerEnabled ? 'ON · gen ${ops.scannerGeneration}' : 'OFF'),
          _InfoRow('Intraday scan age', '${ops.scannerAgeMs}ms'),
          _InfoRow('IBKR streaming', ops.ibkrStreaming ? 'ACTIVE' : '—'),
          _InfoRow('Data integrity', '${ops.dataIntegrityState} (${ops.dataIntegrityScore})'),
          _InfoRow('Telemetry', '${ops.telemetryLogCount} records'),
          _InfoRow('Open paper', '${ops.openPaperPositions}'),
          if (ops.brokerLatencyMs != null) _InfoRow('Broker latency', '${ops.brokerLatencyMs}ms'),
          ...ops.safetyMessages.map((m) => Padding(
                padding: const EdgeInsets.only(top: 4),
                child: Text('⚠ $m', style: const TextStyle(fontSize: 11, color: PkTheme.orange)),
              )),
        ],
        const SizedBox(height: 12),
        const Text('AI ACCURACY', style: TextStyle(fontSize: 11, fontWeight: FontWeight.w700, color: PkTheme.muted, letterSpacing: 1.2)),
        const SizedBox(height: 4),
        const Text(
          'Swing outcome validation — confidence monitoring, not trade selection.',
          style: TextStyle(fontSize: 10, color: PkTheme.muted),
        ),
        const SizedBox(height: 8),
        const SwingValidationScreen(embedded: true),
        const SizedBox(height: 12),
        const Text('EXECUTION', style: TextStyle(fontSize: 11, fontWeight: FontWeight.w700, color: PkTheme.muted, letterSpacing: 1.2)),
        const SizedBox(height: 8),
        _InfoRow('Mode', rt?.executionMode ?? '—'),
        _InfoRow(
          'IBKR',
          broker != null
              ? '${broker.connected ? 'Connected' : 'Offline'} · ${broker.mode}'
              : (paper?.ibkrConnected == true ? 'Connected' : 'Offline'),
        ),
        if (broker != null && broker.brokerMode == BrokerMode.live)
          const _InfoRow('LIVE account', 'Active'),
        _InfoRow('Paper safety', paper?.safetyAllowed == true ? 'OK' : (paper?.safetyReason ?? 'Blocked')),
        _InfoRow('Auto exec', rt?.autoExecutionEnabled == true ? 'ON · 1 share' : 'OFF'),
        _InfoRow('Kill switch', rt?.killSwitchActive == true ? 'ACTIVE' : 'off'),
        const SizedBox(height: 12),
        if (mon.loading)
          const Center(child: CircularProgressIndicator(strokeWidth: 2))
        else if (mon.error != null)
          Text(mon.error!, style: const TextStyle(color: PkTheme.red))
        else ...[
          if (ops != null && ops.recentTelemetry.isNotEmpty) ...[
            const Text('TELEMETRY LOG', style: TextStyle(fontSize: 11, fontWeight: FontWeight.w700, color: PkTheme.muted, letterSpacing: 1.2)),
            const SizedBox(height: 6),
            ...ops.recentTelemetry.take(6).map(
                  (t) => Padding(
                    padding: const EdgeInsets.only(bottom: 6),
                    child: Text(
                      '${t.symbol} · ${t.executionQuality} · ${t.entryReason}${t.exitReason != null ? ' → ${t.exitReason}' : ''}${t.realizedR != null ? ' · ${t.realizedR!.toStringAsFixed(2)}R' : ''}',
                      style: const TextStyle(fontSize: 10, color: PkTheme.muted),
                    ),
                  ),
                ),
            const SizedBox(height: 12),
          ],
          Text('Active: ${mon.snapshot?.activePositions.length ?? 0}', style: const TextStyle(fontSize: 12)),
          ...(mon.snapshot?.activePositions ?? []).map((p) => PositionCard(position: p)),
        ],
        TextButton(
          onPressed: () => ref.read(liveTerminalProvider.notifier).testTelegram(),
          child: const Text('Test Telegram alert'),
        ),
      ],
    );
  }
}

class _SectionTitle extends StatelessWidget {
  const _SectionTitle(this.text);

  final String text;

  @override
  Widget build(BuildContext context) {
    return Text(
      text.toUpperCase(),
      style: const TextStyle(fontSize: 11, fontWeight: FontWeight.w800, color: PkTheme.muted, letterSpacing: 1.2),
    );
  }
}

class _RuntimeBoard extends StatelessWidget {
  const _RuntimeBoard({required this.runtime});

  final RuntimeControls? runtime;

  @override
  Widget build(BuildContext context) {
    final rt = runtime;
    if (rt == null) {
      return const Text('Runtime payload not loaded', style: TextStyle(fontSize: 12, color: PkTheme.muted));
    }
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Wrap(
          spacing: 6,
          runSpacing: 6,
          children: [
            _Flag('SCAN', rt.reportedOnOff('scanningEnabled'), PkTheme.green),
            _Flag('AUTO', rt.reportedOnOff('autoExecutionEnabled'), PkTheme.orange),
            _Flag('Telegram', rt.reportedOnOff('telegramEnabled'), PkTheme.blue),
            _Flag('Kill', rt.reportedOnOff('killSwitchActive'), PkTheme.red),
            _Flag('Hydrate', rt.reportedOnOff('backgroundHydrationEnabled'), PkTheme.blue),
            _Flag('PUT ASSIST', rt.reportedPutAssist(), PkTheme.red),
          ],
        ),
        const SizedBox(height: 8),
        Text(
          'Execution mode ${rt.reportedText('executionMode')} · Bearish assist ${rt.reportedText('bearishAssistMode')}',
          style: const TextStyle(fontSize: 11, height: 1.3, color: PkTheme.muted),
        ),
        const SizedBox(height: 4),
        const Text(
          'PUT ASSIST here is the runtime capability. A signal grade on Intraday is a separate assessment.',
          style: TextStyle(fontSize: 11, height: 1.3, color: PkTheme.muted),
        ),
      ],
    );
  }
}

class _Flag extends StatelessWidget {
  const _Flag(this.name, this.value, this.onColor);

  final String name;
  final String value;
  final Color onColor;

  @override
  Widget build(BuildContext context) {
    final color = switch (value) {
      'ON' => onColor,
      'OFF' => PkTheme.muted,
      '—' => PkTheme.yellow,
      _ => PkTheme.yellow,
    };
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 6),
      decoration: BoxDecoration(
        color: PkTheme.panel,
        borderRadius: BorderRadius.circular(6),
        border: Border.all(color: color.withValues(alpha: 0.7)),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Text(name, style: const TextStyle(fontSize: 9, color: PkTheme.muted, fontWeight: FontWeight.w700)),
          Text(value, style: TextStyle(fontSize: 12, fontWeight: FontWeight.w800, color: color)),
        ],
      ),
    );
  }
}

class _InfoRow extends StatelessWidget {
  const _InfoRow(this.k, this.v);

  final String k;
  final String v;

  @override
  Widget build(BuildContext context) {
    return Padding(
      padding: const EdgeInsets.symmetric(vertical: 4),
      child: Row(
        mainAxisAlignment: MainAxisAlignment.spaceBetween,
        children: [
          Text(k, style: const TextStyle(fontSize: 12, color: PkTheme.muted)),
          Flexible(child: Text(v, style: const TextStyle(fontSize: 12, fontWeight: FontWeight.w600), textAlign: TextAlign.end)),
        ],
      ),
    );
  }
}
