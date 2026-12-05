import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../core/config/app_config.dart';
import '../../core/theme/pk_theme.dart';
import '../../core/util/price_provenance.dart';
import '../../core/util/row_provenance.dart';
import '../../models/ranked_opportunity.dart';
import '../../services/polling/live_trader_repository.dart';
import '../../widgets/opportunity_row.dart';
import '../../widgets/scanner_status_banner.dart';

/// Live scanner — dominance-ranked rows only (no research UI).
class ScannerScreen extends ConsumerWidget {
  const ScannerScreen({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final term = ref.watch(liveTerminalProvider);
    final t1 = term.tier1;
    final all = <RankedOpportunity>[
      if (t1?.dominant != null) t1!.dominant!,
      ...?t1?.topRanked,
    ];
    final seen = <String>{};
    final rows = <RankedOpportunity>[];
    for (final o in all) {
      if (seen.add(o.symbol)) rows.add(o);
    }
    rows.sort((a, b) => b.dominanceScore.compareTo(a.dominanceScore));
    final list = rows.take(AppConfig.scannerRowLimit).toList();
    final views = [
      for (final o in list) provenanceForOpportunity(opp: o, scanner: term.scanner, quote: term.quotes[o.symbol.toUpperCase()]),
    ];

    return ListView(
      padding: const EdgeInsets.all(12),
      children: [
        const Text('SCANNER', style: TextStyle(fontSize: 11, fontWeight: FontWeight.w700, color: PkTheme.muted, letterSpacing: 1.2)),
        const SizedBox(height: 8),
        ScannerStatusBanner(
          scannerError: term.scannerError,
          stale: views.any((v) => v.scannerResponseStale) ||
              scannerResponseIsStale(
                received: term.scanner != null,
                generatedAtMs: term.scanner?.generatedAt,
                hasGeneratedAt: term.scanner?.hasGeneratedAt ?? false,
              ),
          marketClosed: views.any((v) => v.marketClosed) ||
              (term.scanner?.opportunities.any((o) => o.facts.marketClosed || (o.facts.windowLabel ?? '').toUpperCase() == 'CLOSED') ??
                  false),
        ),
        if (list.isEmpty)
          const Center(child: Text('Scanner idle', style: TextStyle(color: PkTheme.muted)))
        else
          ...list.asMap().entries.map((e) => OpportunityRow(opp: e.value, rank: e.key + 1)),
      ],
    );
  }
}
