import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../core/strategy/strategy_providers.dart';
import '../core/theme/pk_theme.dart';
import '../models/portfolio.dart';
import 'strategy_badge.dart';
import 'strategy_dashboard_sections.dart';

String _money(double? v) => v == null ? '—' : '${v < 0 ? '-' : ''}\$${v.abs().toStringAsFixed(2)}';
Color _tone(double? v) => v == null || v == 0 ? PkTheme.muted : (v > 0 ? PkTheme.green : PkTheme.red);

/// P&L tab header: combined portfolio plus one card per strategy (backend /api/portfolio/pnl).
class PortfolioPnlSection extends ConsumerWidget {
  const PortfolioPnlSection({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final async = ref.watch(portfolioPnlProvider);
    final p = async.valueOrNull;
    if (p == null) {
      return StrategyCard(title: 'Portfolio P&L', children: [
        strategyEmpty(async.hasError ? 'Portfolio P&L unavailable: ${async.error}' : 'Loading portfolio P&L…'),
      ]);
    }
    return PortfolioPnlView(pnl: p);
  }
}

class PortfolioPnlView extends StatelessWidget {
  const PortfolioPnlView({super.key, required this.pnl});
  final PortfolioPnl pnl;

  @override
  Widget build(BuildContext context) {
    return Column(crossAxisAlignment: CrossAxisAlignment.stretch, children: [
      StrategyCard(title: 'Combined (all strategies)', children: [
        strategyKv('Total', _money(pnl.totalPnl), _tone(pnl.totalPnl)),
        strategyKv('Realized', _money(pnl.realizedPnl), _tone(pnl.realizedPnl)),
        strategyKv('Unrealized', _money(pnl.unrealizedPnl), _tone(pnl.unrealizedPnl)),
        strategyKv('Open / closed', '${pnl.openPositions} / ${pnl.closedTrades}', PkTheme.text),
        strategyEmpty('Realized includes: ${pnl.realizedIncludes.isEmpty ? 'none' : pnl.realizedIncludes.join(', ')}. '
            'Intraday realized results are in R, not dollars, so they are shown per strategy only.'),
      ]),
      for (final s in pnl.byStrategy) _strategy(s),
      for (final w in pnl.warnings) strategyEmpty(w),
    ]);
  }

  Widget _strategy(StrategyPnlRow s) => StrategyCard(
        title: '${s.name.isEmpty ? s.strategyId : s.name}${s.active ? ' · ACTIVE' : ''}',
        titleColor: s.active ? PkTheme.green : PkTheme.blue,
        children: [
          Align(alignment: Alignment.centerLeft, child: StrategyBadge(strategyId: s.strategyId, timeframe: s.timeframe)),
          const SizedBox(height: 4),
          if (s.realizedDollarsAvailable)
            strategyKv('Realized', _money(s.realizedPnl), _tone(s.realizedPnl))
          else
            strategyKv('Realized', s.realizedR == null ? '—' : '${s.realizedR!.toStringAsFixed(2)}R', _tone(s.realizedR)),
          strategyKv('Unrealized', _money(s.unrealizedPnl), _tone(s.unrealizedPnl)),
          if (s.equity != null)
            strategyKv('Equity', '${_money(s.equity)} (${(s.returnPct ?? 0).toStringAsFixed(2)}%)', _tone(s.returnPct)),
          strategyKv(
              'Closed trades',
              '${s.closedTrades}${s.winRatePct == null ? '' : ' · win ${s.winRatePct!.toStringAsFixed(0)}%'}',
              PkTheme.text),
          strategyKv('Profit factor',
              s.profitFactor == null ? 'n/a' : '${s.profitFactor!.toStringAsFixed(2)} (${s.profitFactorUnit})', PkTheme.text),
          strategyKv('Open positions', '${s.openPositions}', PkTheme.text),
        ],
      );
}
