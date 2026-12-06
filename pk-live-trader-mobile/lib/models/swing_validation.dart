class SwingValidationSummary {
  const SwingValidationSummary({
    this.lookbackDays = 30,
    this.overallWinRate = 0,
    this.averageReturn = 0,
    this.targetHitRate = 0,
    this.stopHitRate = 0,
    this.openTrades = 0,
    this.completedTrades = 0,
    this.signalsEvaluated = 0,
    this.accuracyDefined,
    this.accuracyDenominator,
    this.unresolvedSignals,
    this.excludedSignals,
  });

  final int lookbackDays;
  final double overallWinRate;
  final double averageReturn;
  final double targetHitRate;
  final double stopHitRate;
  final int openTrades;
  final int completedTrades;
  final int signalsEvaluated;
  final bool? accuracyDefined;
  final int? accuracyDenominator;
  final int? unresolvedSignals;
  final int? excludedSignals;

  String get accuracyText => accuracyRateText(
        accuracyDefined: accuracyDefined,
        accuracyDenominator: accuracyDenominator,
        rate: overallWinRate,
        resolvedFallback: completedTrades,
      );

  factory SwingValidationSummary.fromJson(Map<String, dynamic> json) {
    return SwingValidationSummary(
      lookbackDays: (json['lookbackDays'] as num?)?.toInt() ?? 30,
      overallWinRate: (json['overallWinRate'] as num?)?.toDouble() ?? 0,
      averageReturn: (json['averageReturn'] as num?)?.toDouble() ?? 0,
      targetHitRate: (json['targetHitRate'] as num?)?.toDouble() ?? 0,
      stopHitRate: (json['stopHitRate'] as num?)?.toDouble() ?? 0,
      openTrades: (json['openTrades'] as num?)?.toInt() ?? 0,
      completedTrades: (json['completedTrades'] as num?)?.toInt() ?? 0,
      signalsEvaluated: (json['signalsEvaluated'] as num?)?.toInt() ?? 0,
      accuracyDefined: json['accuracyDefined'] as bool?,
      accuracyDenominator: (json['accuracyDenominator'] as num?)?.toInt(),
      unresolvedSignals: (json['unresolvedSignals'] as num?)?.toInt(),
      excludedSignals: (json['excludedSignals'] as num?)?.toInt(),
    );
  }
}

/// A rate is shown only when a real denominator exists. Undefined is not 0%.
String accuracyRateText({
  required bool? accuracyDefined,
  required int? accuracyDenominator,
  required double rate,
  required int resolvedFallback,
}) {
  if (accuracyDefined == false) return 'Undefined';
  if (accuracyDefined == true) {
    if (accuracyDenominator != null && accuracyDenominator > 0) {
      return '${rate.toStringAsFixed(0)}%';
    }
    return 'Undefined';
  }
  final denom = accuracyDenominator ?? resolvedFallback;
  if (denom > 0) return '${rate.toStringAsFixed(0)}%';
  return 'Undefined';
}

String countOrDash(int? value) => value == null ? '—' : '$value';

/// LONG and SHORT stay separate. Other buckets stay unlabeled as a side.
String accuracyClassLabel(String bucket) {
  final name = bucket.toUpperCase();
  if (name.contains('SHORT') || name.contains('PUT')) return 'SHORT';
  if (name.contains('LONG') || name.contains('BUY')) return 'LONG';
  return 'OTHER';
}

class SwingBucketStats {
  const SwingBucketStats({
    required this.bucket,
    this.predictions = 0,
    this.successes = 0,
    this.winRate = 0,
    this.averageReturn = 0,
    this.accuracyDefined,
    this.accuracyDenominator,
    this.unresolvedSignals,
    this.excludedSignals,
  });

  final String bucket;
  final int predictions;
  final int successes;
  final double winRate;
  final double averageReturn;
  final bool? accuracyDefined;
  final int? accuracyDenominator;
  final int? unresolvedSignals;
  final int? excludedSignals;

  String get side => accuracyClassLabel(bucket);

  String get accuracyText => accuracyRateText(
        accuracyDefined: accuracyDefined,
        accuracyDenominator: accuracyDenominator,
        rate: winRate,
        resolvedFallback: predictions,
      );

  factory SwingBucketStats.fromJson(Map<String, dynamic> json) {
    return SwingBucketStats(
      bucket: json['bucket'] as String? ?? '—',
      predictions: (json['predictions'] as num?)?.toInt() ?? 0,
      successes: (json['successes'] as num?)?.toInt() ?? 0,
      winRate: (json['winRate'] as num?)?.toDouble() ?? 0,
      averageReturn: (json['averageReturn'] as num?)?.toDouble() ?? 0,
      accuracyDefined: json['accuracyDefined'] as bool?,
      accuracyDenominator: (json['accuracyDenominator'] as num?)?.toInt(),
      unresolvedSignals: (json['unresolvedSignals'] as num?)?.toInt(),
      excludedSignals: (json['excludedSignals'] as num?)?.toInt(),
    );
  }
}

class SwingValidationDashboard {
  const SwingValidationDashboard({
    required this.summary30d,
    required this.scannerBanner90d,
    this.byAction = const [],
    this.byEntryGrade = const [],
    this.byRegime = const [],
    this.bestRegime,
    this.worstRegime,
  });

  final SwingValidationSummary summary30d;
  final SwingValidationSummary scannerBanner90d;
  final List<SwingBucketStats> byAction;
  final List<SwingBucketStats> byEntryGrade;
  final List<SwingBucketStats> byRegime;
  final SwingBucketStats? bestRegime;
  final SwingBucketStats? worstRegime;

  factory SwingValidationDashboard.fromJson(Map<String, dynamic> json) {
    List<SwingBucketStats> parseList(String key) {
      final raw = json[key];
      if (raw is! List) return const [];
      return raw
          .whereType<Map<String, dynamic>>()
          .map(SwingBucketStats.fromJson)
          .toList();
    }

    return SwingValidationDashboard(
      summary30d: SwingValidationSummary.fromJson(
        json['summary30d'] as Map<String, dynamic>? ?? {},
      ),
      scannerBanner90d: SwingValidationSummary.fromJson(
        json['scannerBanner90d'] as Map<String, dynamic>? ?? {},
      ),
      byAction: parseList('byAction'),
      byEntryGrade: parseList('byEntryGrade'),
      byRegime: parseList('byRegime'),
      bestRegime: json['bestRegime'] != null
          ? SwingBucketStats.fromJson(json['bestRegime'] as Map<String, dynamic>)
          : null,
      worstRegime: json['worstRegime'] != null
          ? SwingBucketStats.fromJson(json['worstRegime'] as Map<String, dynamic>)
          : null,
    );
  }
}
