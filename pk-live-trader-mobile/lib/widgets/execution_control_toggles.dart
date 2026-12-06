import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../core/theme/pk_theme.dart';
import '../services/polling/live_trader_repository.dart';
import 'control_toggles.dart' show confirmKill;

/// Phase 210 — intraday execution controls (SCAN / AUTO / KILL).
class ExecutionControlToggles extends ConsumerWidget {
  const ExecutionControlToggles({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final terminal = ref.watch(liveTerminalProvider);
    final rt = terminal.runtime;
    if (rt == null) return const SizedBox.shrink();
    final repo = ref.read(liveTerminalProvider.notifier);
    final pending = terminal.executionUpdatePending;

    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Wrap(
          spacing: 6,
          runSpacing: 6,
          children: [
            _ToggleChip(
              label: 'SCAN ${rt.scanningEnabled ? 'ON' : 'OFF'}',
              on: rt.scanningEnabled,
              color: PkTheme.green,
              onTap: repo.toggleScanning,
            ),
            _ToggleChip(
              label: pending ? 'AUTO …' : rt.autoExecutionLabel,
              on: rt.autoExecutionEnabled,
              color: PkTheme.green,
              onTap: pending ? null : repo.toggleAutoExec,
            ),
            _ToggleChip(
              label: rt.killSwitchActive ? 'KILL ON' : 'KILL',
              on: rt.killSwitchActive,
              color: PkTheme.red,
              onTap: () => confirmKill(context, ref, rt.killSwitchActive),
            ),
          ],
        ),
        const SizedBox(height: 4),
        Text(
          'Execution mode ${rt.reportedText('executionMode')}. Broker profile is separate.',
          style: const TextStyle(fontSize: 10, height: 1.3, color: PkTheme.muted),
        ),
        if (terminal.executionRejection != null) ...[
          const SizedBox(height: 6),
          Material(
            color: PkTheme.orange.withValues(alpha: 0.12),
            borderRadius: BorderRadius.circular(6),
            child: Padding(
              padding: const EdgeInsets.fromLTRB(8, 6, 4, 6),
              child: Row(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  const Icon(Icons.block, size: 14, color: PkTheme.orange),
                  const SizedBox(width: 6),
                  Expanded(
                    child: Text(
                      'Last request was rejected. Current mode stays ${rt.reportedText('executionMode')}. ${terminal.executionRejection}',
                      style: const TextStyle(fontSize: 10, height: 1.3, color: PkTheme.orange),
                    ),
                  ),
                  IconButton(
                    tooltip: 'Dismiss',
                    visualDensity: VisualDensity.compact,
                    padding: EdgeInsets.zero,
                    constraints: const BoxConstraints(minWidth: 28, minHeight: 28),
                    onPressed: repo.dismissExecutionRejection,
                    icon: const Icon(Icons.close, size: 14, color: PkTheme.muted),
                  ),
                ],
              ),
            ),
          ),
        ],
      ],
    );
  }
}

class _ToggleChip extends StatelessWidget {
  const _ToggleChip({
    required this.label,
    required this.on,
    required this.color,
    required this.onTap,
  });

  final String label;
  final bool on;
  final Color color;
  final VoidCallback? onTap;

  @override
  Widget build(BuildContext context) {
    return Material(
      color: PkTheme.panel,
      borderRadius: BorderRadius.circular(6),
      child: InkWell(
        onTap: onTap,
        borderRadius: BorderRadius.circular(6),
        child: Container(
          padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 8),
          decoration: BoxDecoration(
            borderRadius: BorderRadius.circular(6),
            border: Border.all(color: on ? color : PkTheme.border),
            boxShadow: on
                ? [BoxShadow(color: color.withValues(alpha: 0.25), blurRadius: 8)]
                : null,
          ),
          child: Text(
            label,
            style: TextStyle(
              fontSize: 11,
              fontWeight: FontWeight.w700,
              color: on ? color : PkTheme.muted,
            ),
          ),
        ),
      ),
    );
  }
}
