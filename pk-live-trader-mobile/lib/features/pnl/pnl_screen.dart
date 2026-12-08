import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../core/theme/pk_theme.dart';
import '../../core/util/list_padding.dart';
import '../../core/util/formatters.dart';
import '../../models/live_trader_snapshot.dart';
import '../../models/mark_provenance.dart';
import '../../models/paper_position.dart';
import '../../services/polling/live_trader_repository.dart';
import '../../services/polling/monitor_repository.dart';
import '../../core/strategy/strategy_providers.dart';
import '../../widgets/portfolio_pnl_section.dart';

class PnlScreen extends ConsumerWidget {
  const PnlScreen({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final pnl = ref.watch(liveTerminalProvider).snapshot?.pnl;
    final analytics =
        ref.watch(liveTerminalProvider).analytics ?? ref.watch(monitorProvider).analytics;
    final quotes = ref.watch(liveTerminalProvider).quotes;
    final paper = ref.watch(liveTerminalProvider).snapshot?.paperStatus;
    final positions = ref.watch(liveTerminalProvider).snapshot?.activePositions ?? [];
    final marksConfirmed = _ibkrMarksConfirmed(paper);
    final markLabel = _pnlMarkLabel(positions, marksConfirmed);
    final marksLive = markLabel.startsWith('Live');

    double? liveUnrealized;
    if (marksLive) {
      for (final p in positions) {
        final q = quotes[p.symbol];
        final entry = p.avgEntry;
        final qty = p.quantity;
        if (q != null && entry != null && qty != null) {
          liveUnrealized = (liveUnrealized ?? 0) + (q.price - entry) * qty;
        }
      }
    } else {
      for (final p in positions) {
        if (p.unrealizedPnL == null) continue;
        liveUnrealized = (liveUnrealized ?? 0) + p.unrealizedPnL!;
      }
    }

    return RefreshIndicator(
      onRefresh: () {
        refreshStrategyData(ref.read(strategyRefreshTickProvider.notifier), force: true);
        return ref.read(liveTerminalProvider.notifier).refreshNow();
      },
      child: ListView(
        padding: screenListPadding(context, top: PkTheme.screenPad, left: PkTheme.screenPad, right: PkTheme.screenPad),
        physics: const AlwaysScrollableScrollPhysics(),
        children: [
        const Text('PORTFOLIO P&L · ALL STRATEGIES', style: TextStyle(fontSize: 11, fontWeight: FontWeight.w700, color: PkTheme.muted, letterSpacing: 1.2)),
        const SizedBox(height: 8),
        const PortfolioPnlSection(),
        const SizedBox(height: 12),
        const Text('LIVE P&L · INTRADAY', style: TextStyle(fontSize: 11, fontWeight: FontWeight.w700, color: PkTheme.muted, letterSpacing: 1.2)),
        const SizedBox(height: 8),
        _Pair(
          _PnlCell('Unrealized ΣR', _money(pnl?.unrealizedSumR, pnl?.snapshotStatus, (n) => formatR(n))),
          _PnlCell(
            markLabel,
            _money(
              pnl?.snapshotStatus == 'UNAVAILABLE' ? null : liveUnrealized,
              pnl?.snapshotStatus,
              (n) => formatUsd(n.toDouble()),
            ),
            color: !marksLive || liveUnrealized == null
                ? PkTheme.text
                : (liveUnrealized >= 0 ? PkTheme.green : PkTheme.red),
          ),
        ),
        _Pair(
          _PnlCell('Realized ΣR', _money(pnl?.realizedSumR, pnl?.snapshotStatus, (n) => formatR(n))),
          _PnlCell('Avg realized R', _money(analytics?.avgRealizedR ?? pnl?.avgRealizedR, pnl?.snapshotStatus, (n) => formatR(n))),
        ),
        _Pair(
          _PnlCell('Open positions', _count(pnl?.openPositions)),
          _PnlCell('Closed today', _count(pnl?.closedToday)),
        ),
        _Pair(
          _PnlCell('Continuation captures', _count(pnl?.continuationCaptures)),
          _PnlCell('Closed (all-time)', '${analytics?.closedCount ?? 0}'),
        ),
        _Pair(
          _PnlCell(excursionCaption('Avg favorable', pnl?.excursionUnit), _money(pnl?.avgFavorableExcursion, pnl?.snapshotStatus, (n) => formatR(n))),
          _PnlCell(excursionCaption('Avg adverse', pnl?.excursionUnit), _money(pnl?.avgAdverseExcursion, pnl?.snapshotStatus, (n) => formatR(n))),
        ),
        _Pair(
          _PnlCell('Avg MFE R', formatR(analytics?.avgMfeR)),
          _PnlCell('Avg MAE R', formatR(analytics?.avgMaeR)),
        ),
        Padding(
          padding: const EdgeInsets.only(top: 12),
          child: Text(
            _markSourceNote(paper),
            style: const TextStyle(fontSize: 10, height: 1.3, color: PkTheme.muted),
          ),
        ),
        ],
      ),
    );
  }
}

String _count(int? value) => value == null ? '—' : '$value';

bool _ibkrMarksConfirmed(PaperStatus? paper) {
  if (paper == null) return false;
  return paper.ibkrConnected &&
      paper.safetyAllowed &&
      !paper.simulatedFillsOnly &&
      paper.mode.toUpperCase().contains('PAPER');
}

String _pnlMarkLabel(List<PaperPosition> positions, bool paperConfirmed) {
  final reported = positions.where((p) =>
      (p.markSource?.trim().isNotEmpty ?? false) || (p.markFreshness?.trim().isNotEmpty ?? false));
  if (reported.isEmpty) {
    return paperConfirmed ? 'Live unrealized \$' : 'Unrealized \$';
  }
  final marks = reported.map(MarkProvenance.from);
  if (marks.every((m) => m.live)) return 'Live unrealized \$';
  if (marks.any((m) => m.candleClose)) return 'Candle-close unrealized \$';
  if (marks.any((m) => m.stale)) return 'Stale unrealized \$';
  return 'Unrealized \$';
}

String _markSourceNote(PaperStatus? paper) {
  if (_ibkrMarksConfirmed(paper)) {
    return 'Marks can follow the connected IBKR paper session.';
  }
  return 'IBKR mark source is not confirmed. Figures stay as the snapshot sent them.';
}

String _wrappedLabel(String label) {
  final split = label.indexOf(' (');
  if (split < 0) return label;
  return '${label.substring(0, split)}\n${label.substring(split + 1)}';
}

String _money(num? value, String? status, String Function(num value) format) {
  if (status == null) return value == null ? '—' : format(value);
  return dashboardNumber(value, status, format);
}

class _Pair extends StatelessWidget {
  const _Pair(this.left, this.right);

  final Widget left;
  final Widget right;

  @override
  Widget build(BuildContext context) {
    return Padding(
      padding: const EdgeInsets.only(bottom: 6),
      child: Row(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Expanded(child: left),
          const SizedBox(width: 6),
          Expanded(child: right),
        ],
      ),
    );
  }
}

class _PnlCell extends StatelessWidget {
  const _PnlCell(this.label, this.value, {this.color});

  final String label;
  final String value;
  final Color? color;

  @override
  Widget build(BuildContext context) {
    return Card(
      child: Padding(
        padding: const EdgeInsets.all(10),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Text(
              _wrappedLabel(label),
              style: const TextStyle(fontSize: 11, height: 1.25, color: PkTheme.muted),
            ),
            const SizedBox(height: 2),
            Text(value, style: TextStyle(fontSize: 14, fontWeight: FontWeight.w700, color: color ?? PkTheme.text)),
          ],
        ),
      ),
    );
  }
}
