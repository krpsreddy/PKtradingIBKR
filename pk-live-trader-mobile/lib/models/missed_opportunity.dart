/// Phase 235 — valid regime but not in mobile top ranks.
class MissedOpportunity {
  const MissedOpportunity({
    required this.symbol,
    required this.regime,
    required this.lifecycle,
    required this.scannerScore,
    required this.finalRank,
    required this.scannerRank,
    this.rejectionReason,
    this.rejectionReasons = const [],
  });

  final String symbol;
  final String regime;
  final String lifecycle;
  final int scannerScore;
  final int finalRank;
  final int scannerRank;
  final String? rejectionReason;
  final List<String> rejectionReasons;

  factory MissedOpportunity.fromJson(Map<String, dynamic> j) {
    List<String> reasons(dynamic raw) {
      if (raw is! List) return const [];
      return raw.whereType<String>().toList();
    }

    return MissedOpportunity(
      symbol: j['symbol'] as String? ?? '',
      regime: j['regime'] as String? ?? '',
      lifecycle: j['lifecycle'] as String? ?? '',
      scannerScore: (j['scannerScore'] as num?)?.toInt() ?? 0,
      finalRank: (j['finalRank'] as num?)?.toInt() ?? 0,
      scannerRank: (j['scannerRank'] as num?)?.toInt() ?? 0,
      rejectionReason: j['rejectionReason'] as String?,
      rejectionReasons: reasons(j['rejectionReasons']),
    );
  }
}
