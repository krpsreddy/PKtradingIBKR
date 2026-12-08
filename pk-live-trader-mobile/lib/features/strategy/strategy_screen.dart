import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../core/navigation/app_shell_tab.dart';
import '../../core/navigation/shell_tab_index_provider.dart';
import '../../core/theme/pk_theme.dart';
import '../../models/strategy_dashboard.dart';
import '../../services/api/strategy_api.dart';

class StrategyViewState {
  const StrategyViewState(
      {this.catalog,
      this.viewing,
      this.dashboard,
      this.loading = false,
      this.error});

  final StrategyCatalog? catalog;
  final String? viewing;
  final StrategyDashboard? dashboard;
  final bool loading;
  final String? error;

  StrategyViewState copyWith({
    StrategyCatalog? catalog,
    String? viewing,
    StrategyDashboard? dashboard,
    bool? loading,
    String? error,
  }) =>
      StrategyViewState(
        catalog: catalog ?? this.catalog,
        viewing: viewing ?? this.viewing,
        dashboard: dashboard ?? this.dashboard,
        loading: loading ?? this.loading,
        error: error,
      );
}

class StrategyController extends StateNotifier<StrategyViewState> {
  StrategyController(this._api) : super(const StrategyViewState());

  final StrategyApi _api;

  Future<void> load({String? view}) async {
    state = state.copyWith(loading: true);
    try {
      final cat = await _api.catalog();
      final id = view ?? state.viewing ?? cat.activeStrategyId;
      final dash = await _api.dashboard(id);
      state = StrategyViewState(catalog: cat, viewing: id, dashboard: dash);
    } catch (e) {
      state = state.copyWith(
          loading: false, error: 'Could not load strategies: $e');
    }
  }

  Future<void> activate(String id) async {
    state = state.copyWith(loading: true);
    try {
      await _api.select(id);
      await load(view: id);
    } catch (e) {
      state = state.copyWith(
          loading: false, error: 'Could not switch strategy: $e');
    }
  }
}

final strategyControllerProvider =
    StateNotifierProvider<StrategyController, StrategyViewState>(
  (ref) => StrategyController(ref.watch(strategyApiProvider)),
);

class StrategyScreen extends ConsumerStatefulWidget {
  const StrategyScreen({super.key});

  @override
  ConsumerState<StrategyScreen> createState() => _StrategyScreenState();
}

class _StrategyScreenState extends ConsumerState<StrategyScreen> {
  bool _loaded = false;

  void _loadIfVisible(int index) {
    if (_loaded || index != AppShellTab.strategy.index) return;
    _loaded = true;
    Future.microtask(
        () => ref.read(strategyControllerProvider.notifier).load());
  }

  @override
  void initState() {
    super.initState();
    _loadIfVisible(ref.read(shellTabIndexProvider));
  }

  @override
  Widget build(BuildContext context) {
    ref.listen<int>(shellTabIndexProvider, (_, next) => _loadIfVisible(next));
    final st = ref.watch(strategyControllerProvider);
    final ctl = ref.read(strategyControllerProvider.notifier);
    return RefreshIndicator(
      onRefresh: () => ctl.load(),
      child: ListView(
        padding: const EdgeInsets.all(PkTheme.screenPad),
        children: [
          if (st.loading) const LinearProgressIndicator(minHeight: 2),
          if (st.error != null) _Banner(text: st.error!, color: PkTheme.red),
          if (st.catalog != null)
            StrategySelectorCard(
                catalog: st.catalog!,
                viewing: st.viewing,
                onView: (id) => ctl.load(view: id),
                onActivate: ctl.activate),
          if (st.dashboard != null) ...strategyDashboardSections(st.dashboard!),
        ],
      ),
    );
  }
}

class StrategySelectorCard extends StatelessWidget {
  const StrategySelectorCard({
    super.key,
    required this.catalog,
    required this.viewing,
    required this.onView,
    required this.onActivate,
  });

  final StrategyCatalog catalog;
  final String? viewing;
  final ValueChanged<String> onView;
  final ValueChanged<String> onActivate;

  @override
  Widget build(BuildContext context) {
    final active = catalog.active;
    return _Card(
      title: 'Active strategy',
      children: [
        Text(active?.name ?? catalog.activeStrategyId,
            style: const TextStyle(
                color: PkTheme.text, fontWeight: FontWeight.w600)),
        Text(
            'Timeframe ${active?.timeframe ?? '-'} · ${active?.category ?? ''}',
            style: const TextStyle(color: PkTheme.muted, fontSize: 12)),
        const SizedBox(height: 8),
        for (final s in catalog.strategies)
          ListTile(
            dense: true,
            contentPadding: EdgeInsets.zero,
            selected: s.id == viewing,
            onTap: () => onView(s.id),
            title: Text(s.id, style: const TextStyle(color: PkTheme.text)),
            subtitle: Text('${s.timeframe} · ${s.executionSemantics}',
                maxLines: 2,
                overflow: TextOverflow.ellipsis,
                style: const TextStyle(color: PkTheme.muted, fontSize: 11)),
            trailing: s.id == catalog.activeStrategyId
                ? const Chip(
                    label: Text('ACTIVE'), backgroundColor: PkTheme.green)
                : OutlinedButton(
                    onPressed: () => onActivate(s.id),
                    child: const Text('Activate')),
          ),
      ],
    );
  }
}

List<Widget> strategyDashboardSections(StrategyDashboard d) {
  String money(double v) =>
      '${v < 0 ? '-' : ''}\$${v.abs().toStringAsFixed(2)}';
  Color tone(double v) =>
      v > 0 ? PkTheme.green : (v < 0 ? PkTheme.red : PkTheme.muted);
  if (d.note != null && d.note!.isNotEmpty) {
    return [
      _Card(title: '${d.strategyId} · ${d.timeframe}', children: [
        Text(d.note!, style: const TextStyle(color: PkTheme.muted))
      ])
    ];
  }
  return [
    _Card(
        title: '${d.strategyId} · ${d.timeframe} · ${d.executionMode}',
        children: [
          Text(
              d.active
                  ? 'Active: new entries allowed'
                  : 'Not active: exits only',
              style:
                  TextStyle(color: d.active ? PkTheme.green : PkTheme.yellow)),
          Text(
              'Last session ${d.lastSignalSession.isEmpty ? '-' : d.lastSignalSession} · ${d.runStatus}',
              style: const TextStyle(color: PkTheme.muted, fontSize: 12)),
          if (d.benchmarkStatus.isNotEmpty)
            Text(d.benchmarkStatus,
                style: const TextStyle(color: PkTheme.muted, fontSize: 12)),
        ]),
    _Card(title: 'P&L and performance', children: [
      _kv('Realized', money(d.realizedPnl), tone(d.realizedPnl)),
      _kv('Unrealized', money(d.unrealizedPnl), tone(d.unrealizedPnl)),
      _kv('Equity', '${money(d.equity)} (${d.returnPct.toStringAsFixed(2)}%)',
          tone(d.returnPct)),
      _kv(
          'Closed trades',
          '${d.closedCount} · win ${d.winRatePct.toStringAsFixed(0)}%',
          PkTheme.text),
      _kv('Profit factor', d.profitFactor?.toStringAsFixed(2) ?? 'n/a',
          PkTheme.text),
    ]),
    _Card(title: 'Exposure', children: [
      _kv('Open positions', '${d.openPositions.length} / ${d.maxPositions}',
          PkTheme.text),
      _kv('Market value', money(d.grossMarketValue), PkTheme.text),
      _kv('Exposure', '${d.exposurePct.toStringAsFixed(1)}%', PkTheme.blue),
      _kv('Cash', money(d.cash), PkTheme.text),
    ]),
    _Card(title: 'Signals (${d.signals.length})', children: [
      if (d.signals.isEmpty) _empty('No signals on the last session'),
      for (final s in d.signals)
        _row('${s.symbol} ${s.type}',
            '${s.status} · ${s.reason}${s.rsi == null ? '' : ' · RSI ${s.rsi!.toStringAsFixed(1)}'}'),
    ]),
    _Card(
        title: 'Pending next-open orders (${d.pendingOrders.length})',
        children: [
          if (d.pendingOrders.isEmpty) _empty('None'),
          for (final o in d.pendingOrders)
            _row('${o.side} ${o.symbol}', 'executes ${o.executeOn}'),
        ]),
    _Card(title: 'Open positions (${d.openPositions.length})', children: [
      if (d.openPositions.isEmpty) _empty('None'),
      for (final p in d.openPositions)
        _row('${p.symbol} ×${p.quantity} @ ${p.entryPrice.toStringAsFixed(2)}',
            '${money(p.unrealizedPnl)} (${p.unrealizedPct.toStringAsFixed(2)}%) · ${p.sessionsHeld} sessions',
            color: tone(p.unrealizedPnl)),
    ]),
    _Card(title: 'Exit candidates (${d.exitCandidates.length})', children: [
      if (d.exitCandidates.isEmpty) _empty('None'),
      for (final p in d.exitCandidates)
        _row(p.symbol, '${p.exitReason} · exits ${p.exitOn}',
            color: PkTheme.orange),
    ]),
    _Card(title: 'Trade history (${d.closedTrades.length})', children: [
      if (d.closedTrades.isEmpty) _empty('No closed trades'),
      for (final t in d.closedTrades.take(30))
        _row('${t.symbol} ${t.entryDate} → ${t.exitDate}',
            '${money(t.realizedPnl)} · ${t.exitReason}',
            color: tone(t.realizedPnl)),
    ]),
  ];
}

Widget _kv(String k, String v, Color c) => Padding(
      padding: const EdgeInsets.symmetric(vertical: 2),
      child: Row(children: [
        Expanded(child: Text(k, style: const TextStyle(color: PkTheme.muted))),
        Text(v, style: TextStyle(color: c, fontWeight: FontWeight.w600)),
      ]),
    );

Widget _row(String a, String b, {Color color = PkTheme.muted}) => Padding(
      padding: const EdgeInsets.symmetric(vertical: 3),
      child: Row(crossAxisAlignment: CrossAxisAlignment.start, children: [
        Expanded(
            flex: 5,
            child: Text(a,
                style: const TextStyle(color: PkTheme.text, fontSize: 13))),
        Expanded(
            flex: 6,
            child: Text(b,
                textAlign: TextAlign.right,
                style: TextStyle(color: color, fontSize: 12))),
      ]),
    );

Widget _empty(String t) =>
    Text(t, style: const TextStyle(color: PkTheme.muted, fontSize: 12));

class _Card extends StatelessWidget {
  const _Card({required this.title, required this.children});
  final String title;
  final List<Widget> children;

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
            child:
                Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
              Text(title,
                  style: const TextStyle(
                      color: PkTheme.blue, fontWeight: FontWeight.w600)),
              const SizedBox(height: 6),
              ...children,
            ]),
          ),
        ),
      );
}

class _Banner extends StatelessWidget {
  const _Banner({required this.text, required this.color});
  final String text;
  final Color color;

  @override
  Widget build(BuildContext context) => Padding(
        padding: const EdgeInsets.only(bottom: 8),
        child: Text(text, style: TextStyle(color: color)),
      );
}
