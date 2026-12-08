import 'package:flutter/material.dart';

import '../core/theme/pk_theme.dart';
import '../models/strategy_dashboard.dart';

/// Dashboard cards shared by the Strategy tab and the Swing workspace.
/// Pure rendering of backend data.
List<Widget> strategyDashboardSections(
  StrategyDashboard d, {
  bool includeHeader = true,
  String? entriesBlockedNote,
  List<StrategyTradeRow>? trades,
  int? tradesTotal,
  int tradeLimit = 30,
  VoidCallback? onShowAllTrades,
  ValueChanged<StrategyPositionRow>? onPosition,
}) {
  String money(double v) => '${v < 0 ? '-' : ''}\$${v.abs().toStringAsFixed(2)}';
  Color tone(double v) =>
      v > 0 ? PkTheme.green : (v < 0 ? PkTheme.red : PkTheme.muted);
  if (d.note != null && d.note!.isNotEmpty) {
    return [
      StrategyCard(title: '${d.strategyId} · ${d.timeframe}', children: [
        Text(d.note!, style: const TextStyle(color: PkTheme.muted))
      ])
    ];
  }
  final history = trades ?? d.closedTrades;
  final total = tradesTotal ?? (trades?.length ?? d.closedCount);
  Widget posRow(StrategyPositionRow p, String a, String b, Color c) {
    final row = strategyRow(a, b, color: c);
    if (onPosition == null) return row;
    return InkWell(onTap: () => onPosition(p), child: row);
  }

  return [
    if (includeHeader)
      StrategyCard(
          title: '${d.strategyId} · ${d.timeframe} · ${d.executionMode}',
          children: [
            Text(
                d.active ? 'Active: new entries allowed' : 'Not active: exits only',
                style: TextStyle(color: d.active ? PkTheme.green : PkTheme.yellow)),
            Text(
                'Last session ${d.lastSignalSession.isEmpty ? '-' : d.lastSignalSession} · ${d.runStatus}',
                style: const TextStyle(color: PkTheme.muted, fontSize: 12)),
            if (d.benchmarkStatus.isNotEmpty)
              Text(d.benchmarkStatus,
                  style: const TextStyle(color: PkTheme.muted, fontSize: 12)),
          ]),
    StrategyCard(title: 'Signals (${d.signals.length})', children: [
      if (d.signals.isEmpty)
        strategyEmpty(entriesBlockedNote ?? 'No signals on the last session'),
      for (final s in d.signals)
        strategyRow('${s.symbol} ${s.type}',
            '${s.status} · ${s.reason}${s.rsi == null ? '' : ' · RSI ${s.rsi!.toStringAsFixed(1)}'}'),
    ]),
    StrategyCard(
        title: 'Pending next-open orders (${d.pendingOrders.length})',
        children: [
          if (d.pendingOrders.isEmpty)
            strategyEmpty(entriesBlockedNote == null
                ? 'None'
                : 'None. No entries are queued while the filter blocks them.'),
          for (final o in d.pendingOrders)
            strategyRow('${o.side} ${o.symbol}${o.quantity == null ? '' : ' ×${o.quantity}'}',
                'executes ${o.executeOn}'),
        ]),
    StrategyCard(title: 'Open positions (${d.openPositions.length})', children: [
      if (d.openPositions.isEmpty) strategyEmpty('None'),
      for (final p in d.openPositions)
        posRow(
            p,
            '${p.symbol} ×${p.quantity} @ ${p.entryPrice.toStringAsFixed(2)}',
            '${money(p.unrealizedPnl)} (${p.unrealizedPct.toStringAsFixed(2)}%) · ${p.sessionsHeld} sessions',
            tone(p.unrealizedPnl)),
    ]),
    StrategyCard(title: 'Exit candidates (${d.exitCandidates.length})', children: [
      if (d.exitCandidates.isEmpty) strategyEmpty('None'),
      for (final p in d.exitCandidates)
        posRow(p, p.symbol, '${p.exitReason} · exits ${p.exitOn}', PkTheme.orange),
    ]),
    StrategyCard(title: 'P&L and performance', children: [
      strategyKv('Realized', money(d.realizedPnl), tone(d.realizedPnl)),
      strategyKv('Unrealized', money(d.unrealizedPnl), tone(d.unrealizedPnl)),
      strategyKv('Equity', '${money(d.equity)} (${d.returnPct.toStringAsFixed(2)}%)',
          tone(d.returnPct)),
      strategyKv('Closed trades',
          '${d.closedCount} · win ${d.winRatePct.toStringAsFixed(0)}%', PkTheme.text),
      strategyKv('Profit factor', d.profitFactor?.toStringAsFixed(2) ?? 'n/a',
          PkTheme.text),
    ]),
    StrategyCard(title: 'Exposure', children: [
      strategyKv('Open positions', '${d.openPositions.length} / ${d.maxPositions}',
          PkTheme.text),
      strategyKv('Market value', money(d.grossMarketValue), PkTheme.text),
      strategyKv('Exposure', '${d.exposurePct.toStringAsFixed(1)}%', PkTheme.blue),
      strategyKv('Cash', money(d.cash), PkTheme.text),
    ]),
    StrategyCard(title: 'Trade history ($total)', children: [
      if (history.isEmpty) strategyEmpty('No closed trades'),
      for (final t in history.take(tradeLimit))
        strategyRow('${t.symbol} ${t.entryDate} → ${t.exitDate}',
            '${money(t.realizedPnl)} (${t.returnPct.toStringAsFixed(2)}%) · ${t.exitReason}',
            color: tone(t.realizedPnl)),
      if (history.length > tradeLimit && onShowAllTrades != null)
        TextButton(
            onPressed: onShowAllTrades,
            child: Text('Show all ${history.length} trades')),
    ]),
  ];
}

Widget strategyKv(String k, String v, Color c) => Padding(
      padding: const EdgeInsets.symmetric(vertical: 2),
      child: Row(children: [
        Expanded(child: Text(k, style: const TextStyle(color: PkTheme.muted))),
        Flexible(
            child: Text(v,
                textAlign: TextAlign.right,
                style: TextStyle(color: c, fontWeight: FontWeight.w600))),
      ]),
    );

Widget strategyRow(String a, String b, {Color color = PkTheme.muted}) => Padding(
      padding: const EdgeInsets.symmetric(vertical: 3),
      child: Row(crossAxisAlignment: CrossAxisAlignment.start, children: [
        Expanded(
            flex: 5,
            child: Text(a, style: const TextStyle(color: PkTheme.text, fontSize: 13))),
        Expanded(
            flex: 6,
            child: Text(b,
                textAlign: TextAlign.right,
                style: TextStyle(color: color, fontSize: 12))),
      ]),
    );

Widget strategyEmpty(String t) =>
    Text(t, style: const TextStyle(color: PkTheme.muted, fontSize: 12, height: 1.3));

class StrategyCard extends StatelessWidget {
  const StrategyCard({super.key, required this.title, required this.children, this.titleColor});
  final String title;
  final List<Widget> children;
  final Color? titleColor;

  @override
  Widget build(BuildContext context) => Padding(
        padding: const EdgeInsets.only(bottom: 8),
        child: Material(
          color: PkTheme.panel,
          shape: RoundedRectangleBorder(
            side: const BorderSide(color: PkTheme.border),
            borderRadius: BorderRadius.circular(PkTheme.radius),
          ),
          child: Padding(
            padding: const EdgeInsets.all(PkTheme.cardPad),
            child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
              Text(title,
                  style: TextStyle(
                      color: titleColor ?? PkTheme.blue, fontWeight: FontWeight.w600)),
              const SizedBox(height: 6),
              ...children,
            ]),
          ),
        ),
      );
}
