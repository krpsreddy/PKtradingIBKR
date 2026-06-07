class SwingOpportunity {
  const SwingOpportunity({
    required this.symbol,
    required this.dailyRegime,
    required this.dailyLifecycle,
    required this.longGrade,
    required this.shortGrade,
    required this.rsScore,
    required this.persistence,
    required this.maturity,
    required this.historicalWinRate,
    required this.historicalAvgReturn,
    required this.historicalHoldDays,
    required this.continuationProbability,
    required this.confidence,
    required this.summary,
    this.breakdownStrength = 0,
    this.reclaimFailure = 0,
    this.distributionScore = 0,
    this.sector,
    this.isShort = false,
    this.longEntryState,
    this.longEntryGrade,
    this.putEntryState,
    this.putEntryGrade,
    this.trendQualityScore = 0,
    this.entryQualityScore = 0,
    this.riskQualityScore = 0,
    this.finalRankScore = 0,
    this.distanceFromEma20Pct = 0,
    this.distanceFromEma50Pct = 0,
    this.riskLevel = 'MEDIUM',
    this.expectedReturnPct = 0,
    this.longTradePlan,
    this.putTradePlan,
  });

  final String symbol;
  final String dailyRegime;
  final String dailyLifecycle;
  final String longGrade;
  final String shortGrade;
  final int rsScore;
  final int persistence;
  final String maturity;
  final double historicalWinRate;
  final double historicalAvgReturn;
  final double historicalHoldDays;
  final double continuationProbability;
  final int confidence;
  final String summary;
  final int breakdownStrength;
  final int reclaimFailure;
  final int distributionScore;
  final String? sector;
  final bool isShort;
  final String? longEntryState;
  final String? longEntryGrade;
  final String? putEntryState;
  final String? putEntryGrade;
  final int trendQualityScore;
  final int entryQualityScore;
  final int riskQualityScore;
  final int finalRankScore;
  final double distanceFromEma20Pct;
  final double distanceFromEma50Pct;
  final String riskLevel;
  final double expectedReturnPct;
  final SwingTradePlanData? longTradePlan;
  final SwingTradePlanData? putTradePlan;

  SwingTradePlanData? get activeTradePlan => isShort ? putTradePlan : longTradePlan;

  String get expectedMoveDisplay =>
      activeTradePlan?.expectedMove ?? '—';

  String get compactExpectedMove => _compactMove(expectedMoveDisplay);

  String get holdTimeDisplay {
    final planHold = activeTradePlan?.expectedHold;
    if (planHold != null && planHold != '—') return planHold;
    if (historicalHoldDays > 0) {
      return '${historicalHoldDays.toStringAsFixed(0)}d';
    }
    return '—';
  }

  String get historicalWrDisplay =>
      historicalWinRate > 0 ? '${historicalWinRate.toStringAsFixed(0)}% WR' : '—';

  String get displayGrade => isShort ? shortGrade : longGrade;

  String get trendGradeLabel => displayGrade;

  String get entryGradeLabel {
    final raw = isShort ? putEntryGrade : longEntryGrade;
    return _entryGradeLabel(raw);
  }

  String get entryLabel => _entryDisplayLabel(isShort ? putEntryState : longEntryState);

  static String _entryDisplayLabel(String? raw) {
    if (raw == null || raw.isEmpty) return '—';
    return switch (raw) {
      'BUY_NOW' => 'BUY NOW',
      'BUY_PULLBACK' => 'WAIT PULLBACK',
      'WAIT' => 'WAIT',
      'TAKE_PROFITS' => 'TAKE PROFITS',
      'AVOID' => 'AVOID',
      'PUT_NOW' => 'PUT NOW',
      'WAIT_FOR_BOUNCE' => 'WAIT FOR BOUNCE',
      'LATE_SHORT' => 'LATE SHORT',
      'NONE' => '—',
      _ => raw.replaceAll('_', ' '),
    };
  }

  factory SwingOpportunity.fromJson(Map<String, dynamic> json, {bool isShort = false}) {
    final longRaw = json['dailyLongGrade'] as String? ?? json['grade'] as String?;
    final shortRaw = json['dailyShortGrade'] as String? ?? 'NONE';
    return SwingOpportunity(
      symbol: json['symbol'] as String? ?? '',
      dailyRegime: json['dailyRegime'] as String? ?? '—',
      dailyLifecycle: json['dailyLifecycle'] as String? ?? '',
      longGrade: _gradeLabel(longRaw),
      shortGrade: _shortGradeLabel(shortRaw),
      rsScore: (json['rsScore'] as num?)?.toInt() ?? 0,
      persistence: (json['persistence'] as num?)?.toInt() ?? 0,
      maturity: json['maturity'] as String? ?? '—',
      historicalWinRate: (json['historicalWinRate'] as num?)?.toDouble() ?? 0,
      historicalAvgReturn: (json['historicalAvgReturn'] as num?)?.toDouble() ?? 0,
      historicalHoldDays: (json['historicalHoldDays'] as num?)?.toDouble() ?? 0,
      continuationProbability: (json['continuationProbability'] as num?)?.toDouble() ?? 0,
      confidence: (json['confidence'] as num?)?.toInt() ?? 0,
      summary: json['summary'] as String? ?? '',
      breakdownStrength: (json['breakdownStrength'] as num?)?.toInt() ?? 0,
      reclaimFailure: (json['reclaimFailure'] as num?)?.toInt() ?? 0,
      distributionScore: (json['distributionScore'] as num?)?.toInt() ?? 0,
      sector: json['sector'] as String?,
      isShort: isShort,
      longEntryState: json['longEntryState'] as String?,
      longEntryGrade: _entryGradeLabel(json['longEntryGrade'] as String?),
      putEntryState: json['putEntryState'] as String?,
      putEntryGrade: _entryGradeLabel(json['putEntryGrade'] as String?),
      trendQualityScore: (json['trendQualityScore'] as num?)?.toInt() ?? 0,
      entryQualityScore: (json['entryQualityScore'] as num?)?.toInt() ?? 0,
      riskQualityScore: (json['riskQualityScore'] as num?)?.toInt() ?? 0,
      finalRankScore: (json['finalRankScore'] as num?)?.toInt() ?? 0,
      distanceFromEma20Pct: (json['distanceFromEma20Pct'] as num?)?.toDouble() ?? 0,
      distanceFromEma50Pct: (json['distanceFromEma50Pct'] as num?)?.toDouble() ?? 0,
      riskLevel: json['riskLevel'] as String? ?? 'MEDIUM',
      expectedReturnPct: (json['expectedReturnPct'] as num?)?.toDouble()
          ?? (json['historicalAvgReturn'] as num?)?.toDouble()
          ?? 0,
      longTradePlan: SwingTradePlanData.fromJson(json['longTradePlan'] as Map<String, dynamic>?),
      putTradePlan: SwingTradePlanData.fromJson(json['putTradePlan'] as Map<String, dynamic>?),
    );
  }

  static String _compactMove(String move) {
    if (move == '—' || !move.contains(' to ')) return move;
    final parts = move.split(' to ');
    if (parts.length < 2) return move;
    return parts[1].trim();
  }

  static String _entryGradeLabel(String? raw) {
    if (raw == null || raw.isEmpty) return '—';
    return raw
        .replaceAll('ENTRY_', '')
        .replaceAll('A_PLUS', 'A+')
        .replaceAll('_', '');
  }

  static String _gradeLabel(String? raw) {
    if (raw == null) return '—';
    return raw.replaceAll('A_PLUS', 'A+').replaceAll('_', '');
  }

  static String _shortGradeLabel(String? raw) {
    if (raw == null || raw == 'NONE') return '—';
    return raw.replaceAll('PUT_A_PLUS', 'PUT A+').replaceAll('PUT_A', 'PUT A').replaceAll('PUT_B', 'PUT B').replaceAll('_', ' ');
  }
}

class SwingTradePlanData {
  const SwingTradePlanData({
    this.currentPrice = 0,
    this.idealEntryRange = '—',
    this.aggressiveEntry = '—',
    this.riskStop = '—',
    this.riskStopPrice,
    this.profitTarget = '—',
    this.profitTargetPrice,
    this.expectedHold = '—',
    this.expectedMove = '—',
    this.riskReward = '—',
    this.pullbackZone,
    this.zoneReason,
    this.suggestedAction,
  });

  final double currentPrice;
  final String idealEntryRange;
  final String aggressiveEntry;
  final String riskStop;
  final double? riskStopPrice;
  final String profitTarget;
  final double? profitTargetPrice;
  final String expectedHold;
  final String expectedMove;
  final String riskReward;
  final String? pullbackZone;
  final String? zoneReason;
  final String? suggestedAction;

  bool get hasPlan => currentPrice > 0 || expectedMove != '—';

  factory SwingTradePlanData.fromJson(Map<String, dynamic>? json) {
    if (json == null) return const SwingTradePlanData();
    return SwingTradePlanData(
      currentPrice: (json['currentPrice'] as num?)?.toDouble() ?? 0,
      idealEntryRange: json['idealEntryRange'] as String? ?? '—',
      aggressiveEntry: json['aggressiveEntry'] as String? ?? '—',
      riskStop: json['riskStop'] as String? ?? '—',
      riskStopPrice: (json['riskStopPrice'] as num?)?.toDouble(),
      profitTarget: json['profitTarget'] as String? ?? '—',
      profitTargetPrice: (json['profitTargetPrice'] as num?)?.toDouble(),
      expectedHold: json['expectedHold'] as String? ?? '—',
      expectedMove: json['expectedMove'] as String? ?? '—',
      riskReward: json['riskReward'] as String? ?? '—',
      pullbackZone: json['pullbackZone'] as String?,
      zoneReason: json['zoneReason'] as String?,
      suggestedAction: json['suggestedAction'] as String?,
    );
  }
}

class SwingScannerSnapshot {
  const SwingScannerSnapshot({
    required this.longs,
    required this.shorts,
    this.refreshedAt,
    this.symbolCount,
  });

  final List<SwingOpportunity> longs;
  final List<SwingOpportunity> shorts;
  final String? refreshedAt;
  final int? symbolCount;

  factory SwingScannerSnapshot.fromLists({
    required List<SwingOpportunity> longs,
    required List<SwingOpportunity> shorts,
    String? refreshedAt,
  }) {
    return SwingScannerSnapshot(
      longs: longs,
      shorts: shorts,
      refreshedAt: refreshedAt,
    );
  }

  static const empty = SwingScannerSnapshot(longs: [], shorts: []);
}
