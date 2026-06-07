import 'package:flutter/material.dart';

import '../../core/theme/pk_theme.dart';
import '../../widgets/swing_opportunity_card.dart';
import 'swing_action_groups.dart';

/// Phase 230.1 — collapsible operational buckets with counts.
class SwingCollapsibleSections extends StatelessWidget {
  const SwingCollapsibleSections({
    super.key,
    required this.sections,
    required this.defaultExpanded,
    this.loading = false,
    this.emptyMessage = 'No opportunities in this view.',
  });

  final List<SwingActionSection> sections;
  final Map<String, bool> defaultExpanded;
  final bool loading;
  final String emptyMessage;

  @override
  Widget build(BuildContext context) {
    if (sections.isEmpty && !loading) {
      return Padding(
        padding: const EdgeInsets.all(16),
        child: Text(emptyMessage, style: const TextStyle(color: PkTheme.muted)),
      );
    }
    if (loading && sections.isEmpty) {
      return const Padding(
        padding: EdgeInsets.all(32),
        child: Center(child: CircularProgressIndicator(strokeWidth: 2)),
      );
    }

    return Column(
      children: [
        for (final section in sections)
          Card(
            color: PkTheme.panel,
            margin: const EdgeInsets.only(bottom: 8),
            clipBehavior: Clip.antiAlias,
            child: Theme(
              data: Theme.of(context).copyWith(dividerColor: Colors.transparent),
              child: ExpansionTile(
                initiallyExpanded: defaultExpanded[section.bucketKey] ?? false,
                tilePadding: const EdgeInsets.symmetric(horizontal: 12, vertical: 2),
                childrenPadding: const EdgeInsets.fromLTRB(8, 0, 8, 8),
                title: Text(
                  '${section.title} (${section.items.length})',
                  style: const TextStyle(
                    fontSize: 12,
                    fontWeight: FontWeight.w700,
                    color: PkTheme.text,
                    letterSpacing: 0.5,
                  ),
                ),
                subtitle: section.summary != null && section.summary!.isNotEmpty
                    ? Text(
                        section.summary!,
                        style: const TextStyle(fontSize: 10, color: PkTheme.muted),
                      )
                    : null,
                children: section.items
                    .map((o) => SwingOpportunityCard(opp: o, tradingFocused: true))
                    .toList(),
              ),
            ),
          ),
      ],
    );
  }
}

/// Default expand/collapse for long buckets.
const Map<String, bool> kLongSectionExpanded = {
  'BUY_NOW': true,
  'BUY_PULLBACK': true,
  'WAIT': false,
  'TAKE_PROFITS': false,
};

/// Default expand/collapse for short buckets.
const Map<String, bool> kShortSectionExpanded = {
  'PUT_NOW': true,
  'WAIT_FOR_BOUNCE': true,
  'LATE_SHORT': false,
};
