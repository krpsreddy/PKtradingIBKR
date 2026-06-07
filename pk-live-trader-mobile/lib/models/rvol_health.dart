class RvolSourceMixEntry {
  const RvolSourceMixEntry({required this.source, required this.count});

  final String source;
  final int count;

  factory RvolSourceMixEntry.fromJson(Map<String, dynamic> json) {
    return RvolSourceMixEntry(
      source: json['source'] as String? ?? 'NONE',
      count: json['count'] as int? ?? 0,
    );
  }
}

class RvolHealthReport {
  const RvolHealthReport({
    required this.summary,
    required this.universeRvolHealthState,
    required this.rvolDataFailure,
    required this.rvolPenaltySuppressed,
    required this.zeroRvolCount,
    required this.universeSize,
    this.rvolSourceMix = const [],
  });

  final String universeRvolHealthState;
  final bool rvolDataFailure;
  final bool rvolPenaltySuppressed;
  final int zeroRvolCount;
  final int universeSize;
  final RvolUniverseSummary summary;
  final List<RvolSourceMixEntry> rvolSourceMix;

  factory RvolHealthReport.fromJson(Map<String, dynamic> json) {
    final summaryJson = json['summary'] as Map<String, dynamic>? ?? {};
    final mixRaw = json['rvolSourceMix'] as List<dynamic>? ?? const [];
    return RvolHealthReport(
      summary: RvolUniverseSummary.fromJson(summaryJson),
      universeRvolHealthState: json['universeRvolHealthState'] as String? ?? 'UNKNOWN',
      rvolDataFailure: json['rvolDataFailure'] as bool? ?? false,
      rvolPenaltySuppressed: json['rvolPenaltySuppressed'] as bool? ?? false,
      zeroRvolCount: summaryJson['rvolZeroCount'] as int? ?? 0,
      universeSize: summaryJson['universeSize'] as int? ?? 0,
      rvolSourceMix: mixRaw
          .whereType<Map<String, dynamic>>()
          .map(RvolSourceMixEntry.fromJson)
          .toList(),
    );
  }
}

class RvolUniverseSummary {
  const RvolUniverseSummary({
    required this.universeSize,
    required this.rvolZeroCount,
    required this.rvolHealthyCount,
    required this.zeroRvolPercent,
    required this.healthyRvolPercent,
  });

  final int universeSize;
  final int rvolZeroCount;
  final int rvolHealthyCount;
  final double zeroRvolPercent;
  final double healthyRvolPercent;

  factory RvolUniverseSummary.fromJson(Map<String, dynamic> json) {
    return RvolUniverseSummary(
      universeSize: json['universeSize'] as int? ?? 0,
      rvolZeroCount: json['rvolZeroCount'] as int? ?? 0,
      rvolHealthyCount: json['rvolHealthyCount'] as int? ?? 0,
      zeroRvolPercent: (json['zeroRvolPercent'] as num?)?.toDouble() ?? 0,
      healthyRvolPercent: (json['healthyRvolPercent'] as num?)?.toDouble() ?? 0,
    );
  }
}
