import '../../models/swing_opportunity.dart';

class SwingActionSection {
  const SwingActionSection({
    required this.bucketKey,
    required this.title,
    required this.items,
    this.summary,
  });

  final String bucketKey;
  final String title;
  final List<SwingOpportunity> items;
  final String? summary;
}

/// Phase 230.1 — morning page: top A+/A actionable longs + shorts (max 10).
List<SwingOpportunity> todaysBestEntries(
  List<SwingOpportunity> longs,
  List<SwingOpportunity> shorts, {
  int limit = 10,
}) {
  final picks = <SwingOpportunity>[
    ...longs.where(_isBestLongCandidate),
    ...shorts.where(_isBestShortCandidate),
  ];
  _sortByEntryGrade(picks);
  if (picks.length > limit) {
    return picks.sublist(0, limit);
  }
  return picks;
}

bool _isBestLongCandidate(SwingOpportunity o) {
  final state = o.longEntryState;
  if (state != 'BUY_NOW' && state != 'BUY_PULLBACK') return false;
  final g = o.entryGradeLabel;
  return g == 'A+' || g == 'A';
}

bool _isBestShortCandidate(SwingOpportunity o) {
  final state = o.putEntryState;
  if (state != 'PUT_NOW' && state != 'WAIT_FOR_BOUNCE') return false;
  final g = o.entryGradeLabel;
  return g == 'A+' || g == 'A';
}

/// Phase 230.1 — full long operational buckets.
List<SwingActionSection> groupLongSwings(List<SwingOpportunity> items) {
  const order = ['BUY_NOW', 'BUY_PULLBACK', 'WAIT', 'TAKE_PROFITS'];
  const labels = {
    'BUY_NOW': 'BUY NOW',
    'BUY_PULLBACK': 'BUY PULLBACK',
    'WAIT': 'WAIT',
    'TAKE_PROFITS': 'TAKE PROFITS',
    'AVOID': 'AVOID',
  };
  return _group(items, order, labels, (o) => o.longEntryState);
}

/// Phase 230.1 — full short operational buckets.
List<SwingActionSection> groupShortSwings(List<SwingOpportunity> items) {
  const order = ['PUT_NOW', 'WAIT_FOR_BOUNCE', 'LATE_SHORT'];
  const labels = {
    'PUT_NOW': 'PUT NOW',
    'WAIT_FOR_BOUNCE': 'WAIT FOR BOUNCE',
    'LATE_SHORT': 'LATE SHORT',
    'AVOID': 'AVOID',
  };
  return _group(items, order, labels, (o) => o.putEntryState);
}

List<SwingActionSection> _group(
  List<SwingOpportunity> items,
  List<String> order,
  Map<String, String> labels,
  String? Function(SwingOpportunity) keyFn,
) {
  final buckets = <String, List<SwingOpportunity>>{};
  for (final o in items) {
    final key = keyFn(o) ?? 'AVOID';
    buckets.putIfAbsent(key, () => []).add(o);
  }
  final sections = <SwingActionSection>[];
  for (final key in order) {
    final list = buckets.remove(key);
    if (list != null && list.isNotEmpty) {
      _sortByEntryGrade(list);
      sections.add(SwingActionSection(
        bucketKey: key,
        title: labels[key] ?? key,
        items: list,
        summary: _entryGradeSummary(list),
      ));
    }
  }
  for (final entry in buckets.entries) {
    if (entry.value.isNotEmpty) {
      _sortByEntryGrade(entry.value);
      sections.add(SwingActionSection(
        bucketKey: entry.key,
        title: labels[entry.key] ?? entry.key.replaceAll('_', ' '),
        items: entry.value,
        summary: _entryGradeSummary(entry.value),
      ));
    }
  }
  return sections;
}

void _sortByEntryGrade(List<SwingOpportunity> items) {
  items.sort((a, b) {
    final g = _entryGradeRank(a.entryGradeLabel).compareTo(_entryGradeRank(b.entryGradeLabel));
    if (g != 0) return g;
    return b.finalRankScore.compareTo(a.finalRankScore);
  });
}

int _entryGradeRank(String label) {
  return switch (label) {
    'A+' => 0,
    'A' => 1,
    'B' => 2,
    'C' => 3,
    _ => 4,
  };
}

String _entryGradeSummary(List<SwingOpportunity> items) {
  var aPlus = 0;
  var a = 0;
  var b = 0;
  for (final o in items) {
    switch (o.entryGradeLabel) {
      case 'A+':
        aPlus++;
      case 'A':
        a++;
      case 'B':
        b++;
      default:
        break;
    }
  }
  final n = items.length;
  final opp = n == 1 ? 'opportunity' : 'opportunities';
  return '$n $opp · A+ Entries: $aPlus · A Entries: $a · B Entries: $b';
}
