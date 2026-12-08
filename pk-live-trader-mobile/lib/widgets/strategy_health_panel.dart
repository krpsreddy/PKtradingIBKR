import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../core/strategy/strategy_providers.dart';
import '../core/theme/pk_theme.dart';
import '../models/portfolio.dart';
import 'strategy_dashboard_sections.dart';

/// Monitor tab: health of the active strategy, every other strategy and the platform.
class StrategyHealthPanel extends ConsumerWidget {
  const StrategyHealthPanel({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final async = ref.watch(strategyHealthProvider);
    final h = async.valueOrNull;
    if (h == null) {
      return StrategyCard(title: 'Strategy health', children: [
        strategyEmpty(async.hasError
            ? 'Strategy health unavailable: ${async.error}'
            : 'Loading strategy health…'),
      ]);
    }
    return StrategyHealthView(health: h);
  }
}

class StrategyHealthView extends StatelessWidget {
  const StrategyHealthView({super.key, required this.health});
  final StrategyHealth health;

  static Color statusColor(String s) => switch (s) {
        'OK' => PkTheme.green,
        'OK_ENTRIES_BLOCKED' || 'PAUSED' => PkTheme.yellow,
        'WARN' || 'ERROR' => PkTheme.red,
        _ => PkTheme.muted,
      };

  @override
  Widget build(BuildContext context) {
    final ordered = [
      if (health.active != null) health.active!,
      ...health.strategies.where((s) => s.strategyId != health.activeStrategyId),
    ];
    final broker = health.broker;
    return Column(crossAxisAlignment: CrossAxisAlignment.stretch, children: [
      for (final s in ordered) _entry(s),
      StrategyCard(title: 'Platform', children: [
        strategyKv('Backend', '${health.platform['backend'] ?? '—'}', PkTheme.green),
        strategyKv('Simulated fills only', health.simulatedFillsOnly ? 'Yes' : 'No',
            health.simulatedFillsOnly ? PkTheme.green : PkTheme.red),
        strategyKv(
            'Broker link',
            broker.isEmpty
                ? '—'
                : '${broker['connected'] == true ? 'Connected' : 'Offline'} · ${broker['status'] ?? ''}',
            broker['connected'] == true ? PkTheme.yellow : PkTheme.muted),
      ]),
    ]);
  }

  Widget _entry(StrategyHealthEntry s) {
    final isDaily = s.strategyId != kIntradayStrategyId;
    return StrategyCard(
      title: '${s.strategyId}${s.active ? ' · ACTIVE' : ''} · ${s.timeframe}',
      titleColor: s.active ? PkTheme.green : PkTheme.blue,
      children: [
        strategyKv('Status', s.status.replaceAll('_', ' '), statusColor(s.status)),
        if (isDaily) ...[
          strategyKv('Last run', '${s.run['lastStatus'] ?? '—'} · ${s.run['lastEvaluatedSession'] ?? '—'}',
              s.run['stale'] == true ? PkTheme.red : PkTheme.text),
          strategyKv('Expected session', '${s.run['expectedSession'] ?? '—'}', PkTheme.muted),
          strategyKv('SPY filter', s.entriesBlocked ? 'Blocking entries' : 'Entries allowed',
              s.entriesBlocked ? PkTheme.yellow : PkTheme.green),
          if ('${s.benchmark['status'] ?? ''}'.isNotEmpty)
            strategyEmpty('${s.benchmark['status']}'),
          strategyKv('Candles current', '${s.currentCandles} / ${s.universe}',
              s.staleCandles > 0 ? PkTheme.red : PkTheme.green),
          if (s.staleCandles > 0)
            strategyEmpty('${s.staleCandles} stale: ${s.staleSymbols.take(12).join(', ')}'
                '${s.staleSymbols.length > 12 ? ' …' : ''}'),
          strategyKv('Positions', '${s.positions['open'] ?? 0} / ${s.positions['max'] ?? '—'}', PkTheme.text),
          strategyKv('Execution', '${s.execution['mode'] ?? '—'}',
              s.execution['mode'] == 'SIMULATOR' ? PkTheme.green : PkTheme.red),
          strategyKv('Schedule', '${s.scheduler['cron'] ?? '—'} ET', PkTheme.muted),
        ] else ...[
          strategyKv('New entries', s.entriesPaused ? 'Paused' : 'Allowed',
              s.entriesPaused ? PkTheme.yellow : PkTheme.green),
          strategyKv('Scanning', s.raw['scanningEnabled'] == true ? 'On' : 'Off', PkTheme.text),
          strategyKv('Execution mode', '${s.raw['executionMode'] ?? '—'}', PkTheme.text),
          strategyKv('Open positions', '${s.positions['open'] ?? 0}', PkTheme.text),
        ],
        for (final i in s.issues)
          Padding(
            padding: const EdgeInsets.only(top: 2),
            child: Text('• $i', style: const TextStyle(fontSize: 11, color: PkTheme.orange)),
          ),
      ],
    );
  }
}
