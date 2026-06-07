import 'package:flutter/material.dart';

import '../core/theme/pk_theme.dart';
import '../models/rvol_health.dart';

/// Phase 237.3 — RVOL feed health on Monitor screen.
class ScannerHealthPanel extends StatelessWidget {
  const ScannerHealthPanel({
    super.key,
    required this.health,
    this.loading = false,
    this.error,
  });

  final RvolHealthReport? health;
  final bool loading;
  final String? error;

  @override
  Widget build(BuildContext context) {
    if (loading) {
      return const Padding(
        padding: EdgeInsets.symmetric(vertical: 8),
        child: LinearProgressIndicator(minHeight: 2),
      );
    }
    if (error != null) {
      return Text(error!, style: const TextStyle(fontSize: 11, color: PkTheme.red));
    }
    if (health == null) {
      return const Text(
        'No RVOL health data — enable scanner',
        style: TextStyle(fontSize: 11, color: PkTheme.muted),
      );
    }
    final h = health!;
    final feedLabel = h.universeRvolHealthState;
    final feedColor = switch (feedLabel) {
      'HEALTHY' => PkTheme.green,
      'DEGRADED' => PkTheme.orange,
      _ => PkTheme.red,
    };
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        _row('RVOL Feed', feedLabel, valueColor: feedColor),
        _row(
          'Zero RVOL Symbols',
          '${h.zeroRvolCount} / ${h.universeSize}',
          valueColor: h.summary.zeroRvolPercent >= 70 ? PkTheme.orange : null,
        ),
        _row(
          'RVOL Penalty Active',
          h.rvolPenaltySuppressed ? 'NO (failsafe)' : 'YES',
          valueColor: h.rvolPenaltySuppressed ? PkTheme.green : PkTheme.orange,
        ),
        if (h.rvolDataFailure)
          const Padding(
            padding: EdgeInsets.only(top: 4),
            child: Text(
              '⚠ RVOL_DATA_FAILURE — penalties suppressed',
              style: TextStyle(fontSize: 11, color: PkTheme.orange),
            ),
          ),
        _row('Healthy RVOL', '${h.summary.rvolHealthyCount} (${h.summary.healthyRvolPercent.toStringAsFixed(0)}%)'),
        if (h.rvolSourceMix.isNotEmpty) ...[
          const SizedBox(height: 6),
          const Text('RVOL Source Mix', style: TextStyle(fontSize: 10, color: PkTheme.muted)),
          ...h.rvolSourceMix.take(6).map(
                (e) => _row(e.source, '${e.count}'),
              ),
        ],
      ],
    );
  }

  Widget _row(String label, String value, {Color? valueColor}) {
    return Padding(
      padding: const EdgeInsets.only(bottom: 4),
      child: Row(
        children: [
          Expanded(child: Text(label, style: const TextStyle(fontSize: 11, color: PkTheme.muted))),
          Text(
            value,
            style: TextStyle(fontSize: 11, fontWeight: FontWeight.w600, color: valueColor ?? PkTheme.text),
          ),
        ],
      ),
    );
  }
}
