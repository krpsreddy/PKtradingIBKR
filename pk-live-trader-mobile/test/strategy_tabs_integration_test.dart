import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:pk_live_trader_mobile/core/strategy/strategy_providers.dart';
import 'package:pk_live_trader_mobile/features/positions/positions_screen.dart';
import 'package:pk_live_trader_mobile/features/positions/strategy_position_detail_screen.dart';
import 'package:pk_live_trader_mobile/features/swing/pkj025_workspace.dart';
import 'package:pk_live_trader_mobile/features/swing/swing_screen.dart';
import 'package:pk_live_trader_mobile/features/swing/swing_tab_host.dart';
import 'package:pk_live_trader_mobile/models/portfolio.dart';
import 'package:pk_live_trader_mobile/models/strategy_dashboard.dart';
import 'package:pk_live_trader_mobile/widgets/portfolio_pnl_section.dart';
import 'package:pk_live_trader_mobile/widgets/strategy_attribution_chips.dart';
import 'package:pk_live_trader_mobile/widgets/strategy_banner.dart';
import 'package:pk_live_trader_mobile/widgets/strategy_health_panel.dart';

// ---------------------------------------------------------------- fixtures

StrategyCatalog catalog(String active) => StrategyCatalog.fromJson({
      'activeStrategyId': active,
      'strategies': [
        {'id': 'INTRADAY_SIGNAL_ENGINE', 'name': 'Intraday signal engine', 'category': 'INTRADAY', 'timeframe': '5m'},
        {'id': 'PKJ-025', 'name': 'PKJ-025 Daily RSI-2', 'category': 'DAILY_SWING', 'timeframe': '1D'},
      ],
    });

Map<String, dynamic> populatedDashboard({String bench = 'OK SPY SMA50 rising on 2026-03-02'}) => {
      'strategy': {'id': 'PKJ-025', 'name': 'PKJ-025 Daily RSI-2', 'timeframe': '1D'},
      'active': true,
      'timeframe': '1D',
      'executionMode': 'SIMULATOR',
      'lastSignalSession': '2026-03-02',
      'runState': {'lastStatus': 'OK', 'lastMessage': 'Evaluated 1 session', 'benchmarkStatus': bench},
      'currentSignals': [
        {'symbol': 'AAPL', 'signalDate': '2026-03-02', 'signalType': 'ENTRY', 'status': 'QUEUED', 'reason': 'RSI2_DIP_IN_UPTREND', 'closePrice': 200.5, 'rsi': 8.2},
      ],
      'pendingOrders': [
        {'id': 11, 'symbol': 'AAPL', 'side': 'BUY', 'status': 'PENDING_NEXT_OPEN', 'executeOn': '2026-03-03', 'quantity': 49},
        {'id': 12, 'symbol': 'NVDA', 'side': 'SELL', 'status': 'PENDING_NEXT_OPEN', 'executeOn': '2026-03-03', 'quantity': 60},
      ],
      'openPositions': [
        {'id': 7, 'symbol': 'MSFT', 'entryDate': '2026-02-26', 'entryPrice': 400.0, 'quantity': 25, 'lastClose': 410.0, 'unrealizedPnl': 250.0, 'unrealizedPct': 2.5, 'sessionsHeld': 3, 'exitCandidate': false},
        {'id': 8, 'symbol': 'NVDA', 'entryDate': '2026-02-24', 'entryPrice': 150.0, 'quantity': 60, 'lastClose': 155.0, 'unrealizedPnl': 300.0, 'unrealizedPct': 3.33, 'sessionsHeld': 5, 'exitCandidate': true, 'exitReason': 'CLOSE_ABOVE_SMA5', 'exitOn': '2026-03-03'},
      ],
      'exitCandidates': [
        {'id': 8, 'symbol': 'NVDA', 'entryDate': '2026-02-24', 'entryPrice': 150.0, 'quantity': 60, 'lastClose': 155.0, 'unrealizedPnl': 300.0, 'unrealizedPct': 3.33, 'sessionsHeld': 5, 'exitCandidate': true, 'exitReason': 'CLOSE_ABOVE_SMA5', 'exitOn': '2026-03-03'},
      ],
      'closedTrades': [
        {'symbol': 'AMD', 'entryDate': '2026-02-10', 'exitDate': '2026-02-13', 'exitReason': 'CLOSE_ABOVE_SMA5', 'realizedPnl': 120.0, 'returnPct': 1.2},
      ],
      'performance': {'closedTrades': 3, 'wins': 2, 'losses': 1, 'winRatePct': 66.7, 'profitFactor': 2.4, 'realizedPnl': 180.0, 'unrealizedPnl': 550.0, 'equity': 100730.0, 'initialEquity': 100000.0, 'returnPct': 0.73},
      'exposure': {'openPositions': 2, 'maxPositions': 10, 'grossMarketValue': 19550.0, 'exposurePct': 19.4, 'cash': 81180.0},
    };

Map<String, dynamic> blockedEmptyDashboard() {
  final d = populatedDashboard(bench: 'OK SPY SMA50 not rising (entries blocked) on 2026-12-07');
  d['currentSignals'] = [];
  d['pendingOrders'] = [];
  d['openPositions'] = [];
  d['exitCandidates'] = [];
  return d;
}

StrategyTradePage trades() => StrategyTradePage.fromJson({
      'total': 3,
      'trades': [
        {'symbol': 'AMD', 'entryDate': '2026-02-10', 'exitDate': '2026-02-13', 'exitReason': 'CLOSE_ABOVE_SMA5', 'realizedPnl': 120.0, 'returnPct': 1.2},
        {'symbol': 'QCOM', 'entryDate': '2026-02-02', 'exitDate': '2026-02-12', 'exitReason': 'MAX_HOLD', 'realizedPnl': -40.0, 'returnPct': -0.4},
        {'symbol': 'META', 'entryDate': '2026-01-20', 'exitDate': '2026-01-22', 'exitReason': 'CLOSE_ABOVE_SMA5', 'realizedPnl': 100.0, 'returnPct': 1.0},
      ],
    });

PortfolioPositions portfolio() => PortfolioPositions.fromJson({
      'activeStrategyId': 'PKJ-025',
      'filter': 'ALL',
      'strategies': [
        {'strategyId': 'INTRADAY_SIGNAL_ENGINE', 'name': 'Intraday', 'timeframe': '5m', 'active': false, 'openPositions': 0},
        {'strategyId': 'PKJ-025', 'name': 'PKJ-025', 'timeframe': '1D', 'active': true, 'openPositions': 2},
      ],
      'positions': [
        {'key': 'PKJ-025:7', 'strategyId': 'PKJ-025', 'strategyName': 'PKJ-025', 'timeframe': '1D', 'source': 'strategy_position', 'sourceId': 7, 'symbol': 'MSFT', 'side': 'LONG', 'quantity': 25, 'entryPrice': 400.0, 'mark': 410.0, 'unrealizedPnl': 250.0, 'unrealizedPct': 2.5, 'heldFor': 3, 'heldUnit': 'SESSIONS', 'exitCandidate': false, 'actionsAllowed': false},
        {'key': 'PKJ-025:8', 'strategyId': 'PKJ-025', 'strategyName': 'PKJ-025', 'timeframe': '1D', 'source': 'strategy_position', 'sourceId': 8, 'symbol': 'NVDA', 'side': 'LONG', 'quantity': 60, 'entryPrice': 150.0, 'mark': 155.0, 'unrealizedPnl': 300.0, 'unrealizedPct': 3.33, 'heldFor': 5, 'heldUnit': 'SESSIONS', 'exitCandidate': true, 'exitOn': '2026-03-03', 'exitReason': 'CLOSE_ABOVE_SMA5', 'actionsAllowed': false},
      ],
      'warnings': [],
    });

Map<String, dynamic> pnlJson() => {
      'activeStrategyId': 'PKJ-025',
      'combined': {'openPositions': 2, 'closedTrades': 141, 'realizedPnl': 4718.6, 'unrealizedPnl': 565.0, 'totalPnl': 5283.6, 'realizedIncludes': ['PKJ-025'], 'note': 'n'},
      'byStrategy': [
        {'strategyId': 'INTRADAY_SIGNAL_ENGINE', 'name': 'Intraday signal engine', 'timeframe': '5m', 'active': false, 'openPositions': 0, 'closedTrades': 5, 'wins': 3, 'losses': 2, 'profitFactor': 1.5, 'profitFactorUnit': 'R', 'realizedPnl': null, 'unrealizedPnl': 15.0, 'realizedR': 1.25, 'realizedDollarsAvailable': false},
        {'strategyId': 'PKJ-025', 'name': 'PKJ-025 Daily RSI-2', 'timeframe': '1D', 'active': true, 'openPositions': 2, 'closedTrades': 136, 'wins': 80, 'losses': 56, 'winRatePct': 58.8, 'profitFactor': 1.14, 'profitFactorUnit': 'USD', 'realizedPnl': 4718.6, 'unrealizedPnl': 550.0, 'equity': 105268.6, 'returnPct': 5.27, 'realizedDollarsAvailable': true},
      ],
      'warnings': [],
    };

Map<String, dynamic> healthJson() => {
      'activeStrategyId': 'PKJ-025',
      'strategies': [
        {'strategyId': 'INTRADAY_SIGNAL_ENGINE', 'name': 'Intraday', 'timeframe': '5m', 'active': false, 'status': 'PAUSED', 'issues': ['Auto-paper entries paused: PKJ-025 is the active strategy'], 'entriesPaused': true, 'scanningEnabled': true, 'executionMode': 'MANUAL_ASSIST', 'positions': {'open': 0}},
        {'strategyId': 'PKJ-025', 'name': 'PKJ-025', 'timeframe': '1D', 'active': true, 'status': 'WARN', 'issues': ['95 of 136 universe symbols have no candle for 2026-12-07'],
          'run': {'lastStatus': 'OK', 'lastEvaluatedSession': '2026-12-07', 'expectedSession': '2026-12-07', 'stale': false},
          'benchmark': {'symbol': 'SPY', 'status': 'OK SPY SMA50 not rising (entries blocked) on 2026-12-07', 'entriesBlocked': true},
          'candles': {'expectedSession': '2026-12-07', 'universe': 136, 'current': 41, 'stale': 95, 'staleSymbols': ['AVGO', 'CRWD']},
          'positions': {'open': 0, 'max': 10}, 'execution': {'mode': 'SIMULATOR'}, 'scheduler': {'cron': '0 30 6,17 * * MON-SAT'}},
      ],
      'platform': {'backend': 'UP', 'simulatedFillsOnly': true, 'broker': {'status': 'DISCONNECTED', 'connected': false}},
    };

Widget host(Widget child, List<Override> overrides) => ProviderScope(
      overrides: overrides,
      child: MaterialApp(home: Scaffold(body: child)),
    );

// ---------------------------------------------------------------- tests

void main() {
  group('Swing tab host', () {
    testWidgets('PKJ-025 active shows the daily workspace; toggle reaches the legacy scanner', (tester) async {
      await tester.pumpWidget(host(const SwingTabHost(), [
        strategyCatalogProvider.overrideWith((ref) async => catalog('PKJ-025')),
        strategyDashboardProvider.overrideWith((ref, id) async => StrategyDashboard.fromJson(populatedDashboard())),
        strategyTradesProvider.overrideWith((ref, id) async => trades()),
        strategyHealthProvider.overrideWith((ref) async => null),
      ]));
      await tester.pumpAndSettle();
      expect(find.text('PKJ-025 workspace'), findsOneWidget);
      expect(find.byType(Pkj025Workspace), findsOneWidget);
      expect(find.textContaining('DAILY SWING WORKSPACE'), findsOneWidget);
      expect(find.byType(SwingScreen), findsNothing);
      await tester.tap(find.text('Legacy swing scanner'));
      await tester.pump();
      expect(find.byType(SwingScreen), findsOneWidget);
      expect(find.byType(Pkj025Workspace), findsNothing);
    });

    testWidgets('intraday active keeps the existing swing screen with no toggle', (tester) async {
      await tester.pumpWidget(host(const SwingTabHost(), [
        strategyCatalogProvider.overrideWith((ref) async => catalog('INTRADAY_SIGNAL_ENGINE')),
      ]));
      await tester.pump();
      await tester.pump();
      expect(find.byType(SwingScreen), findsOneWidget);
      expect(find.text('Legacy swing scanner'), findsNothing);
    });

    testWidgets('switching strategy at runtime swaps the Swing tab', (tester) async {
      final active = StateProvider<String>((ref) => 'INTRADAY_SIGNAL_ENGINE');
      final container = ProviderContainer(overrides: [
        strategyCatalogProvider.overrideWith((ref) async => catalog(ref.watch(active))),
        strategyDashboardProvider.overrideWith((ref, id) async => StrategyDashboard.fromJson(populatedDashboard())),
        strategyTradesProvider.overrideWith((ref, id) async => trades()),
        strategyHealthProvider.overrideWith((ref) async => null),
      ]);
      addTearDown(container.dispose);
      await tester.pumpWidget(UncontrolledProviderScope(
          container: container, child: const MaterialApp(home: Scaffold(body: SwingTabHost()))));
      await tester.pump();
      await tester.pump();
      expect(find.byType(SwingScreen), findsOneWidget);
      container.read(active.notifier).state = 'PKJ-025';
      await tester.pumpAndSettle();
      expect(find.byType(Pkj025Workspace), findsOneWidget);
    });
  });

  group('PKJ-025 workspace sections (fixtures)', () {
    Future<void> pumpSections(WidgetTester tester, StrategyDashboard d,
        {StrategyHealthEntry? health, StrategyTradePage? t}) async {
      await tester.pumpWidget(MaterialApp(
          home: Scaffold(
              body: ListView(children: Pkj025WorkspaceBody.sections(d, health: health, trades: t)))));
    }

    testWidgets('populated: signals, pending orders, positions, exits, history, performance', (tester) async {
      await pumpSections(tester, StrategyDashboard.fromJson(populatedDashboard()), t: trades());
      expect(find.textContaining('Signals (1)'), findsOneWidget);
      expect(find.textContaining('AAPL ENTRY'), findsOneWidget);
      expect(find.textContaining('Pending next-open orders (2)'), findsOneWidget);
      expect(find.text('BUY AAPL ×49'), findsOneWidget);
      expect(find.textContaining('Open positions (2)'), findsOneWidget);
      expect(find.textContaining('MSFT ×25'), findsOneWidget);
      expect(find.textContaining('Exit candidates (1)'), findsOneWidget);
      expect(find.textContaining('CLOSE_ABOVE_SMA5 · exits 2026-03-03'), findsOneWidget);
      expect(find.text('Entries allowed'), findsOneWidget);
      expect(find.textContaining('1D · completed daily candles'), findsOneWidget);
      await tester.scrollUntilVisible(find.textContaining('Trade history (3)'), 300);
      expect(find.textContaining('QCOM'), findsOneWidget);
      expect(find.text('Profit factor'), findsOneWidget);
    });

    testWidgets('blocked by SPY filter: empty states explain why', (tester) async {
      final health = StrategyHealth.fromJson(healthJson()).byId('PKJ-025');
      await pumpSections(tester, StrategyDashboard.fromJson(blockedEmptyDashboard()), health: health);
      expect(find.text('Blocking new entries'), findsOneWidget);
      expect(find.textContaining('SPY filter is blocking entries'), findsWidgets);
      expect(find.textContaining('No entries are queued while the filter blocks them'), findsOneWidget);
      expect(find.textContaining('41 / 136 (95 stale)'), findsOneWidget);
    });
  });

  group('Positions tab', () {
    testWidgets('lists daily positions with strategy badges and filters by strategy', (tester) async {
      await tester.pumpWidget(host(const PositionsScreen(), [
        portfolioPositionsProvider.overrideWith((ref) async => portfolio()),
      ]));
      await tester.pumpAndSettle();
      expect(find.text('All (2)'), findsOneWidget);
      expect(find.text('Intraday (0)'), findsOneWidget);
      expect(find.text('PKJ-025 (2)'), findsOneWidget);
      expect(find.byType(StrategyPositionTile), findsNWidgets(2));
      expect(find.text('No open intraday paper positions'), findsOneWidget);
      expect(find.text('EXIT NEXT OPEN'), findsOneWidget);

      await tester.tap(find.text('Intraday (0)'));
      await tester.pumpAndSettle();
      expect(find.byType(StrategyPositionTile), findsNothing);
      expect(find.text('No open intraday paper positions'), findsOneWidget);

      await tester.tap(find.text('PKJ-025 (2)'));
      await tester.pumpAndSettle();
      expect(find.byType(StrategyPositionTile), findsNWidgets(2));
      expect(find.text('No open intraday paper positions'), findsNothing);
    });

    testWidgets('PKJ position detail is read-only', (tester) async {
      await tester.pumpWidget(MaterialApp(home: StrategyPositionDetailScreen(position: portfolio().positions[1])));
      expect(find.textContaining('next open 2026-03-03'), findsOneWidget);
      expect(find.textContaining('Read-only'), findsOneWidget);
      expect(find.byType(ElevatedButton), findsNothing);
      expect(find.byType(FilledButton), findsNothing);
      expect(find.textContaining('Exit market'), findsNothing);
    });
  });

  group('P&L, Monitor, Scanner, Intraday', () {
    testWidgets('combined P&L equals the sum of per-strategy dollars', (tester) async {
      final p = PortfolioPnl.fromJson(pnlJson());
      final realized = p.byStrategy.map((s) => s.realizedPnl ?? 0).fold<double>(0, (a, b) => a + b);
      final unrealized = p.byStrategy.map((s) => s.unrealizedPnl ?? 0).fold<double>(0, (a, b) => a + b);
      expect(p.realizedPnl, closeTo(realized, 0.001));
      expect(p.unrealizedPnl, closeTo(unrealized, 0.001));
      expect(p.totalPnl, closeTo(realized + unrealized, 0.001));
      await tester.pumpWidget(MaterialApp(home: Scaffold(body: SingleChildScrollView(child: PortfolioPnlView(pnl: p)))));
      expect(find.text('Combined (all strategies)'), findsOneWidget);
      expect(find.text('1.25R'), findsOneWidget);
      expect(find.text('\$5283.60'), findsOneWidget);
      expect(find.textContaining('PKJ-025 Daily RSI-2 · ACTIVE'), findsOneWidget);
    });

    testWidgets('monitor health shows SPY block, stale candles and platform', (tester) async {
      await tester.pumpWidget(MaterialApp(
          home: Scaffold(body: SingleChildScrollView(child: StrategyHealthView(health: StrategyHealth.fromJson(healthJson()))))));
      expect(find.textContaining('PKJ-025 · ACTIVE'), findsOneWidget);
      expect(find.text('Blocking entries'), findsOneWidget);
      expect(find.text('41 / 136'), findsOneWidget);
      expect(find.textContaining('95 stale'), findsOneWidget);
      expect(find.text('Paused'), findsOneWidget);
      expect(find.text('Platform'), findsOneWidget);
      expect(find.text('Yes'), findsOneWidget);
    });

    testWidgets('scanner rows get strategy attribution chips', (tester) async {
      final map = attributionFromDashboard(StrategyDashboard.fromJson(populatedDashboard()));
      expect(map['AAPL'], ['PKJ-025 signal', 'PKJ-025 buy next open']);
      expect(map['NVDA'], ['PKJ-025 sell next open', 'PKJ-025 exiting']);
      expect(map['MSFT'], ['PKJ-025 open']);
      await tester.pumpWidget(host(const Column(children: [
        StrategyAttributionChips(symbol: 'aapl'),
        StrategyAttributionChips(symbol: 'TSLA'),
      ]), [scannerAttributionProvider.overrideWithValue(map)]));
      expect(find.text('PKJ-025 signal'), findsOneWidget);
      expect(find.text('PKJ-025 buy next open'), findsOneWidget);
    });

    testWidgets('intraday banner only when another strategy is active', (tester) async {
      await tester.pumpWidget(host(const IntradayStrategyBanner(),
          [activeStrategyIdProvider.overrideWithValue('PKJ-025')]));
      expect(find.textContaining('new intraday auto-paper entries are paused'), findsOneWidget);
      await tester.pumpWidget(host(const IntradayStrategyBanner(),
          [activeStrategyIdProvider.overrideWithValue('INTRADAY_SIGNAL_ENGINE')]));
      expect(find.textContaining('paused'), findsNothing);
    });
  });
}
