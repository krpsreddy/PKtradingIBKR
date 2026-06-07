import 'package:flutter/material.dart';

import '../core/theme/pk_theme.dart';
import '../features/forensics/regime_forensics_screen.dart';
import '../core/util/formatters.dart';
import '../models/missed_opportunity.dart';

class MissedOpportunitiesPanel extends StatelessWidget {
  const MissedOpportunitiesPanel({super.key, required this.items});

  final List<MissedOpportunity> items;

  @override
  Widget build(BuildContext context) {
    if (items.isEmpty) {
      return const Text(
        'No missed opportunities in last scan cycle',
        style: TextStyle(fontSize: 11, color: PkTheme.muted),
      );
    }

    return Column(
      children: items.take(50).map((m) => _card(context, m)).toList(),
    );
  }

  Widget _card(BuildContext context, MissedOpportunity m) {
    final reasons = m.rejectionReasons.isNotEmpty
        ? m.rejectionReasons
        : (m.rejectionReason != null ? [m.rejectionReason!] : const <String>[]);

    return InkWell(
      onTap: () => Navigator.of(context).push(
        MaterialPageRoute<void>(
          builder: (_) => RegimeForensicsScreen(symbol: m.symbol),
        ),
      ),
      child: Container(
      width: double.infinity,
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
          Text(m.symbol, style: const TextStyle(fontSize: 15, fontWeight: FontWeight.w800)),
          Text(
            '${formatRegimeLabel(m.regime)} · ${formatLifecycleLabel(m.lifecycle)} · score ${m.scannerScore}',
            style: const TextStyle(fontSize: 10, color: PkTheme.muted),
          ),
          const SizedBox(height: 6),
          const Text('Reason:', style: TextStyle(fontSize: 10, fontWeight: FontWeight.w700, color: PkTheme.muted)),
          ...reasons.take(4).map(
                (r) => Padding(
                  padding: const EdgeInsets.only(top: 2),
                  child: Text('• $r', style: const TextStyle(fontSize: 10, color: PkTheme.orange)),
                ),
              ),
          if (m.scannerRank > 0)
            Padding(
              padding: const EdgeInsets.only(top: 4),
              child: Text(
                'Scanner rank #${m.scannerRank}${m.finalRank > 0 ? ' · Tier1 #${m.finalRank}' : ''}',
                style: const TextStyle(fontSize: 10, color: PkTheme.muted),
              ),
            ),
        ],
      ),
    ),
    );
  }
}
