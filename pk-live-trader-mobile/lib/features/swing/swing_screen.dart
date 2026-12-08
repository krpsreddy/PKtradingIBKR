import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../core/config/backend_config.dart';
import '../../core/navigation/app_shell_tab.dart';
import '../../core/navigation/shell_tab_index_provider.dart';
import '../../core/theme/pk_theme.dart';
import '../../core/util/list_padding.dart';
import '../../models/swing_opportunity.dart';
import '../../services/polling/swing_portfolio_repository.dart';
import '../../services/polling/swing_repository.dart';
import '../../services/polling/swing_validation_repository.dart';
import '../../widgets/connection_banner.dart';
import '../../widgets/swing_opportunity_card.dart';
import '../../widgets/swing_runtime_banner.dart';
import 'swing_action_groups.dart';
import 'swing_collapsible_sections.dart';
import 'swing_portfolio_screen.dart';

/// Phase 230.1 — BEST / LONGS / SHORTS / PORTFOLIO swing workflow.
class SwingScreen extends ConsumerStatefulWidget {
  const SwingScreen({super.key});

  @override
  ConsumerState<SwingScreen> createState() => _SwingScreenState();
}

class _SwingScreenState extends ConsumerState<SwingScreen> with TickerProviderStateMixin {
  late final TabController _mainTabs;
  final Set<int> _visitedTabs = {};
  bool _validationRequested = false;

  @override
  void initState() {
    super.initState();
    _mainTabs = TabController(length: 4, vsync: this);
    _mainTabs.addListener(_onMainTabChanged);
    // Also load when mounted while the Swing tab is already visible (legacy toggle).
    WidgetsBinding.instance.addPostFrameCallback((_) {
      if (mounted) _loadWhenActiveAndReady();
    });
  }

  bool get _isSwingShellTab =>
      ref.read(shellTabIndexProvider) == AppShellTab.swing.index;

  void _loadWhenActiveAndReady() {
    if (!_isSwingShellTab) return;
    if (!ref.read(backendConfigProvider).ready) return;
    _loadForTab(_mainTabs.index);
  }

  @override
  void dispose() {
    _mainTabs.removeListener(_onMainTabChanged);
    _mainTabs.dispose();
    super.dispose();
  }

  void _onMainTabChanged() {
    if (_mainTabs.indexIsChanging) return;
    setState(() {});
    _loadForTab(_mainTabs.index);
  }

  void _ensureValidation() {
    if (_validationRequested) return;
    _validationRequested = true;
    ref.read(swingValidationProvider.notifier).load();
  }

  void _loadForTab(int index) {
    if (_visitedTabs.contains(index)) return;
    _visitedTabs.add(index);
    switch (index) {
      case 0:
        _ensureValidation();
        ref.read(swingStateProvider.notifier).loadForBestTab();
      case 1:
        _ensureValidation();
        ref.read(swingStateProvider.notifier).loadLongsIfNeeded();
      case 2:
        _ensureValidation();
        ref.read(swingStateProvider.notifier).loadShortsIfNeeded(force: true);
      case 3:
        ref.read(swingPortfolioProvider.notifier).load();
    }
  }

  Future<void> _refresh() async {
    final repo = ref.read(swingStateProvider.notifier);
    switch (_mainTabs.index) {
      case 0:
        _ensureValidation();
        await repo.refreshOpportunities();
      case 1:
        _ensureValidation();
        await repo.loadLongs();
      case 2:
        _ensureValidation();
        await repo.loadShortsIfNeeded(force: true);
      case 3:
        await ref.read(swingPortfolioProvider.notifier).load();
    }
  }

  @override
  Widget build(BuildContext context) {
    ref.listen(shellTabIndexProvider, (prev, next) {
      if (next == AppShellTab.swing.index) {
        Future.microtask(_loadWhenActiveAndReady);
      }
    });
    ref.listen(backendConfigProvider, (prev, next) {
      if (next.ready && (prev == null || !prev.ready)) {
        Future.microtask(_loadWhenActiveAndReady);
      }
    });

    final state = ref.watch(swingStateProvider);
    final validation = ref.watch(swingValidationProvider);
    final best = todaysBestEntries(state.longs, state.shorts);
    final longSections = groupLongSwings(state.longs);
    final shortSections = groupShortSwings(state.shorts);

    return Column(
      crossAxisAlignment: CrossAxisAlignment.stretch,
      children: [
        const Padding(
          padding: EdgeInsets.fromLTRB(12, 12, 12, 0),
          child: ConnectionBanner(),
        ),
        TabBar(
          controller: _mainTabs,
          isScrollable: true,
          labelColor: PkTheme.text,
          unselectedLabelColor: PkTheme.muted,
          indicatorColor: PkTheme.green,
          labelStyle: const TextStyle(fontSize: 11, fontWeight: FontWeight.w700, letterSpacing: 0.8),
          tabs: const [
            Tab(text: 'BEST'),
            Tab(text: 'LONGS'),
            Tab(text: 'SHORTS'),
            Tab(text: 'PORTFOLIO'),
          ],
        ),
        if (_mainTabs.index < 3) ...[
          SwingRuntimeBanner(
            symbolsAnalyzed: state.symbolsAnalyzed,
            historyCoveragePct: state.historyCoveragePct,
            lastRefresh: state.refreshedAt,
            accuracy90d: validation.dashboard?.scannerBanner90d,
          ),
          Padding(
            padding: const EdgeInsets.symmetric(horizontal: 12),
            child: Row(
              children: [
                Text(
                  _tabSubtitle(_mainTabs.index),
                  style: const TextStyle(
                    fontSize: 11,
                    fontWeight: FontWeight.w700,
                    color: PkTheme.muted,
                    letterSpacing: 1.2,
                  ),
                ),
                const Spacer(),
                TextButton(
                  onPressed: state.anyLoading ? null : _refresh,
                  child: Text(state.anyLoading ? 'Refreshing…' : 'Refresh'),
                ),
              ],
            ),
          ),
          if (state.longsError != null || state.shortsError != null)
            Padding(
              padding: const EdgeInsets.symmetric(horizontal: 12),
              child: Text(
                state.longsError ?? state.shortsError ?? '',
                style: const TextStyle(color: PkTheme.red, fontSize: 12),
              ),
            ),
        ],
        Expanded(
          child: TabBarView(
            controller: _mainTabs,
            children: [
              _SwingBestTab(
                entries: best,
                loading: state.anyLoading,
                onRefresh: _refresh,
              ),
              _SwingDirectionTab(
                sections: longSections,
                defaultExpanded: kLongSectionExpanded,
                loading: state.anyLoading,
                emptyMessage: 'No long swings — refresh after daily candles hydrate.',
                onRefresh: _refresh,
              ),
              _SwingDirectionTab(
                sections: shortSections,
                defaultExpanded: kShortSectionExpanded,
                loading: state.anyLoading,
                emptyMessage: 'No PUT candidates — bearish regimes appear when structure breaks down.',
                onRefresh: _refresh,
              ),
              const SwingPortfolioScreen(),
            ],
          ),
        ),
      ],
    );
  }

  String _tabSubtitle(int index) => switch (index) {
        0 => 'MORNING DECISIONS',
        1 => 'BULLISH SETUPS',
        2 => 'BEARISH SETUPS',
        _ => '',
      };
}

class _ResearchNote extends StatelessWidget {
  const _ResearchNote();

  @override
  Widget build(BuildContext context) {
    return const Text(
      'Research only. Grades and actions here are not orders.',
      style: TextStyle(fontSize: 11, height: 1.3, color: PkTheme.yellow),
    );
  }
}

class _SwingBestTab extends StatelessWidget {
  const _SwingBestTab({
    required this.entries,
    required this.loading,
    required this.onRefresh,
  });

  final List<SwingOpportunity> entries;
  final bool loading;
  final Future<void> Function() onRefresh;

  @override
  Widget build(BuildContext context) {
    return RefreshIndicator(
      onRefresh: onRefresh,
      child: ListView(
        padding: screenListPadding(context),
        physics: const AlwaysScrollableScrollPhysics(),
        children: [
          const _ResearchNote(),
          const SizedBox(height: 8),
          const Text(
            "TODAY'S BEST ENTRIES",
            style: TextStyle(
              fontSize: 11,
              fontWeight: FontWeight.w700,
              color: PkTheme.muted,
              letterSpacing: 1.2,
            ),
          ),
          const SizedBox(height: 4),
          const Text(
            'Entry A+ and A · actionable BUY NOW / PULLBACK / PUT NOW / bounce · top 10',
            style: TextStyle(fontSize: 10, color: PkTheme.muted, height: 1.3),
          ),
          const SizedBox(height: 12),
          if (entries.isEmpty && !loading)
            const Text(
              'No A+/A actionable setups yet — check LONGS and SHORTS or refresh.',
              style: TextStyle(color: PkTheme.muted),
            )
          else if (loading && entries.isEmpty)
            const Padding(
              padding: EdgeInsets.all(32),
              child: Center(child: CircularProgressIndicator(strokeWidth: 2)),
            )
          else
            ...entries.map(
              (o) => SwingOpportunityCard(opp: o, compactMove: true, tradingFocused: true),
            ),
        ],
      ),
    );
  }
}

class _SwingDirectionTab extends StatelessWidget {
  const _SwingDirectionTab({
    required this.sections,
    required this.defaultExpanded,
    required this.loading,
    required this.emptyMessage,
    required this.onRefresh,
  });

  final List<SwingActionSection> sections;
  final Map<String, bool> defaultExpanded;
  final bool loading;
  final String emptyMessage;
  final Future<void> Function() onRefresh;

  @override
  Widget build(BuildContext context) {
    return RefreshIndicator(
      onRefresh: onRefresh,
      child: ListView(
        padding: screenListPadding(context),
        physics: const AlwaysScrollableScrollPhysics(),
        children: [
          const _ResearchNote(),
          const SizedBox(height: 8),
          SwingCollapsibleSections(
            sections: sections,
            defaultExpanded: defaultExpanded,
            loading: loading,
            emptyMessage: emptyMessage,
          ),
        ],
      ),
    );
  }
}
