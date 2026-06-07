import 'package:flutter/material.dart';

import '../core/theme/pk_theme.dart';
import '../models/trading_readiness.dart';

/// Phase 241 — single-card answer: can the bot trade right now?
class TradingReadinessCard extends StatelessWidget {
  const TradingReadinessCard({
    super.key,
    required this.readiness,
    this.loading = false,
    this.error,
  });

  final TradingReadiness? readiness;
  final bool loading;
  final String? error;

  static const _allChecks = [
    'IBKR_CONNECTED',
    'IBKR_READY',
    'IBKR_STREAMING',
    'SCANNER_RUNNING',
    'SCANNING_ENABLED',
    'INTEGRITY_LIVE',
    'ALLOWS_EXECUTION',
    'PAPER_EXECUTION_ENABLED',
    'QUALIFIED_OPPORTUNITIES',
    'AUTO_EXECUTION_ON',
    'MARKET_OPEN',
    'RVOL_HEALTHY',
  ];

  @override
  Widget build(BuildContext context) {
    if (loading) {
      return const Card(
        child: Padding(
          padding: EdgeInsets.all(16),
          child: LinearProgressIndicator(minHeight: 2),
        ),
      );
    }
    if (error != null) {
      return Card(
        child: Padding(
          padding: const EdgeInsets.all(16),
          child: Text(error!, style: const TextStyle(fontSize: 12, color: PkTheme.red)),
        ),
      );
    }
    final r = readiness;
    if (r == null) {
      return const Card(
        child: Padding(
          padding: EdgeInsets.all(16),
          child: Text('No readiness data', style: TextStyle(fontSize: 12, color: PkTheme.muted)),
        ),
      );
    }

    final ready = r.tradingReady;
    final headerColor = ready ? PkTheme.green : PkTheme.red;
    final headerIcon = ready ? '🟢' : '🔴';
    final headerText = ready ? 'READY TO TRADE' : 'BLOCKED';

    return Card(
      child: Padding(
        padding: const EdgeInsets.all(14),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            const Text(
              'TRADING READINESS',
              style: TextStyle(fontSize: 11, fontWeight: FontWeight.w700, color: PkTheme.muted, letterSpacing: 1.2),
            ),
            const SizedBox(height: 10),
            Row(
              children: [
                Text(headerIcon, style: const TextStyle(fontSize: 18)),
                const SizedBox(width: 8),
                Text(
                  headerText,
                  style: TextStyle(fontSize: 16, fontWeight: FontWeight.w800, color: headerColor),
                ),
              ],
            ),
            if (!ready) ...[
              const SizedBox(height: 12),
              ..._statusRows(r),
            ],
            const SizedBox(height: 14),
            const Divider(height: 1),
            const SizedBox(height: 10),
            _detailRow('IBKR Streams', '${r.verifiedStreams} / ${r.maxStreams}'),
            _detailRow('Integrity', r.integrityState),
            _detailRow('Scanner', r.scannerRunning ? 'RUNNING' : 'OFF'),
            _detailRow('RVOL', r.rvolDataFailure ? 'DATA FAILURE' : r.rvolHealthState),
            _detailRow('Execution', r.executionMode),
            _detailRow('Qualified Opportunities', '${r.qualifiedOpportunityCount}'),
            _detailRow('Active Positions', '${r.activePositions} / ${r.maxPositions}'),
          ],
        ),
      ),
    );
  }

  List<Widget> _statusRows(TradingReadiness r) {
    final blocked = r.blockingReasons.toSet();
    final satisfied = r.satisfiedChecks.toSet();
    final rows = <Widget>[];

    for (final reason in r.blockingReasons) {
      rows.add(_checkLine(false, reason));
    }

    for (final check in _allChecks) {
      if (blocked.any((b) => _mapsToCheck(b, check))) continue;
      if (satisfied.contains(check) || _implicitSatisfied(r, check)) {
        rows.add(_checkLine(true, check));
      }
    }
    return rows;
  }

  static bool _mapsToCheck(String blocker, String check) {
    return switch (blocker) {
      'IBKR_DISCONNECTED' => check == 'IBKR_CONNECTED',
      'IBKR_NOT_READY' => check == 'IBKR_READY',
      'NO_VERIFIED_STREAMS' => check == 'IBKR_STREAMING',
      'SCANNER_OFF' => check == 'SCANNER_RUNNING' || check == 'SCANNING_ENABLED',
      'INTEGRITY_DEGRADED' || 'INTEGRITY_STALE' => check.startsWith('INTEGRITY_'),
      'RVOL_DATA_FAILURE' => check == 'RVOL_HEALTHY',
      'AUTO_EXECUTION_DISABLED' => check == 'AUTO_EXECUTION_ON',
      'PAPER_EXECUTION_DISABLED' => check == 'PAPER_EXECUTION_ENABLED',
      'NO_QUALIFIED_OPPORTUNITIES' => check == 'QUALIFIED_OPPORTUNITIES',
      'POSITION_LIMIT_REACHED' => false,
      'MARKET_CLOSED' => check == 'MARKET_OPEN',
      _ => false,
    };
  }

  static bool _implicitSatisfied(TradingReadiness r, String check) {
    return switch (check) {
      'IBKR_CONNECTED' => r.ibkrConnected,
      'IBKR_READY' => r.ibkrReady,
      'IBKR_STREAMING' => r.ibkrStreaming,
      'SCANNER_RUNNING' => r.scannerRunning,
      'SCANNING_ENABLED' => r.scanningEnabled,
      'INTEGRITY_LIVE' => r.integrityState == 'LIVE',
      'ALLOWS_EXECUTION' => r.allowsExecution,
      'PAPER_EXECUTION_ENABLED' => r.paperExecutionEnabled,
      'QUALIFIED_OPPORTUNITIES' => r.qualifiedOpportunityCount > 0,
      'RVOL_HEALTHY' => !r.rvolDataFailure && r.rvolHealthState == 'HEALTHY',
      _ => false,
    };
  }

  Widget _checkLine(bool ok, String label) {
    return Padding(
      padding: const EdgeInsets.only(bottom: 4),
      child: Text(
        '${ok ? '✓' : '✗'} $label',
        style: TextStyle(
          fontSize: 12,
          fontWeight: FontWeight.w600,
          color: ok ? PkTheme.green : PkTheme.red,
        ),
      ),
    );
  }

  Widget _detailRow(String label, String value) {
    return Padding(
      padding: const EdgeInsets.only(bottom: 6),
      child: Row(
        mainAxisAlignment: MainAxisAlignment.spaceBetween,
        children: [
          Text(label, style: const TextStyle(fontSize: 12, color: PkTheme.muted)),
          Text(value, style: const TextStyle(fontSize: 12, fontWeight: FontWeight.w600)),
        ],
      ),
    );
  }
}
