import 'package:flutter/material.dart';

import '../core/theme/pk_theme.dart';
import '../core/util/formatters.dart';
import '../core/util/price_provenance.dart';
import '../models/opportunity_facts.dart';
import '../models/ranked_opportunity.dart';

class ScoreRow extends StatelessWidget {
  const ScoreRow({super.key, required this.opp, required this.provenance, this.compact = false});

  final RankedOpportunity opp;
  final ProvenanceView provenance;
  final bool compact;

  @override
  Widget build(BuildContext context) {
    if (!provenance.scoreReliable) {
      return const Text(
        'Score unavailable',
        style: TextStyle(fontSize: 12, fontWeight: FontWeight.w700, color: PkTheme.orange),
      );
    }
    final vel = opp.convictionVelocity;
    final style = TextStyle(fontSize: compact ? 10 : 12, color: PkTheme.muted);
    return Wrap(
      spacing: 8,
      runSpacing: 2,
      children: [
        Text('C${opp.conviction}', style: style),
        Text('P${opp.persistenceSeconds}s', style: style),
        Text('V${vel >= 0 ? '+' : ''}$vel', style: style),
        Text('D${opp.dominanceScore}', style: style),
      ],
    );
  }
}

/// The price that produced the scanner score, with the source and time that belong to it.
class ScorePriceGroup extends StatelessWidget {
  const ScorePriceGroup({super.key, required this.facts, this.alignEnd = false});

  final OpportunityFacts facts;
  final bool alignEnd;

  @override
  Widget build(BuildContext context) {
    final price = facts.hasEvaluationPrice && facts.evaluationPrice != null && facts.evaluationPrice! > 0
        ? formatPrice(facts.evaluationPrice)
        : 'Score price unavailable';
    final source = (facts.priceSource == null || facts.priceSource!.trim().isEmpty)
        ? 'source unavailable'
        : facts.priceSource!.trim();
    final asOf = (facts.priceAsOf == null || facts.priceAsOf!.trim().isEmpty)
        ? 'time unavailable'
        : facts.priceAsOf!.trim();
    final align = alignEnd ? CrossAxisAlignment.end : CrossAxisAlignment.start;
    final textAlign = alignEnd ? TextAlign.end : TextAlign.start;
    return Column(
      crossAxisAlignment: align,
      children: [
        Text(
          price,
          textAlign: textAlign,
          style: TextStyle(
            fontSize: price == 'Score price unavailable' ? 12 : 16,
            fontWeight: FontWeight.w800,
            color: price == 'Score price unavailable' ? PkTheme.orange : PkTheme.text,
          ),
        ),
        Text('Score price', textAlign: textAlign, style: const TextStyle(fontSize: 9, color: PkTheme.muted)),
        Text(source, textAlign: textAlign, style: const TextStyle(fontSize: 10, color: PkTheme.text)),
        Text(asOf, textAlign: textAlign, style: const TextStyle(fontSize: 10, color: PkTheme.muted)),
      ],
    );
  }
}

class ProvenanceBlock extends StatelessWidget {
  const ProvenanceBlock({super.key, required this.view});

  final ProvenanceView view;

  @override
  Widget build(BuildContext context) {
    final color = _tone(view.tone);
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Wrap(
          spacing: 6,
          runSpacing: 4,
          crossAxisAlignment: WrapCrossAlignment.center,
          children: [
            Container(
              padding: const EdgeInsets.symmetric(horizontal: 6, vertical: 2),
              decoration: BoxDecoration(
                color: color.withValues(alpha: 0.16),
                borderRadius: BorderRadius.circular(4),
                border: Border.all(color: color),
              ),
              child: Text(
                view.badge,
                style: TextStyle(fontSize: 10, fontWeight: FontWeight.w800, color: color, letterSpacing: 0.3),
              ),
            ),
            Text(
              view.subtitle,
              style: const TextStyle(fontSize: 11, color: PkTheme.text, height: 1.3),
            ),
          ],
        ),
        const SizedBox(height: 2),
        Text(
          view.priceTimeLabel,
          style: const TextStyle(fontSize: 11, color: PkTheme.muted, height: 1.3),
        ),
        if (view.quoteTickLabel != null)
          Text(
            view.quoteTickLabel!,
            style: const TextStyle(fontSize: 10, color: PkTheme.muted, height: 1.3),
          ),
        if (view.issues.isNotEmpty) ...[
          const SizedBox(height: 4),
          Wrap(
            spacing: 4,
            runSpacing: 4,
            children: [
              for (final issue in view.issues)
                _Chip(issue, PkTheme.orange),
            ],
          ),
        ],
        if (view.reasons.isNotEmpty) ...[
          const SizedBox(height: 4),
          Wrap(
            spacing: 4,
            runSpacing: 4,
            children: [
              for (final reason in view.reasons)
                _Chip(reason, PkTheme.blue),
            ],
          ),
        ],
      ],
    );
  }

  static Color _tone(ProvenanceTone tone) {
    switch (tone) {
      case ProvenanceTone.live:
        return PkTheme.green;
      case ProvenanceTone.bar:
        return PkTheme.yellow;
      case ProvenanceTone.historical:
        return PkTheme.blue;
      case ProvenanceTone.stale:
        return PkTheme.red;
      case ProvenanceTone.missing:
        return PkTheme.orange;
      case ProvenanceTone.unknown:
        return PkTheme.muted;
    }
  }
}

class _Chip extends StatelessWidget {
  const _Chip(this.text, this.color);

  final String text;
  final Color color;

  @override
  Widget build(BuildContext context) {
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 6, vertical: 2),
      decoration: BoxDecoration(
        color: color.withValues(alpha: 0.12),
        borderRadius: BorderRadius.circular(4),
      ),
      child: Text(text, style: TextStyle(fontSize: 10, height: 1.3, color: color)),
    );
  }
}
