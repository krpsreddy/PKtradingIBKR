class FalseNegativeOutcomesReport {
  const FalseNegativeOutcomesReport({
    required this.outcomes,
    this.severeFalseNegativeCount = 0,
    this.falseNegativeCount = 0,
  });

  final List<FalseNegativeOutcome> outcomes;
  final int severeFalseNegativeCount;
  final int falseNegativeCount;

  factory FalseNegativeOutcomesReport.fromJson(Map<String, dynamic> json) {
    final raw = json['outcomes'] as List<dynamic>? ?? const [];
    return FalseNegativeOutcomesReport(
      outcomes: raw
          .whereType<Map<String, dynamic>>()
          .map(FalseNegativeOutcome.fromJson)
          .toList(),
      severeFalseNegativeCount: json['severeFalseNegativeCount'] as int? ?? 0,
      falseNegativeCount: json['falseNegativeCount'] as int? ?? 0,
    );
  }
}

class FalseNegativeOutcome {
  const FalseNegativeOutcome({
    required this.symbol,
    required this.bullishLeader,
    required this.selectedRegime,
    required this.classification,
    required this.totalPenalty,
    this.maxMovePct,
    this.forwardReturn120m,
  });

  final String symbol;
  final String bullishLeader;
  final String selectedRegime;
  final String classification;
  final int totalPenalty;
  final double? maxMovePct;
  final double? forwardReturn120m;

  factory FalseNegativeOutcome.fromJson(Map<String, dynamic> json) {
    final penalties = json['penalties'] as Map<String, dynamic>? ?? {};
    final forward = json['forward'] as Map<String, dynamic>? ?? {};
    return FalseNegativeOutcome(
      symbol: json['symbol'] as String? ?? '',
      bullishLeader: json['bullishLeader'] as String? ?? '',
      selectedRegime: json['selectedRegime'] as String? ?? '',
      classification: json['classification'] as String? ?? 'PENDING',
      totalPenalty: penalties['totalPenalty'] as int? ?? 0,
      maxMovePct: (forward['maxMovePct'] as num?)?.toDouble(),
      forwardReturn120m: (forward['forwardReturn120m'] as num?)?.toDouble(),
    );
  }
}
