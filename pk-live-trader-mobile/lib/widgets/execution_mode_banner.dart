import 'package:flutter/material.dart';

import '../core/theme/pk_theme.dart';
import '../models/live_trader_snapshot.dart';

/// Phase 239 — IBKR paper vs simulation mode indicator.
class ExecutionModeBanner extends StatelessWidget {
  const ExecutionModeBanner({super.key, required this.paperStatus});

  final PaperStatus? paperStatus;

  @override
  Widget build(BuildContext context) {
    final status = paperStatus;
    if (status == null) {
      return const SizedBox.shrink();
    }
    final simulation = status.simulatedFillsOnly || status.executionPolicyLabel == 'SIMULATION_MODE';
    final label = simulation ? 'SIMULATION MODE' : 'IBKR PAPER EXECUTION';
    final color = simulation ? PkTheme.red : PkTheme.green;
    final subtitle = simulation
        ? 'Auto execution blocked — positions require IBKR paper fills'
        : (status.autoExecutionBlocked
            ? 'Auto execution blocked'
            : 'Positions originate from IBKR paper orders only');

    return Container(
      width: double.infinity,
      padding: const EdgeInsets.all(12),
      decoration: BoxDecoration(
        color: color.withValues(alpha: 0.12),
        border: Border.all(color: color.withValues(alpha: 0.5)),
        borderRadius: BorderRadius.circular(8),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          const Text('EXECUTION MODE', style: TextStyle(fontSize: 10, fontWeight: FontWeight.w700, color: PkTheme.muted, letterSpacing: 1.1)),
          const SizedBox(height: 4),
          Text(label, style: TextStyle(fontSize: 14, fontWeight: FontWeight.w800, color: color)),
          const SizedBox(height: 4),
          Text(subtitle, style: const TextStyle(fontSize: 11, color: PkTheme.muted)),
        ],
      ),
    );
  }
}
