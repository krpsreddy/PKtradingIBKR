import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../core/theme/pk_theme.dart';
import '../core/util/formatters.dart';
import '../core/util/price_provenance.dart';
import '../core/util/row_provenance.dart';
import '../models/ranked_opportunity.dart';
import '../services/polling/live_trader_repository.dart';
import 'provenance_block.dart';

class OpportunityRow extends ConsumerWidget {
  const OpportunityRow({super.key, required this.opp, required this.rank});

  final RankedOpportunity opp;
  final int rank;

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final term = ref.watch(liveTerminalProvider);
    final quote = term.quotes[opp.symbol.toUpperCase()];
    final provenance = provenanceForOpportunity(opp: opp, scanner: term.scanner, quote: quote);
    final pct = quote?.changePercent;
    return OpportunityCardBody(
      opp: opp,
      rank: rank,
      priceText: formatQuotePrice(quote?.price),
      pctText: formatPct(pct),
      priceUp: (pct ?? 0) >= 0,
      provenance: provenance,
    );
  }
}

class OpportunityCardBody extends StatelessWidget {
  const OpportunityCardBody({
    super.key,
    required this.opp,
    required this.rank,
    required this.priceText,
    required this.pctText,
    required this.priceUp,
    required this.provenance,
  });

  final RankedOpportunity opp;
  final int rank;
  final String priceText;
  final String pctText;
  final bool priceUp;
  final ProvenanceView provenance;

  @override
  Widget build(BuildContext context) {
    final tone = PkTheme.toneColor(opp.tone);
    final priceMissing = priceText == 'Price unavailable';
    return Card(
      margin: const EdgeInsets.only(bottom: 6),
      child: Container(
        decoration: BoxDecoration(
          borderRadius: BorderRadius.circular(8),
          border: Border(left: BorderSide(color: tone, width: 3)),
        ),
        padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 8),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Row(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Expanded(
                  child: Wrap(
                    spacing: 6,
                    runSpacing: 2,
                    crossAxisAlignment: WrapCrossAlignment.center,
                    children: [
                      Text(opp.symbol, style: const TextStyle(fontSize: 16, fontWeight: FontWeight.w700)),
                      if (rank > 0)
                        Text('#$rank', style: const TextStyle(fontSize: 11, color: PkTheme.muted)),
                    ],
                  ),
                ),
                const SizedBox(width: 8),
                Flexible(
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.end,
                    children: [
                      Text(
                        priceText,
                        textAlign: TextAlign.end,
                        style: TextStyle(
                          fontSize: priceMissing ? 12 : 14,
                          fontWeight: FontWeight.w700,
                          color: priceMissing ? PkTheme.orange : (priceUp ? PkTheme.green : PkTheme.red),
                        ),
                      ),
                      Text(
                        pctText,
                        style: TextStyle(
                          fontSize: 12,
                          fontWeight: FontWeight.w700,
                          color: priceUp ? PkTheme.green : PkTheme.red,
                        ),
                      ),
                      const Text(
                        'Quote',
                        style: TextStyle(fontSize: 9, color: PkTheme.muted),
                      ),
                    ],
                  ),
                ),
              ],
            ),
            const SizedBox(height: 4),
            Row(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Expanded(child: ScoreRow(opp: opp, provenance: provenance, compact: true)),
                const SizedBox(width: 6),
                Text(
                  opp.maturityState,
                  style: TextStyle(fontSize: 10, color: PkTheme.lifecycleColor(opp.maturityState)),
                ),
              ],
            ),
            const SizedBox(height: 2),
            Text(
              formatRegimeLabel(opp.regime),
              style: const TextStyle(fontSize: 11, color: PkTheme.muted),
            ),
            const SizedBox(height: 6),
            ScorePriceGroup(facts: opp.facts),
            const SizedBox(height: 6),
            ProvenanceBlock(view: provenance),
          ],
        ),
      ),
    );
  }
}
