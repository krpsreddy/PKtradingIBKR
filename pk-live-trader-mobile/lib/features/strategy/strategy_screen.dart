import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../core/navigation/app_shell_tab.dart';
import '../../core/navigation/shell_tab_index_provider.dart';
import '../../core/theme/pk_theme.dart';
import '../../models/strategy_dashboard.dart';
import '../../core/strategy/strategy_providers.dart';
import '../../services/api/strategy_api.dart';
import '../../widgets/strategy_dashboard_sections.dart';

export '../../widgets/strategy_dashboard_sections.dart' show strategyDashboardSections;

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
  StrategyController(this._api, {this.onSwitched}) : super(const StrategyViewState());

  final StrategyApi _api;

  /// Called after a successful switch so every strategy-aware tab refetches.
  final void Function()? onSwitched;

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
      onSwitched?.call();
      await load(view: id);
    } catch (e) {
      state = state.copyWith(
          loading: false, error: 'Could not switch strategy: $e');
    }
  }
}

final strategyControllerProvider =
    StateNotifierProvider<StrategyController, StrategyViewState>(
  (ref) => StrategyController(ref.watch(strategyApiProvider),
      onSwitched: () => refreshStrategyData(
          ref.read(strategyRefreshTickProvider.notifier),
          force: true)),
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
      onRefresh: () {
        refreshStrategyData(ref.read(strategyRefreshTickProvider.notifier), force: true);
        return ctl.load();
      },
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
    return StrategyCard(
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
