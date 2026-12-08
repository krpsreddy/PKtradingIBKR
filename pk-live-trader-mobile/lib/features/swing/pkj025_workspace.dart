import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../core/strategy/strategy_providers.dart';
import '../../core/theme/pk_theme.dart';
import '../../core/util/list_padding.dart';
import '../../models/portfolio.dart';
import '../../models/strategy_dashboard.dart';
import '../../widgets/strategy_dashboard_sections.dart';
import '../positions/strategy_position_detail_screen.dart';

/// Daily swing workspace for the active daily strategy (PKJ-025).
/// Renders /api/strategies/{id}/dashboard, /trades and /health; no rule logic here.
class Pkj025Workspace extends ConsumerStatefulWidget {
  const Pkj025Workspace({super.key, this.strategyId = kPkj025StrategyId});
  final String strategyId;

  @override
  ConsumerState<Pkj025Workspace> createState() => _Pkj025WorkspaceState();
}

class _Pkj025WorkspaceState extends ConsumerState<Pkj025Workspace> {
  int _tradeLimit = 30;

  @override
  Widget build(BuildContext context) {
    final async = ref.watch(strategyDashboardProvider(widget.strategyId));
    final d = async.valueOrNull;
    final trades = ref.watch(strategyTradesProvider(widget.strategyId)).valueOrNull;
    final health = ref.watch(strategyHealthProvider).valueOrNull?.byId(widget.strategyId);
    return RefreshIndicator(
      onRefresh: () async {
        refreshStrategyData(ref.read(strategyRefreshTickProvider.notifier), force: true);
        await ref.read(strategyDashboardProvider(widget.strategyId).future);
      },
      child: ListView(
        padding: screenListPadding(context, top: 8),
        physics: const AlwaysScrollableScrollPhysics(),
        children: [
          if (async.isLoading) const LinearProgressIndicator(minHeight: 2),
          if (d == null)
            StrategyCard(title: '${widget.strategyId} daily workspace', children: [
              strategyEmpty(async.hasError
                  ? 'Could not load ${widget.strategyId}: ${async.error}'
                  : 'Loading ${widget.strategyId}…'),
            ])
          else
            ...Pkj025WorkspaceBody.sections(
              d,
              health: health,
              trades: trades,
              tradeLimit: _tradeLimit,
              onShowAllTrades: () => setState(() => _tradeLimit = 1 << 20),
              onPosition: (p) => Navigator.of(context).push(MaterialPageRoute<void>(
                builder: (_) => StrategyPositionDetailScreen(
                  position: PortfolioPositionRow.fromStrategyPosition(p, d.strategyId, d.name),
                ),
              )),
            ),
        ],
      ),
    );
  }
}

/// Pure section builder (also used by widget tests with fixtures).
abstract final class Pkj025WorkspaceBody {
  static String blockedNote(StrategyDashboard d) =>
      'No new setups: the SPY filter is blocking entries (SPY 50-day average is not '
      'above its level 10 sessions earlier). Open positions still exit by their rules. '
      '${d.benchmarkStatus}';

  static List<Widget> sections(
    StrategyDashboard d, {
    StrategyHealthEntry? health,
    StrategyTradePage? trades,
    int tradeLimit = 30,
    VoidCallback? onShowAllTrades,
    ValueChanged<StrategyPositionRow>? onPosition,
  }) {
    final blocked = d.entriesBlockedByBenchmark || (health?.entriesBlocked ?? false);
    return [
      _header(d, health, blocked),
      ...strategyDashboardSections(
        d,
        includeHeader: false,
        entriesBlockedNote: blocked ? blockedNote(d) : null,
        trades: trades?.trades,
        tradesTotal: trades?.total,
        tradeLimit: tradeLimit,
        onShowAllTrades: onShowAllTrades,
        onPosition: onPosition,
      ),
    ];
  }

  static Widget _header(StrategyDashboard d, StrategyHealthEntry? h, bool blocked) {
    return StrategyCard(
      title: '${d.strategyId} · DAILY SWING WORKSPACE',
      titleColor: PkTheme.green,
      children: [
        Text(d.name, style: const TextStyle(color: PkTheme.text, fontWeight: FontWeight.w600)),
        const SizedBox(height: 4),
        strategyKv('Timeframe', '${d.timeframe} · completed daily candles', PkTheme.text),
        strategyKv('Orders', 'Fill at next session open · ${d.executionMode}', PkTheme.text),
        strategyKv('Last session', d.lastSignalSession.isEmpty ? '—' : d.lastSignalSession, PkTheme.text),
        strategyKv('Run', d.runStatus.isEmpty ? '—' : d.runStatus,
            d.runStatus == 'OK' ? PkTheme.green : PkTheme.yellow),
        strategyKv('SPY filter', blocked ? 'Blocking new entries' : 'Entries allowed',
            blocked ? PkTheme.yellow : PkTheme.green),
        strategyKv('Positions', '${d.openPositions.length} / ${d.maxPositions}', PkTheme.text),
        if (h != null && h.staleCandles > 0)
          strategyKv('Candles current', '${h.currentCandles} / ${h.universe} (${h.staleCandles} stale)', PkTheme.red),
        if (!d.active)
          const Padding(
            padding: EdgeInsets.only(top: 4),
            child: Text('Not the active strategy: exits only, no new entries.',
                style: TextStyle(color: PkTheme.yellow, fontSize: 12)),
          ),
        if (blocked)
          Container(
            margin: const EdgeInsets.only(top: 6),
            padding: const EdgeInsets.all(8),
            decoration: BoxDecoration(
              color: PkTheme.yellow.withValues(alpha: 0.12),
              borderRadius: BorderRadius.circular(PkTheme.radius),
            ),
            child: Text(blockedNote(d),
                style: const TextStyle(color: PkTheme.yellow, fontSize: 12, height: 1.3)),
          ),
      ],
    );
  }
}
