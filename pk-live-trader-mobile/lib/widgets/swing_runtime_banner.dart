import 'package:flutter/material.dart';

import '../core/theme/pk_theme.dart';
import '../models/swing_validation.dart';

/// Phase 230 — compact swing scanner status (not a hero block).
class SwingRuntimeBanner extends StatelessWidget {
  const SwingRuntimeBanner({
    super.key,
    this.symbolsAnalyzed,
    this.historyCoveragePct,
    this.lastRefresh,
    this.accuracy90d,
  });

  final int? symbolsAnalyzed;
  final double? historyCoveragePct;
  final String? lastRefresh;
  final SwingValidationSummary? accuracy90d;

  @override
  Widget build(BuildContext context) {
    final symbols = symbolsAnalyzed != null ? '$symbolsAnalyzed' : '—';
    final coverage = historyCoveragePct != null
        ? '${historyCoveragePct!.toStringAsFixed(0)}%'
        : '—';
    final refresh = _formatRefresh(lastRefresh);
    final acc = accuracy90d != null && accuracy90d!.signalsEvaluated >= 5
        ? '${accuracy90d!.overallWinRate.toStringAsFixed(0)}% (${accuracy90d!.signalsEvaluated} signals)'
        : 'collecting…';

    return Container(
      margin: const EdgeInsets.fromLTRB(12, 8, 12, 4),
      padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 8),
      decoration: BoxDecoration(
        color: PkTheme.panel,
        borderRadius: BorderRadius.circular(6),
        border: Border.all(color: PkTheme.muted.withValues(alpha: 0.25)),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          const Text(
            'SWING RUNTIME',
            style: TextStyle(
              fontSize: 9,
              fontWeight: FontWeight.w700,
              color: PkTheme.muted,
              letterSpacing: 1,
            ),
          ),
          const SizedBox(height: 4),
          Text(
            'Symbols $symbols · History $coverage · Refresh $refresh · 90d accuracy $acc',
            style: const TextStyle(fontSize: 10, color: PkTheme.text, height: 1.35),
          ),
        ],
      ),
    );
  }

  String _formatRefresh(String? raw) {
    if (raw == null || raw.isEmpty) return '—';
    if (raw.length >= 16) {
      return raw.substring(11, 16);
    }
    return raw;
  }
}
