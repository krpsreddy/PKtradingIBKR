import 'package:flutter/material.dart';

import '../core/theme/pk_theme.dart';
import '../models/false_negative_outcome.dart';

/// Phase 238 — top false negatives this week (forward-validated rejections).
class FalseNegativeOutcomesPanel extends StatelessWidget {
  const FalseNegativeOutcomesPanel({
    super.key,
    required this.report,
    this.loading = false,
  });

  final FalseNegativeOutcomesReport? report;
  final bool loading;

  @override
  Widget build(BuildContext context) {
    if (loading) {
      return const LinearProgressIndicator(minHeight: 2);
    }
    if (report == null || report!.outcomes.isEmpty) {
      return const Text(
        'No validated rejections this week — requires scan + 2h forward price',
        style: TextStyle(fontSize: 11, color: PkTheme.muted),
      );
    }
    final severe = report!.outcomes
        .where((o) =>
            o.classification == 'SEVERE_FALSE_NEGATIVE' ||
            o.classification == 'FALSE_NEGATIVE')
        .take(8)
        .toList();
    if (severe.isEmpty) {
      return Text(
        '${report!.outcomes.length} captures pending forward validation',
        style: const TextStyle(fontSize: 11, color: PkTheme.muted),
      );
    }
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: severe.map(_card).toList(),
    );
  }

  Widget _card(FalseNegativeOutcome o) {
    final move = o.maxMovePct ?? o.forwardReturn120m;
    final moveStr = move != null ? '+${move.toStringAsFixed(1)}%' : 'pending';
    final color = o.classification == 'SEVERE_FALSE_NEGATIVE'
        ? PkTheme.red
        : (o.classification == 'FALSE_NEGATIVE' ? PkTheme.orange : PkTheme.muted);
    return Container(
      margin: const EdgeInsets.only(bottom: 8),
      padding: const EdgeInsets.all(10),
      decoration: BoxDecoration(
        color: PkTheme.panel,
        borderRadius: BorderRadius.circular(8),
        border: Border.all(color: PkTheme.border),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Text(o.symbol,
              style: const TextStyle(fontSize: 13, fontWeight: FontWeight.w700, color: PkTheme.text)),
          const SizedBox(height: 4),
          Text('Rejected: ${o.selectedRegime}',
              style: const TextStyle(fontSize: 11, color: PkTheme.muted)),
          Text('Bullish: ${o.bullishLeader}',
              style: const TextStyle(fontSize: 11, color: PkTheme.muted)),
          if (o.totalPenalty > 0)
            Text('Penalties: -${o.totalPenalty}',
                style: const TextStyle(fontSize: 11, color: PkTheme.orange)),
          Text('Move: $moveStr',
              style: TextStyle(fontSize: 11, fontWeight: FontWeight.w600, color: color)),
          Text('Classification: ${o.classification}',
              style: TextStyle(fontSize: 10, color: color)),
        ],
      ),
    );
  }
}
