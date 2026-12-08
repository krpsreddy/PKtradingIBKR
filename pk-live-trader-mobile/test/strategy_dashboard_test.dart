import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:pk_live_trader_mobile/features/strategy/strategy_screen.dart';
import 'package:pk_live_trader_mobile/models/strategy_dashboard.dart';

Map<String, dynamic> _dash() => {
      'strategy': {
        'id': 'PKJ-025',
        'name': 'PKJ-025 Daily RSI-2',
        'timeframe': '1D'
      },
      'active': true,
      'timeframe': '1D',
      'executionMode': 'SIMULATOR',
      'lastSignalSession': '2026-03-02',
      'runState': {
        'lastStatus': 'OK',
        'lastMessage': 'Evaluated 1 session',
        'benchmarkStatus': 'OK SPY SMA50 rising'
      },
      'currentSignals': [
        {
          'symbol': 'AAPL',
          'signalDate': '2026-03-02',
          'signalType': 'ENTRY',
          'status': 'QUEUED',
          'reason': 'RSI2_DIP_IN_UPTREND',
          'closePrice': 200.5,
          'rsi': 8.2
        }
      ],
      'pendingOrders': [
        {
          'id': 7,
          'symbol': 'AAPL',
          'side': 'BUY',
          'status': 'PENDING_NEXT_OPEN',
          'executeOn': '2026-03-03'
        }
      ],
      'openPositions': [
        {
          'symbol': 'MSFT',
          'entryDate': '2026-02-27',
          'entryPrice': 400.0,
          'quantity': 25,
          'lastClose': 410.0,
          'unrealizedPnl': 250.0,
          'unrealizedPct': 2.5,
          'sessionsHeld': 3,
          'exitCandidate': true,
          'exitReason': 'CLOSE_ABOVE_SMA5',
          'exitOn': '2026-03-03'
        }
      ],
      'exitCandidates': [
        {
          'symbol': 'MSFT',
          'entryDate': '2026-02-27',
          'entryPrice': 400.0,
          'quantity': 25,
          'unrealizedPnl': 250.0,
          'unrealizedPct': 2.5,
          'sessionsHeld': 3,
          'exitCandidate': true,
          'exitReason': 'CLOSE_ABOVE_SMA5',
          'exitOn': '2026-03-03'
        }
      ],
      'closedTrades': [
        {
          'symbol': 'NVDA',
          'entryDate': '2026-02-10',
          'exitDate': '2026-02-13',
          'exitReason': 'MAX_HOLD',
          'realizedPnl': -120.5,
          'returnPct': -1.2
        }
      ],
      'performance': {
        'closedTrades': 1,
        'winRatePct': 0,
        'profitFactor': null,
        'realizedPnl': -120.5,
        'unrealizedPnl': 250.0,
        'equity': 100129.5,
        'returnPct': 0.13
      },
      'exposure': {
        'exposurePct': 10.2,
        'grossMarketValue': 10250.0,
        'cash': 89879.5,
        'maxPositions': 10
      },
    };

void main() {
  test('parses strategy catalog and PKJ-025 dashboard', () {
    final cat = StrategyCatalog.fromJson({
      'activeStrategyId': 'PKJ-025',
      'strategies': [
        {'id': 'INTRADAY_SIGNAL_ENGINE', 'timeframe': '5m'},
        {'id': 'PKJ-025', 'name': 'PKJ-025', 'timeframe': '1D'},
      ],
    });
    expect(cat.active?.timeframe, '1D');
    final d = StrategyDashboard.fromJson(_dash());
    expect(d.signals.single.rsi, 8.2);
    expect(d.pendingOrders.single.executeOn, '2026-03-03');
    expect(d.exitCandidates.single.exitReason, 'CLOSE_ABOVE_SMA5');
    expect(d.profitFactor, isNull);
    expect(d.exposurePct, 10.2);
  });

  testWidgets('renders selector and dashboard sections', (tester) async {
    final cat = StrategyCatalog.fromJson({
      'activeStrategyId': 'PKJ-025',
      'strategies': [
        {
          'id': 'INTRADAY_SIGNAL_ENGINE',
          'timeframe': '5m',
          'executionSemantics': 'existing'
        },
        {
          'id': 'PKJ-025',
          'name': 'PKJ-025 Daily RSI-2',
          'timeframe': '1D',
          'executionSemantics': 'next open'
        },
      ],
    });
    String? activated;
    await tester.pumpWidget(MaterialApp(
      home: Scaffold(
        body: SingleChildScrollView(
            child: Column(children: [
          StrategySelectorCard(
              catalog: cat,
              viewing: 'PKJ-025',
              onView: (_) {},
              onActivate: (id) => activated = id),
          ...strategyDashboardSections(StrategyDashboard.fromJson(_dash())),
        ])),
      ),
    ));
    expect(find.text('ACTIVE'), findsOneWidget);
    expect(find.textContaining('Pending next-open orders (1)'), findsOneWidget);
    expect(find.textContaining('Exit candidates (1)'), findsOneWidget);
    expect(find.text('Realized'), findsOneWidget);
    await tester.ensureVisible(find.text('Activate'));
    await tester.tap(find.text('Activate'));
    expect(activated, 'INTRADAY_SIGNAL_ENGINE');
  });
}
