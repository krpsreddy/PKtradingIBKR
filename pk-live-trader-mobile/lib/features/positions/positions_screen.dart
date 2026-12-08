import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../core/strategy/strategy_providers.dart';
import '../../core/theme/pk_theme.dart';
import '../../core/util/list_padding.dart';
import '../../models/portfolio.dart';
import '../../services/polling/live_trader_repository.dart';
import '../../widgets/position_card.dart';
import '../../widgets/strategy_badge.dart';
import 'strategy_position_detail_screen.dart';

/// Positions across strategies. Intraday rows keep the existing live card and
/// exit actions; daily-strategy rows come from /api/portfolio/positions and are read-only.
class PositionsScreen extends ConsumerWidget {
  const PositionsScreen({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final snap = ref.watch(liveTerminalProvider).snapshot;
    final intraday = snap?.activePositions ?? [];
    final advisories = snap?.advisories ?? [];
    final portfolioAsync = ref.watch(portfolioPositionsProvider);
    final portfolio = portfolioAsync.valueOrNull;
    final filter = ref.watch(positionsStrategyFilterProvider);
    final daily = (portfolio?.positions ?? const <PortfolioPositionRow>[])
        .where((p) => p.strategyId != kIntradayStrategyId)
        .toList();

    final counts = <String, int>{kIntradayStrategyId: intraday.length};
    for (final s in portfolio?.strategies ?? const <StrategyPositionCount>[]) {
      if (s.strategyId != kIntradayStrategyId) counts[s.strategyId] = s.open;
    }
    counts.putIfAbsent(kPkj025StrategyId, () => daily.length);
    final total = counts.values.fold<int>(0, (a, b) => a + b);
    final showIntraday = filter == 'ALL' || filter == kIntradayStrategyId;
    final dailyShown = daily.where((p) => filter == 'ALL' || filter == p.strategyId).toList();

    String? advisoryFor(String sym) {
      for (final a in advisories) {
        if (a.startsWith(sym)) return a;
      }
      return null;
    }

    return RefreshIndicator(
      onRefresh: () {
        refreshStrategyData(ref.read(strategyRefreshTickProvider.notifier), force: true);
        return ref.read(liveTerminalProvider.notifier).refreshNow();
      },
      child: ListView(
        padding: screenListPadding(context),
        physics: const AlwaysScrollableScrollPhysics(),
        children: [
          const Text('ACTIVE POSITIONS · ALL STRATEGIES',
              style: TextStyle(fontSize: 11, fontWeight: FontWeight.w700, color: PkTheme.muted, letterSpacing: 1.2)),
          const SizedBox(height: 8),
          Wrap(spacing: 6, runSpacing: 4, children: [
            _chip(ref, 'ALL', 'All ($total)', filter),
            for (final e in counts.entries)
              _chip(ref, e.key, '${strategyShortLabel(e.key)} (${e.value})', filter),
          ]),
          const SizedBox(height: 8),
          if (showIntraday) ...[
            _groupTitle(kIntradayStrategyId, '5m'),
            if (intraday.isEmpty)
              const Text('No open intraday paper positions', style: TextStyle(color: PkTheme.muted))
            else
              ...intraday.map((p) => PositionCard(position: p, advisory: advisoryFor(p.symbol))),
            const SizedBox(height: 12),
          ],
          for (final id in counts.keys.where((k) => k != kIntradayStrategyId))
            if (filter == 'ALL' || filter == id) ...[
              _groupTitle(id, '1D'),
              if (portfolio == null)
                Text(
                    portfolioAsync.hasError
                        ? 'Could not load $id positions: ${portfolioAsync.error}'
                        : 'Loading $id positions…',
                    style: const TextStyle(color: PkTheme.muted))
              else if (dailyShown.where((p) => p.strategyId == id).isEmpty)
                Text('No open $id positions', style: const TextStyle(color: PkTheme.muted))
              else
                ...dailyShown.where((p) => p.strategyId == id).map((p) => StrategyPositionTile(row: p)),
              const SizedBox(height: 12),
            ],
          for (final w in portfolio?.warnings ?? const <String>[])
            Text(w, style: const TextStyle(fontSize: 11, color: PkTheme.orange)),
          if (showIntraday && advisories.isNotEmpty) ...[
            const Padding(
              padding: EdgeInsets.only(top: 16, bottom: 6),
              child: Text('EXIT ADVISORIES', style: TextStyle(fontSize: 11, fontWeight: FontWeight.w700, color: PkTheme.orange, letterSpacing: 1.2)),
            ),
            ...advisories.map((a) => Padding(
                  padding: const EdgeInsets.only(bottom: 6),
                  child: Text(a, style: const TextStyle(fontSize: 12, color: PkTheme.orange)),
                )),
          ],
        ],
      ),
    );
  }

  Widget _chip(WidgetRef ref, String value, String label, String selected) => ChoiceChip(
        label: Text(label, style: const TextStyle(fontSize: 12)),
        selected: selected == value,
        onSelected: (_) => ref.read(positionsStrategyFilterProvider.notifier).state = value,
      );

  Widget _groupTitle(String id, String tf) => Padding(
        padding: const EdgeInsets.only(bottom: 6),
        child: Row(children: [
          StrategyBadge(strategyId: id, timeframe: tf),
          const SizedBox(width: 8),
          Text(id == kIntradayStrategyId ? 'Live intraday (exit controls on tap)' : 'Daily simulator (read-only)',
              style: const TextStyle(fontSize: 11, color: PkTheme.muted)),
        ]),
      );
}

/// Read-only row for a daily-strategy position.
class StrategyPositionTile extends StatelessWidget {
  const StrategyPositionTile({super.key, required this.row});
  final PortfolioPositionRow row;

  @override
  Widget build(BuildContext context) {
    final pnl = row.unrealizedPnl ?? 0;
    final color = pnl > 0 ? PkTheme.green : (pnl < 0 ? PkTheme.red : PkTheme.muted);
    return Card(
      margin: const EdgeInsets.only(bottom: 6),
      child: ListTile(
        dense: true,
        onTap: () => Navigator.of(context).push(MaterialPageRoute<void>(
          builder: (_) => StrategyPositionDetailScreen(position: row),
        )),
        title: Row(children: [
          Text(row.symbol, style: const TextStyle(fontWeight: FontWeight.w800, color: PkTheme.text)),
          const SizedBox(width: 8),
          StrategyBadge(strategyId: row.strategyId, timeframe: row.timeframe),
          if (row.exitCandidate) ...[
            const SizedBox(width: 6),
            const Text('EXIT NEXT OPEN', style: TextStyle(fontSize: 10, color: PkTheme.orange, fontWeight: FontWeight.w700)),
          ],
        ]),
        subtitle: Text(
          '×${row.quantity} @ ${row.entryPrice?.toStringAsFixed(2) ?? '—'} · close ${row.mark?.toStringAsFixed(2) ?? '—'}'
          ' · ${row.heldFor ?? 0} sessions',
          style: const TextStyle(fontSize: 12, color: PkTheme.muted),
        ),
        trailing: Text(
          '${pnl < 0 ? '-' : ''}\$${pnl.abs().toStringAsFixed(2)}\n${(row.unrealizedPct ?? 0).toStringAsFixed(2)}%',
          textAlign: TextAlign.right,
          style: TextStyle(color: color, fontWeight: FontWeight.w700, fontSize: 12),
        ),
      ),
    );
  }
}
