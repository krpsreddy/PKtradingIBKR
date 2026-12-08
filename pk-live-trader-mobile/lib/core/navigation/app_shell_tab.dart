import 'package:flutter/material.dart';

import '../../features/intraday/intraday_screen.dart';
import '../../features/monitor/monitor_screen.dart';
import '../../features/pnl/pnl_screen.dart';
import '../../features/positions/positions_screen.dart';
import '../../features/scanner/scanner_v2_screen.dart';
import '../../features/strategy/strategy_screen.dart';
import '../../features/swing/swing_tab_host.dart';

/// Bottom navigation tabs — extend here (e.g. DISCOVERY, TRADINGVIEW) without renaming routes.
enum AppShellTab {
  intraday(Icons.bolt, 'Intraday'),
  swing(Icons.trending_up, 'Swing'),
  positions(Icons.account_balance_wallet, 'Positions'),
  pnl(Icons.show_chart, 'PnL'),
  monitor(Icons.monitor_heart, 'Monitor'),
  scanner(Icons.document_scanner_outlined, 'Scanner'),
  strategy(Icons.tune, 'Strategy');

  const AppShellTab(this.icon, this.label);

  final IconData icon;
  final String label;

  Widget buildPage() => switch (this) {
        AppShellTab.intraday => const IntradayScreen(),
        AppShellTab.swing => const SwingTabHost(),
        AppShellTab.positions => const PositionsScreen(),
        AppShellTab.pnl => const PnlScreen(),
        AppShellTab.monitor => const MonitorScreen(),
        AppShellTab.scanner => const ScannerV2Screen(),
        AppShellTab.strategy => const StrategyScreen(),
      };

  static List<AppShellTab> get mainTabs => AppShellTab.values;
}
