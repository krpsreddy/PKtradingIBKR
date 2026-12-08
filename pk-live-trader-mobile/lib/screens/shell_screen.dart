import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../core/config/app_config.dart';
import '../core/config/backend_config.dart';
import '../core/navigation/app_shell_tab.dart';
import '../core/navigation/shell_tab_index_provider.dart';
import '../core/strategy/strategy_providers.dart';
import '../core/theme/pk_theme.dart';
import '../services/polling/live_trader_repository.dart';
import '../services/polling/monitor_repository.dart';
import '../widgets/runtime_banner.dart';

class ShellScreen extends ConsumerStatefulWidget {
  const ShellScreen({super.key});

  @override
  ConsumerState<ShellScreen> createState() => _ShellScreenState();
}

class _ShellScreenState extends ConsumerState<ShellScreen> {
  int _index = 0;

  void _onTabSelected(int i) {
    setState(() => _index = i);
    ref.read(shellTabIndexProvider.notifier).state = i;
    if (ref.read(backendConfigProvider).ready) {
      _applyTabPolicy(i);
    }
  }

  /// Dashboard polls globally; quotes only on tabs that show live marks.
  void _applyTabPolicy(int index) {
    final tab = AppShellTab.mainTabs[index];
    final live = ref.read(liveTerminalProvider.notifier);
    final monitor = ref.read(monitorProvider.notifier);
    // Strategy-aware tabs read the active strategy and its data from the backend.
    refreshStrategyData(ref.read(strategyRefreshTickProvider.notifier));

    switch (tab) {
      case AppShellTab.intraday:
        live.setQuoteRefreshInterval(AppConfig.quotesInterval);
        monitor.setRefreshInterval(null);
        live.refreshNow();
      case AppShellTab.swing:
      case AppShellTab.strategy:
        live.setQuoteRefreshInterval(null);
        monitor.setRefreshInterval(null);
      case AppShellTab.positions:
        live.setQuoteRefreshInterval(AppConfig.quotesInterval);
        monitor.setRefreshInterval(null);
        live.refreshNow();
      case AppShellTab.pnl:
        live.setQuoteRefreshInterval(AppConfig.quotesInterval);
        monitor.setRefreshInterval(null);
        live.refreshNow();
      case AppShellTab.monitor:
        live.setQuoteRefreshInterval(null);
        monitor.setRefreshInterval(AppConfig.monitorInterval);
        monitor.refresh();
      case AppShellTab.scanner:
        live.setQuoteRefreshInterval(null);
        monitor.setRefreshInterval(null);
    }
  }

  @override
  Widget build(BuildContext context) {
    final tabs = AppShellTab.mainTabs;

    ref.listen(backendConfigProvider, (prev, next) {
      if (!next.ready) return;
      final becameReady = prev == null || !prev.ready;
      if (becameReady) {
        WidgetsBinding.instance
            .addPostFrameCallback((_) => _applyTabPolicy(_index));
      }
    });

    return Scaffold(
      appBar: AppBar(
        toolbarHeight: 46,
        title: const Text('PK Live Trader',
            style: TextStyle(fontSize: 15, fontWeight: FontWeight.w700)),
        backgroundColor: PkTheme.bg,
      ),
      body: Column(
        children: [
          const RuntimeBanner(),
          Expanded(
            child: IndexedStack(
              index: _index,
              children: [for (final t in tabs) t.buildPage()],
            ),
          ),
        ],
      ),
      bottomNavigationBar: NavigationBar(
        height: 60,
        selectedIndex: _index,
        onDestinationSelected: _onTabSelected,
        backgroundColor: PkTheme.panel,
        indicatorColor: PkTheme.green.withValues(alpha: 0.2),
        destinations: [
          for (final t in tabs)
            NavigationDestination(icon: Icon(t.icon), label: t.label),
        ],
      ),
    );
  }
}
