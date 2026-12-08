import 'package:flutter/material.dart';

import '../../core/theme/pk_theme.dart';
import '../../models/portfolio.dart';
import '../../widgets/strategy_badge.dart';
import '../../widgets/strategy_dashboard_sections.dart';

/// Read-only detail for a daily-strategy position. Exits are rule-driven by the backend
/// (next session open), so there are deliberately no exit buttons here.
class StrategyPositionDetailScreen extends StatelessWidget {
  const StrategyPositionDetailScreen({super.key, required this.position});
  final PortfolioPositionRow position;

  @override
  Widget build(BuildContext context) {
    final p = position;
    String n(double? v, [int f = 2]) => v == null ? '—' : v.toStringAsFixed(f);
    final pnlColor = (p.unrealizedPnl ?? 0) > 0
        ? PkTheme.green
        : (p.unrealizedPnl ?? 0) < 0
            ? PkTheme.red
            : PkTheme.muted;
    return Scaffold(
      appBar: AppBar(title: Text('${p.symbol} · ${strategyShortLabel(p.strategyId)}')),
      body: ListView(padding: const EdgeInsets.all(PkTheme.screenPad), children: [
        Align(
            alignment: Alignment.centerLeft,
            child: StrategyBadge(strategyId: p.strategyId, timeframe: p.timeframe)),
        const SizedBox(height: 8),
        StrategyCard(title: 'Position', children: [
          strategyKv('Strategy', p.strategyName.isEmpty ? p.strategyId : p.strategyName, PkTheme.text),
          strategyKv('Side', p.side, PkTheme.text),
          strategyKv('Quantity', '${p.quantity}', PkTheme.text),
          strategyKv('Entry', '${n(p.entryPrice)} on ${p.openedAt}', PkTheme.text),
          strategyKv('Last daily close', '${n(p.mark)}${p.markAsOf.isEmpty ? '' : ' (${p.markAsOf})'}', PkTheme.text),
          strategyKv('Market value', n(p.marketValue), PkTheme.text),
          strategyKv('Unrealized', '${n(p.unrealizedPnl)} (${n(p.unrealizedPct)}%)', pnlColor),
          strategyKv('Held', p.heldFor == null ? '—' : '${p.heldFor} ${p.heldUnit.toLowerCase()}', PkTheme.text),
        ]),
        StrategyCard(title: 'Exit', children: [
          if (p.exitCandidate)
            strategyKv('Scheduled exit', '${p.exitReason} · next open ${p.exitOn}', PkTheme.orange)
          else
            strategyEmpty('No exit queued. The strategy exits at the next open after a close above '
                'SMA5, or after the maximum hold.'),
          const SizedBox(height: 6),
          strategyEmpty('Read-only. Daily-strategy positions are simulator positions managed by the '
              'backend rules; there are no manual exit controls and no broker orders.'),
        ]),
      ]),
    );
  }
}
