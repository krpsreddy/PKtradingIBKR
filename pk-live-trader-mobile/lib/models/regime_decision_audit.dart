class RegimeDecisionAudit {
  const RegimeDecisionAudit({
    required this.symbol,
    this.latest,
    this.timeline = const [],
  });

  final String symbol;
  final RegimeDecisionDetail? latest;
  final List<RegimeTimelineEntry> timeline;

  factory RegimeDecisionAudit.fromJson(Map<String, dynamic> j) {
    return RegimeDecisionAudit(
      symbol: j['symbol'] as String? ?? '',
      latest: j['latest'] is Map<String, dynamic>
          ? RegimeDecisionDetail.fromJson(j['latest'] as Map<String, dynamic>)
          : null,
      timeline: (j['timeline'] as List<dynamic>? ?? const [])
          .whereType<Map<String, dynamic>>()
          .map(RegimeTimelineEntry.fromJson)
          .toList(),
    );
  }
}

class RegimeDecisionDetail {
  const RegimeDecisionDetail({
    required this.timestampMs,
    required this.scanGeneration,
    required this.scannerRank,
    required this.finalRegime,
    required this.bullishDisplayRegime,
    required this.bearishLifecycle,
    required this.winningEngine,
    required this.winningScore,
    required this.bullish,
    required this.bearish,
    required this.premarket,
    required this.ranking,
    required this.trace,
  });

  final int timestampMs;
  final int scanGeneration;
  final int scannerRank;
  final String finalRegime;
  final String bullishDisplayRegime;
  final String bearishLifecycle;
  final String winningEngine;
  final int winningScore;
  final BullishCandidates bullish;
  final BearishCandidates bearish;
  final PremarketInfluence premarket;
  final RankingInputs ranking;
  final DecisionTrace trace;

  factory RegimeDecisionDetail.fromJson(Map<String, dynamic> j) {
    return RegimeDecisionDetail(
      timestampMs: (j['timestampMs'] as num?)?.toInt() ?? 0,
      scanGeneration: (j['scanGeneration'] as num?)?.toInt() ?? 0,
      scannerRank: (j['scannerRank'] as num?)?.toInt() ?? 0,
      finalRegime: j['finalRegime'] as String? ?? '',
      bullishDisplayRegime: j['bullishDisplayRegime'] as String? ?? '',
      bearishLifecycle: j['bearishLifecycle'] as String? ?? '',
      winningEngine: j['winningEngine'] as String? ?? '',
      winningScore: (j['winningScore'] as num?)?.toInt() ?? 0,
      bullish: BullishCandidates.fromJson(j['bullish'] as Map<String, dynamic>? ?? {}),
      bearish: BearishCandidates.fromJson(j['bearish'] as Map<String, dynamic>? ?? {}),
      premarket: PremarketInfluence.fromJson(j['premarket'] as Map<String, dynamic>? ?? {}),
      ranking: RankingInputs.fromJson(j['ranking'] as Map<String, dynamic>? ?? {}),
      trace: DecisionTrace.fromJson(j['trace'] as Map<String, dynamic>? ?? {}),
    );
  }
}

class BullishCandidates {
  const BullishCandidates({
    required this.compressionBreakoutScore,
    required this.earlyExpansionScore,
    required this.continuationScore,
    required this.secondLegScore,
  });

  final int compressionBreakoutScore;
  final int earlyExpansionScore;
  final int continuationScore;
  final int secondLegScore;

  factory BullishCandidates.fromJson(Map<String, dynamic> j) {
    return BullishCandidates(
      compressionBreakoutScore: (j['compressionBreakoutScore'] as num?)?.toInt() ?? 0,
      earlyExpansionScore: (j['earlyExpansionScore'] as num?)?.toInt() ?? 0,
      continuationScore: (j['continuationScore'] as num?)?.toInt() ?? 0,
      secondLegScore: (j['secondLegScore'] as num?)?.toInt() ?? 0,
    );
  }
}

class BearishCandidates {
  const BearishCandidates({
    required this.earlyWeaknessScore,
    required this.failedTrendScore,
    required this.distributionScore,
    required this.rolloverScore,
  });

  final int earlyWeaknessScore;
  final int failedTrendScore;
  final int distributionScore;
  final int rolloverScore;

  factory BearishCandidates.fromJson(Map<String, dynamic> j) {
    return BearishCandidates(
      earlyWeaknessScore: (j['earlyWeaknessScore'] as num?)?.toInt() ?? 0,
      failedTrendScore: (j['failedTrendScore'] as num?)?.toInt() ?? 0,
      distributionScore: (j['distributionScore'] as num?)?.toInt() ?? 0,
      rolloverScore: (j['rolloverScore'] as num?)?.toInt() ?? 0,
    );
  }
}

class PremarketInfluence {
  const PremarketInfluence({
    required this.pmState,
    required this.pmScore,
    required this.pmPenalty,
    required this.gapPct,
  });

  final String pmState;
  final int pmScore;
  final int pmPenalty;
  final double gapPct;

  factory PremarketInfluence.fromJson(Map<String, dynamic> j) {
    return PremarketInfluence(
      pmState: j['pmState'] as String? ?? '',
      pmScore: (j['pmScore'] as num?)?.toInt() ?? 0,
      pmPenalty: (j['pmPenalty'] as num?)?.toInt() ?? 0,
      gapPct: (j['gapPct'] as num?)?.toDouble() ?? 0,
    );
  }
}

class RankingInputs {
  const RankingInputs({
    required this.conviction,
    required this.dominance,
    required this.persistence,
    required this.rvol,
    required this.integrity,
  });

  final int conviction;
  final int dominance;
  final int persistence;
  final double rvol;
  final int integrity;

  factory RankingInputs.fromJson(Map<String, dynamic> j) {
    return RankingInputs(
      conviction: (j['conviction'] as num?)?.toInt() ?? 0,
      dominance: (j['dominance'] as num?)?.toInt() ?? 0,
      persistence: (j['persistence'] as num?)?.toInt() ?? 0,
      rvol: (j['rvol'] as num?)?.toDouble() ?? 0,
      integrity: (j['integrity'] as num?)?.toInt() ?? 0,
    );
  }
}

class DecisionTrace {
  const DecisionTrace({
    required this.selectedRegime,
    required this.rejectedRegimes,
    required this.penaltyReasons,
    required this.summaryReason,
  });

  final String selectedRegime;
  final List<RejectedRegime> rejectedRegimes;
  final List<String> penaltyReasons;
  final String summaryReason;

  factory DecisionTrace.fromJson(Map<String, dynamic> j) {
    return DecisionTrace(
      selectedRegime: j['selectedRegime'] as String? ?? '',
      rejectedRegimes: (j['rejectedRegimes'] as List<dynamic>? ?? const [])
          .whereType<Map<String, dynamic>>()
          .map(RejectedRegime.fromJson)
          .toList(),
      penaltyReasons: (j['penaltyReasons'] as List<dynamic>? ?? const [])
          .map((e) => e.toString())
          .toList(),
      summaryReason: j['summaryReason'] as String? ?? '',
    );
  }
}

class RejectedRegime {
  const RejectedRegime({
    required this.regime,
    required this.engine,
    required this.score,
    required this.reason,
  });

  final String regime;
  final String engine;
  final int score;
  final String reason;

  factory RejectedRegime.fromJson(Map<String, dynamic> j) {
    return RejectedRegime(
      regime: j['regime'] as String? ?? '',
      engine: j['engine'] as String? ?? '',
      score: (j['score'] as num?)?.toInt() ?? 0,
      reason: j['reason'] as String? ?? '',
    );
  }
}

class RegimeTimelineEntry {
  const RegimeTimelineEntry({
    required this.timestampMs,
    required this.timeLabel,
    required this.finalRegime,
    required this.winningEngine,
    required this.winningScore,
    required this.topBullishScore,
    required this.topBearishScore,
    required this.bullishLeader,
    required this.bearishLeader,
  });

  final int timestampMs;
  final String timeLabel;
  final String finalRegime;
  final String winningEngine;
  final int winningScore;
  final int topBullishScore;
  final int topBearishScore;
  final String bullishLeader;
  final String bearishLeader;

  factory RegimeTimelineEntry.fromJson(Map<String, dynamic> j) {
    return RegimeTimelineEntry(
      timestampMs: (j['timestampMs'] as num?)?.toInt() ?? 0,
      timeLabel: j['timeLabel'] as String? ?? '',
      finalRegime: j['finalRegime'] as String? ?? '',
      winningEngine: j['winningEngine'] as String? ?? '',
      winningScore: (j['winningScore'] as num?)?.toInt() ?? 0,
      topBullishScore: (j['topBullishScore'] as num?)?.toInt() ?? 0,
      topBearishScore: (j['topBearishScore'] as num?)?.toInt() ?? 0,
      bullishLeader: j['bullishLeader'] as String? ?? '',
      bearishLeader: j['bearishLeader'] as String? ?? '',
    );
  }
}

class RegimeConflictRow {
  const RegimeConflictRow({
    required this.symbol,
    required this.timestampMs,
    required this.finalRegime,
    required this.bullishLeader,
    required this.topBullishScore,
    required this.bearishLeader,
    required this.topBearishScore,
    required this.margin,
    required this.summaryReason,
  });

  final String symbol;
  final int timestampMs;
  final String finalRegime;
  final String bullishLeader;
  final int topBullishScore;
  final String bearishLeader;
  final int topBearishScore;
  final int margin;
  final String summaryReason;

  factory RegimeConflictRow.fromJson(Map<String, dynamic> j) {
    return RegimeConflictRow(
      symbol: j['symbol'] as String? ?? '',
      timestampMs: (j['timestampMs'] as num?)?.toInt() ?? 0,
      finalRegime: j['finalRegime'] as String? ?? '',
      bullishLeader: j['bullishLeader'] as String? ?? '',
      topBullishScore: (j['topBullishScore'] as num?)?.toInt() ?? 0,
      bearishLeader: j['bearishLeader'] as String? ?? '',
      topBearishScore: (j['topBearishScore'] as num?)?.toInt() ?? 0,
      margin: (j['margin'] as num?)?.toInt() ?? 0,
      summaryReason: j['summaryReason'] as String? ?? '',
    );
  }
}
