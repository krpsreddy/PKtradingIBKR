import 'package:flutter/material.dart';

import '../core/theme/pk_theme.dart';
import '../models/swing_validation.dart';

class SwingAccuracyBanner extends StatelessWidget {
  const SwingAccuracyBanner({super.key, required this.summary});

  final SwingValidationSummary summary;

  @override
  Widget build(BuildContext context) {
    return Container(
      margin: const EdgeInsets.fromLTRB(12, 0, 12, 8),
      padding: const EdgeInsets.all(10),
      decoration: BoxDecoration(
        color: PkTheme.green.withValues(alpha: 0.12),
        borderRadius: BorderRadius.circular(8),
        border: Border.all(color: PkTheme.green.withValues(alpha: 0.35)),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          const Text(
            'Swing Accuracy · Last 90 Days',
            style: TextStyle(fontSize: 10, fontWeight: FontWeight.w700, color: PkTheme.muted, letterSpacing: 0.8),
          ),
          const SizedBox(height: 4),
          Text(
            'Accuracy: ${summary.accuracyText} · '
            'Avg Return: ${summary.averageReturn.toStringAsFixed(1)}%',
            style: const TextStyle(fontSize: 11, color: PkTheme.text, fontWeight: FontWeight.w600),
          ),
          Text(
            'Evaluated ${summary.signalsEvaluated} · '
            'Resolved ${countOrDash(summary.accuracyDenominator ?? summary.completedTrades)} · '
            'Unresolved ${countOrDash(summary.unresolvedSignals ?? summary.openTrades)} · '
            'Excluded ${countOrDash(summary.excludedSignals)}',
            style: const TextStyle(fontSize: 10, color: PkTheme.muted),
          ),
          const Text(
            'Unresolved and excluded signals are not losses.',
            style: TextStyle(fontSize: 10, color: PkTheme.muted),
          ),
        ],
      ),
    );
  }
}
