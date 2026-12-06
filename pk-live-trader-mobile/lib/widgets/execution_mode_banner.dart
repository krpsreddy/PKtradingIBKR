import 'package:flutter/material.dart';

import '../core/theme/pk_theme.dart';
import '../models/live_trader_snapshot.dart';

enum ExecutionBannerTone { blocked, simulation, paper, idle }

class ExecutionBannerCopy {
  const ExecutionBannerCopy({
    required this.label,
    required this.detail,
    required this.tone,
  });

  final String label;
  final String detail;
  final ExecutionBannerTone tone;
}

/// Banner copy comes from paper-status fields only.
/// A position label is not an execution mode.
ExecutionBannerCopy executionBannerCopy(PaperStatus status) {
  final mode = status.mode.toUpperCase();
  final policy = (status.executionPolicyLabel ?? '').toUpperCase();
  final simulation = status.simulatedFillsOnly || policy == 'SIMULATION_MODE';
  final paperAllowed = mode.contains('PAPER') && status.ibkrConnected && status.safetyAllowed;

  if (simulation && status.safetyAllowed && mode != 'OFF') {
    return const ExecutionBannerCopy(
      label: 'INTERNAL SIMULATION',
      detail: 'Fills stay inside the research simulator. This is not an IBKR paper order.',
      tone: ExecutionBannerTone.simulation,
    );
  }
  if (paperAllowed) {
    return const ExecutionBannerCopy(
      label: 'IBKR PAPER EXECUTION',
      detail: 'Paper orders can route to the connected IBKR paper gateway.',
      tone: ExecutionBannerTone.paper,
    );
  }
  if (!status.safetyAllowed || mode == 'OFF') {
    final reason = status.safetyReason?.trim();
    return ExecutionBannerCopy(
      label: 'EXECUTION BLOCKED',
      detail: (reason == null || reason.isEmpty)
          ? 'Paper execution is blocked. No IBKR paper orders are being sent.'
          : reason,
      tone: ExecutionBannerTone.blocked,
    );
  }
  return ExecutionBannerCopy(
    label: status.mode,
    detail: 'Execution mode is not an active IBKR paper session.',
    tone: ExecutionBannerTone.idle,
  );
}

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
    final copy = executionBannerCopy(status);
    final color = switch (copy.tone) {
      ExecutionBannerTone.paper => PkTheme.green,
      ExecutionBannerTone.simulation => PkTheme.orange,
      ExecutionBannerTone.blocked => PkTheme.red,
      ExecutionBannerTone.idle => PkTheme.muted,
    };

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
          const Text(
            'EXECUTION MODE',
            style: TextStyle(fontSize: 10, fontWeight: FontWeight.w700, color: PkTheme.muted, letterSpacing: 1.1),
          ),
          const SizedBox(height: 4),
          Text(copy.label, style: TextStyle(fontSize: 14, fontWeight: FontWeight.w800, color: color)),
          const SizedBox(height: 4),
          Text(copy.detail, style: const TextStyle(fontSize: 11, color: PkTheme.muted)),
        ],
      ),
    );
  }
}
