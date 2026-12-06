import 'package:flutter/material.dart';

import '../core/theme/pk_theme.dart';
import '../models/execution_readiness.dart';

/// Phase 232 — explains why auto paper did or did not take a trade.
class PaperExecutionStatusCard extends StatelessWidget {
  const PaperExecutionStatusCard({super.key, required this.readiness});

  final ExecutionReadiness? readiness;

  @override
  Widget build(BuildContext context) {
    if (readiness == null) {
      return const _CardShell(
        child: Text('Loading execution diagnostics…', style: TextStyle(fontSize: 11, color: PkTheme.muted)),
      );
    }

    final r = readiness!;
    final ready = r.ready;
    final statusColor = ready ? PkTheme.green : PkTheme.orange;
    final statusLabel = ready ? 'READY' : 'BLOCKED';

    return _CardShell(
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            children: [
              Container(
                padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 4),
                decoration: BoxDecoration(
                  color: statusColor.withValues(alpha: 0.15),
                  borderRadius: BorderRadius.circular(6),
                  border: Border.all(color: statusColor.withValues(alpha: 0.5)),
                ),
                child: Text(
                  statusLabel,
                  style: TextStyle(fontSize: 12, fontWeight: FontWeight.w800, color: statusColor, letterSpacing: 1),
                ),
              ),
              const Spacer(),
              Text(
                '${r.qualifiedOpportunityCount} qualified',
                style: const TextStyle(fontSize: 10, color: PkTheme.muted),
              ),
            ],
          ),
          const SizedBox(height: 8),
          _ModeBanner(simulatedFillsOnly: r.simulatedFillsOnly, ready: ready),
          const SizedBox(height: 8),
          _InfoRow('Paper mode', r.paperEnabled ? 'enabled' : 'disabled'),
          _InfoRow('Paper profile', r.paperEnabled ? 'enabled' : 'disabled'),
          if (!ready) ...[
            const SizedBox(height: 8),
            const Text('Blocking reasons', style: TextStyle(fontSize: 10, fontWeight: FontWeight.w700, color: PkTheme.muted)),
            const SizedBox(height: 4),
            ...r.blockingReasons.map(
              (reason) => Padding(
                padding: const EdgeInsets.only(bottom: 3),
                child: Text('• ${_humanize(reason)}', style: const TextStyle(fontSize: 11, color: PkTheme.orange)),
              ),
            ),
            if (r.blockingReasons.isEmpty)
              const Text('• Unknown blocker', style: TextStyle(fontSize: 11, color: PkTheme.orange)),
          ],
          if (ready || r.qualifiedOpportunities.isNotEmpty) ...[
            const SizedBox(height: 8),
            const Text('Qualified opportunities', style: TextStyle(fontSize: 10, fontWeight: FontWeight.w700, color: PkTheme.muted)),
            const SizedBox(height: 4),
            ...r.qualifiedOpportunities.take(3).map((q) => Padding(
                  padding: const EdgeInsets.only(bottom: 6),
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Text(
                        '#${q.rank} ${q.symbol} · C${q.conviction} · ${q.persistence}s · ${q.action}',
                        style: const TextStyle(fontSize: 11, fontWeight: FontWeight.w600),
                      ),
                      Text(
                        q.executionState,
                        style: TextStyle(
                          fontSize: 10,
                          color: q.executionState == 'READY_TO_EXECUTE' ? PkTheme.green : PkTheme.muted,
                        ),
                      ),
                    ],
                  ),
                )),
          ],
          if (r.passedChecks.isNotEmpty) ...[
            const SizedBox(height: 6),
            Text(
              'Passed: ${r.passedChecks.take(6).join(', ')}${r.passedChecks.length > 6 ? '…' : ''}',
              style: const TextStyle(fontSize: 9, color: PkTheme.muted),
            ),
          ],
        ],
      ),
    );
  }

  static String _humanize(String code) {
    return code.replaceAll('_', ' ').toLowerCase().replaceFirstMapped(
          RegExp(r'^[a-z]'),
          (m) => m.group(0)!.toUpperCase(),
        );
  }
}

class _ModeBanner extends StatelessWidget {
  const _ModeBanner({required this.simulatedFillsOnly, required this.ready});

  final bool simulatedFillsOnly;
  final bool ready;

  @override
  Widget build(BuildContext context) {
    if (simulatedFillsOnly) {
      return Container(
        width: double.infinity,
        padding: const EdgeInsets.all(10),
        decoration: BoxDecoration(
          color: PkTheme.orange.withValues(alpha: 0.12),
          borderRadius: BorderRadius.circular(8),
          border: Border.all(color: PkTheme.orange.withValues(alpha: 0.4)),
        ),
        child: const Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Text('PAPER SIMULATION MODE', style: TextStyle(fontSize: 11, fontWeight: FontWeight.w800, color: PkTheme.orange)),
            SizedBox(height: 4),
            Text(
              'Trades are tracked internally and will NOT appear in IBKR.',
              style: TextStyle(fontSize: 10, color: PkTheme.muted),
            ),
          ],
        ),
      );
    }
    if (!ready) {
      return Container(
        width: double.infinity,
        padding: const EdgeInsets.all(10),
        decoration: BoxDecoration(
          color: PkTheme.red.withValues(alpha: 0.1),
          borderRadius: BorderRadius.circular(8),
          border: Border.all(color: PkTheme.red.withValues(alpha: 0.35)),
        ),
        child: const Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Text('ORDERS ARE NOT BEING SENT', style: TextStyle(fontSize: 11, fontWeight: FontWeight.w800, color: PkTheme.red)),
            SizedBox(height: 4),
            Text(
              'A paper policy label is not permission to route while execution is blocked.',
              style: TextStyle(fontSize: 10, color: PkTheme.muted),
            ),
          ],
        ),
      );
    }
    return Container(
      width: double.infinity,
      padding: const EdgeInsets.all(10),
      decoration: BoxDecoration(
        color: PkTheme.green.withValues(alpha: 0.1),
        borderRadius: BorderRadius.circular(8),
        border: Border.all(color: PkTheme.green.withValues(alpha: 0.35)),
      ),
      child: const Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Text('IBKR PAPER EXECUTION MODE', style: TextStyle(fontSize: 11, fontWeight: FontWeight.w800, color: PkTheme.green)),
          SizedBox(height: 4),
          Text(
            'Orders should appear in IBKR Paper Trader.',
            style: TextStyle(fontSize: 10, color: PkTheme.muted),
          ),
        ],
      ),
    );
  }
}

class _CardShell extends StatelessWidget {
  const _CardShell({required this.child});

  final Widget child;

  @override
  Widget build(BuildContext context) {
    return Container(
      width: double.infinity,
      padding: const EdgeInsets.all(12),
      decoration: BoxDecoration(
        color: PkTheme.panel,
        borderRadius: BorderRadius.circular(10),
        border: Border.all(color: PkTheme.border),
      ),
      child: child,
    );
  }
}

class _InfoRow extends StatelessWidget {
  const _InfoRow(this.k, this.v);

  final String k;
  final String v;

  @override
  Widget build(BuildContext context) {
    return Padding(
      padding: const EdgeInsets.symmetric(vertical: 2),
      child: Row(
        mainAxisAlignment: MainAxisAlignment.spaceBetween,
        children: [
          Text(k, style: const TextStyle(fontSize: 11, color: PkTheme.muted)),
          Text(v, style: const TextStyle(fontSize: 11, fontWeight: FontWeight.w600)),
        ],
      ),
    );
  }
}
