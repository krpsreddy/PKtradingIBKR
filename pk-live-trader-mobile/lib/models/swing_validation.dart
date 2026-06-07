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
  });

  final int lookbackDays;
  final double overallWinRate;
  final double averageReturn;
  final double targetHitRate;
  final double stopHitRate;
  final int openTrades;
  final int completedTrades;
  final int signalsEvaluated;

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
    );
  }
}

class SwingBucketStats {
  const SwingBucketStats({
    required this.bucket,
    this.predictions = 0,
    this.successes = 0,
    this.winRate = 0,
    this.averageReturn = 0,
  });

  final String bucket;
  final int predictions;
  final int successes;
  final double winRate;
  final double averageReturn;

  factory SwingBucketStats.fromJson(Map<String, dynamic> json) {
    return SwingBucketStats(
      bucket: json['bucket'] as String? ?? '—',
      predictions: (json['predictions'] as num?)?.toInt() ?? 0,
      successes: (json['successes'] as num?)?.toInt() ?? 0,
      winRate: (json['winRate'] as num?)?.toDouble() ?? 0,
      averageReturn: (json['averageReturn'] as num?)?.toDouble() ?? 0,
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
