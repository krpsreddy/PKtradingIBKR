/// Phase 232 — why auto paper did or did not execute.
class ExecutionReadiness {
  const ExecutionReadiness({
    required this.ready,
    required this.paperEnabled,
    required this.liveEnabled,
    required this.qualifiedOpportunityCount,
    required this.blockingReasons,
    required this.passedChecks,
    required this.qualifiedOpportunities,
    required this.lastEvaluationTime,
    required this.nextEvaluationTime,
    this.simulatedFillsOnly = true,
  });

  final bool ready;
  final bool paperEnabled;
  final bool liveEnabled;
  final int qualifiedOpportunityCount;
  final List<String> blockingReasons;
  final List<String> passedChecks;
  final List<QualifiedOpportunityReadiness> qualifiedOpportunities;
  final int lastEvaluationTime;
  final int nextEvaluationTime;
  final bool simulatedFillsOnly;

  factory ExecutionReadiness.fromJson(Map<String, dynamic> j) {
    List<QualifiedOpportunityReadiness> qualified(dynamic raw) {
      if (raw is! List) return const [];
      return raw
          .whereType<Map<String, dynamic>>()
          .map(QualifiedOpportunityReadiness.fromJson)
          .toList();
    }

    List<String> strings(dynamic raw) {
      if (raw is! List) return const [];
      return raw.whereType<String>().toList();
    }

    return ExecutionReadiness(
      ready: j['ready'] as bool? ?? false,
      paperEnabled: j['paperEnabled'] as bool? ?? false,
      liveEnabled: j['liveEnabled'] as bool? ?? false,
      qualifiedOpportunityCount: (j['qualifiedOpportunityCount'] as num?)?.toInt() ?? 0,
      blockingReasons: strings(j['blockingReasons']),
      passedChecks: strings(j['passedChecks']),
      qualifiedOpportunities: qualified(j['qualifiedOpportunities']),
      lastEvaluationTime: (j['lastEvaluationTime'] as num?)?.toInt() ?? 0,
      nextEvaluationTime: (j['nextEvaluationTime'] as num?)?.toInt() ?? 0,
      simulatedFillsOnly: j['simulatedFillsOnly'] as bool? ?? true,
    );
  }
}

class QualifiedOpportunityReadiness {
  const QualifiedOpportunityReadiness({
    required this.symbol,
    required this.rank,
    required this.conviction,
    required this.persistence,
    required this.action,
    required this.executionState,
  });

  final String symbol;
  final int rank;
  final int conviction;
  final int persistence;
  final String action;
  final String executionState;

  factory QualifiedOpportunityReadiness.fromJson(Map<String, dynamic> j) {
    return QualifiedOpportunityReadiness(
      symbol: j['symbol'] as String? ?? '—',
      rank: (j['rank'] as num?)?.toInt() ?? 0,
      conviction: (j['conviction'] as num?)?.toInt() ?? 0,
      persistence: (j['persistence'] as num?)?.toInt() ?? 0,
      action: j['action'] as String? ?? '—',
      executionState: j['executionState'] as String? ?? '—',
    );
  }
}
