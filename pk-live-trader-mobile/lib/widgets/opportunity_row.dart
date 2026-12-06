import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../core/theme/pk_theme.dart';
import '../core/util/formatters.dart';
import '../core/util/opportunity_accent.dart';
import '../models/ranked_opportunity.dart';
import '../services/polling/live_trader_repository.dart';
import '../services/selection/selected_opportunity_state.dart';

class OpportunityRow extends ConsumerWidget {
  const OpportunityRow({super.key, required this.opp, required this.rank});

  final RankedOpportunity opp;
  final int rank;

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final quote = ref.watch(symbolQuoteProvider(opp.symbol));
    final q = quote;
    final focus = ref.watch(selectedOpportunityProvider);
    final isSelected = focus.opportunity?.symbol == opp.symbol;
    final accent = OpportunityAccent.borderColor(opp);
    final move = sessionMoveLabel(
      changePercent: q?.changePercent,
      marketClosed: opp.marketClosed,
      freshness: opp.sessionFreshnessLabel,
      quoteStale: q != null && q.staleReported ? q.stale : null,
    );
    final up = (q?.changePercent ?? 0) >= 0;
    final chips = OpportunityAccent.chips(opp);

    return Card(
      margin: const EdgeInsets.only(bottom: 6),
      child: InkWell(
        borderRadius: BorderRadius.circular(8),
        onTap: () => ref.read(selectedOpportunityNotifierProvider.notifier).selectRanked(opp),
        child: DecoratedBox(
        decoration: BoxDecoration(
          borderRadius: BorderRadius.circular(8),
          border: Border.all(
            color: isSelected ? PkTheme.blue.withValues(alpha: 0.55) : Colors.transparent,
          ),
        ),
        child: IntrinsicHeight(
        child: Row(
        crossAxisAlignment: CrossAxisAlignment.stretch,
        children: [
          Container(width: 3, color: accent),
          Expanded(
        child: Padding(
        padding: const EdgeInsets.symmetric(horizontal: PkTheme.cardPad, vertical: 6),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Row(
              children: [
                Text(opp.symbol, style: const TextStyle(fontSize: 15, fontWeight: FontWeight.w700)),
                if (rank > 0) ...[
                  const SizedBox(width: 6),
                  Text('#$rank', style: const TextStyle(fontSize: 10, color: PkTheme.muted)),
                ],
                if (isSelected) ...[
                  const SizedBox(width: 6),
                  Icon(Icons.adjust, size: 10, color: PkTheme.blue.withValues(alpha: 0.9)),
                ],
                const Spacer(),
                Text(
                  formatPrice(q?.price),
                  style: TextStyle(
                    fontWeight: FontWeight.w700,
                    color: move.live ? (up ? PkTheme.green : PkTheme.red) : PkTheme.text,
                  ),
                ),
                const SizedBox(width: 8),
                Text(
                  move.text,
                  style: TextStyle(
                    fontSize: 12,
                    fontWeight: FontWeight.w700,
                    color: move.live ? (up ? PkTheme.green : PkTheme.red) : PkTheme.yellow,
                  ),
                ),
              ],
            ),
            const SizedBox(height: 4),
            Wrap(
              spacing: 4,
              runSpacing: 4,
              children: [
                _chip('IBKR', PkTheme.green.withValues(alpha: 0.85)),
                ...chips.map(_chip),
              ],
            ),
            const SizedBox(height: 4),
            Row(
              children: [
                Text('C ${opp.conviction}', style: _mini),
                const SizedBox(width: 8),
                Text('P ${opp.persistenceSeconds}s', style: _mini),
                const SizedBox(width: 8),
                Text('V ${opp.convictionVelocity >= 0 ? '+' : ''}${opp.convictionVelocity}', style: _mini),
                const SizedBox(width: 8),
                Text('D ${opp.dominanceScore}', style: _mini),
                const Spacer(),
                Text(
                  opp.maturityState,
                  style: TextStyle(fontSize: 9, color: PkTheme.lifecycleColor(opp.maturityState)),
                ),
              ],
            ),
            Align(
              alignment: Alignment.centerLeft,
              child: Text(formatRegimeLabel(opp.regime), style: const TextStyle(fontSize: 10, color: PkTheme.muted)),
            ),
            Align(
              alignment: Alignment.centerLeft,
              child: Text(
                _qualityLine(opp),
                style: const TextStyle(fontSize: 10, color: PkTheme.muted),
              ),
            ),
            if (opp.priceAsOf != null && opp.priceAsOf!.trim().isNotEmpty)
              Text(
                move.lastSession ? 'Last session ${opp.priceAsOf}' : 'Last bar ${opp.priceAsOf}',
                style: const TextStyle(fontSize: 9, color: PkTheme.muted),
              ),
          ],
        ),
      ),
          ),
        ],
        ),
        ),
      ),
      ),
    );
  }

  static const _mini = TextStyle(fontSize: 10, color: PkTheme.muted);

  static String _qualityLine(RankedOpportunity opp) {
    final parts = <String>[
      'RVOL ${opp.rvol == null ? '—' : opp.rvol!.toStringAsFixed(1)}',
      if (opp.rvolStatus != null && opp.rvolStatus!.trim().isNotEmpty) opp.rvolStatus!.trim(),
      opp.sessionFreshnessLabel,
      if (opp.quoteFreshness != null && opp.quoteFreshness!.trim().isNotEmpty)
        'quote ${opp.quoteFreshness}',
      if (opp.priceSource != null && opp.priceSource!.trim().isNotEmpty) opp.priceSource!,
    ];
    if (opp.vwap != null) {
      parts.add('VWAP ${opp.vwap!.toStringAsFixed(2)}');
    } else if (opp.vwapStatus != null && opp.vwapStatus!.trim().isNotEmpty) {
      parts.add(opp.vwapStatus!.trim());
      if (opp.vwapReason != null && opp.vwapReason!.trim().isNotEmpty) {
        parts.add(opp.vwapReason!.trim());
      }
    }
    return parts.join(' · ');
  }

  static Widget _chip(String label, [Color? colorOverride]) {
    final Color color = colorOverride ??
        (label.contains('CHOP') || label.contains('CONFLICT')
            ? PkTheme.yellow
            : PkTheme.red);
    return Padding(
      padding: EdgeInsets.zero,
      child: Container(
        padding: const EdgeInsets.symmetric(horizontal: 5, vertical: 2),
        decoration: BoxDecoration(
          color: color.withValues(alpha: 0.15),
          borderRadius: BorderRadius.circular(4),
          border: Border.all(color: color.withValues(alpha: 0.5)),
        ),
        child: Text(label, style: TextStyle(fontSize: 8, fontWeight: FontWeight.w700, color: color)),
      ),
    );
  }
}
