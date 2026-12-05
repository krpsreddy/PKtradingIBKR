import 'opportunity_facts.dart';

class ScannerOpportunity {
  const ScannerOpportunity({
    required this.symbol,
    required this.opportunityType,
    required this.action,
    required this.tone,
    required this.badge,
    required this.convictionScore,
    required this.facts,
  });

  final String symbol;
  final String opportunityType;
  final String action;
  final String tone;
  final String badge;
  final int convictionScore;
  final OpportunityFacts facts;

  factory ScannerOpportunity.fromJson(Map<String, dynamic> j) {
    return ScannerOpportunity(
      symbol: j['symbol'] as String? ?? '',
      opportunityType: j['opportunityType'] as String? ?? '',
      action: j['action'] as String? ?? '',
      tone: j['tone'] as String? ?? '',
      badge: j['badge'] as String? ?? '',
      convictionScore: (j['convictionScore'] as num?)?.toInt() ?? 0,
      facts: OpportunityFacts.fromJson(j),
    );
  }
}

class ScannerSnapshot {
  const ScannerSnapshot({
    required this.advisoryOnly,
    required this.generatedAt,
    required this.hasGeneratedAt,
    required this.symbols,
    required this.opportunities,
    required this.summaryInsights,
    required this.explicitHistorical,
  });

  final bool advisoryOnly;
  final int generatedAt;
  final bool hasGeneratedAt;
  final List<String> symbols;
  final List<ScannerOpportunity> opportunities;
  final List<String> summaryInsights;
  final bool explicitHistorical;

  ScannerOpportunity? bySymbol(String symbol) {
    final key = symbol.toUpperCase();
    for (final o in opportunities) {
      if (o.symbol.toUpperCase() == key) return o;
    }
    return null;
  }

  factory ScannerSnapshot.fromJson(Map<String, dynamic> j) {
    final raw = j['opportunities'];
    final opps = <ScannerOpportunity>[];
    if (raw is List) {
      for (final item in raw) {
        if (item is Map<String, dynamic>) {
          opps.add(ScannerOpportunity.fromJson(item));
        } else if (item is Map) {
          opps.add(ScannerOpportunity.fromJson(item.map((k, v) => MapEntry(k.toString(), v))));
        }
      }
    }
    final mode = (j['mode'] ?? j['resultMode'] ?? j['scanMode'] ?? '').toString().trim().toUpperCase();
    return ScannerSnapshot(
      advisoryOnly: j['advisoryOnly'] as bool? ?? true,
      generatedAt: (j['generatedAt'] as num?)?.toInt() ?? 0,
      hasGeneratedAt: j.containsKey('generatedAt'),
      symbols: j['symbols'] is List ? (j['symbols'] as List).map((e) => e.toString()).toList() : const [],
      opportunities: opps,
      summaryInsights: j['summaryInsights'] is List
          ? (j['summaryInsights'] as List).map((e) => e.toString()).toList()
          : const [],
      explicitHistorical: j['historical'] == true ||
          mode == 'HISTORICAL' ||
          mode == 'HISTORICAL_AS_OF' ||
          mode == 'AS_OF',
    );
  }
}
