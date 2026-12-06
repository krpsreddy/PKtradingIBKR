class PaperPosition {
  const PaperPosition({
    required this.id,
    required this.symbol,
    required this.regime,
    required this.status,
    this.entryPrice,
    this.fillPrice,
    this.quantity,
    this.mfeR,
    this.maeR,
    this.realizedR,
    this.exitSuggestion,
    this.convictionScore,
    this.dominanceScore,
    this.persistenceDurationSec,
    this.currentPrice,
    this.unrealizedPnL,
    this.unrealizedPnLPercent,
    this.daysOpen,
    this.entryTimestampMs,
    this.entryPriceSource,
    this.limitEntryPrice,
    this.executionSource,
    this.orderType,
    this.ibkrOrderId,
    this.orderStatus,
    this.brokerOrderId,
    this.brokerPermId,
    this.submittedTimeMs,
    this.filledTimeMs,
    this.limitPrice,
    this.simulatedFill,
    this.exitIbkrOrderId,
    this.exitOrderStatus,
    this.exitOrderType,
    this.exitLimitPrice,
    this.exitOrderLifecycle,
    this.markSource,
    this.markAsOfEpochMs,
    this.markFreshness,
  });

  final int id;
  final String symbol;
  final String regime;
  final String status;
  final double? entryPrice;
  final double? fillPrice;
  final int? quantity;
  final double? mfeR;
  final double? maeR;
  final double? realizedR;
  final String? exitSuggestion;
  final int? convictionScore;
  final int? dominanceScore;
  final int? persistenceDurationSec;
  final double? currentPrice;
  final double? unrealizedPnL;
  final double? unrealizedPnLPercent;
  final int? daysOpen;
  final int? entryTimestampMs;
  final String? entryPriceSource;
  final double? limitEntryPrice;
  final String? executionSource;
  final String? orderType;
  final String? ibkrOrderId;
  final String? orderStatus;
  final String? brokerOrderId;
  final String? brokerPermId;
  final int? submittedTimeMs;
  final int? filledTimeMs;
  final double? limitPrice;
  final bool? simulatedFill;
  final int? exitIbkrOrderId;
  final String? exitOrderStatus;
  final String? exitOrderType;
  final double? exitLimitPrice;
  final String? exitOrderLifecycle;
  final String? markSource;
  final int? markAsOfEpochMs;
  final String? markFreshness;

  /// Display entry uses fill when available (Phase 233 audit).
  double? get avgEntry => fillPrice ?? entryPrice;

  /// Uses fields the payload actually sent. An absent source stays unlabeled.
  String? get recordKind {
    final source = executionSource?.trim() ?? '';
    final type = orderType?.trim().toUpperCase() ?? '';
    final upper = source.toUpperCase();
    if (upper == 'SIMULATED' || simulatedFill == true || type.startsWith('SIM')) {
      return 'Simulated research';
    }
    if (upper.contains('IBKR') || (ibkrOrderId != null && ibkrOrderId!.trim().isNotEmpty)) {
      return 'IBKR paper';
    }
    if (source.isNotEmpty) return source;
    return null;
  }

  factory PaperPosition.fromJson(Map<String, dynamic> j) => PaperPosition(
        id: (j['id'] as num?)?.toInt() ?? 0,
        symbol: j['symbol'] as String? ?? '',
        regime: j['regime'] as String? ?? '',
        status: j['status'] as String? ?? '',
        entryPrice: (j['entryPrice'] as num?)?.toDouble(),
        fillPrice: (j['fillPrice'] as num?)?.toDouble(),
        quantity: (j['quantity'] as num?)?.toInt(),
        mfeR: (j['mfeR'] as num?)?.toDouble(),
        maeR: (j['maeR'] as num?)?.toDouble(),
        realizedR: (j['realizedR'] as num?)?.toDouble(),
        exitSuggestion: j['exitSuggestion'] as String?,
        convictionScore: (j['convictionScore'] as num?)?.toInt(),
        dominanceScore: (j['dominanceScore'] as num?)?.toInt(),
        persistenceDurationSec: (j['persistenceDurationSec'] as num?)?.toInt(),
        currentPrice: (j['currentPrice'] as num?)?.toDouble(),
        unrealizedPnL: (j['unrealizedPnL'] as num?)?.toDouble(),
        unrealizedPnLPercent: (j['unrealizedPnLPercent'] as num?)?.toDouble(),
        daysOpen: (j['daysOpen'] as num?)?.toInt(),
        entryTimestampMs: (j['entryTimestamp'] != null
                ? DateTime.parse(j['entryTimestamp'] as String).millisecondsSinceEpoch
                : null) ??
            (j['entryTimestampMs'] as num?)?.toInt(),
        entryPriceSource: j['entryPriceSource'] as String?,
        limitEntryPrice: (j['limitEntryPrice'] as num?)?.toDouble(),
        executionSource: j['executionSource'] as String?,
        orderType: j['orderType'] as String?,
        ibkrOrderId: j['ibkrOrderId']?.toString(),
        orderStatus: j['orderStatus'] as String?,
        brokerOrderId: j['brokerOrderId'] as String?,
        brokerPermId: j['brokerPermId'] as String?,
        submittedTimeMs: _instantMs(j, 'submittedTime', 'submittedAt'),
        filledTimeMs: _instantMs(j, 'filledTime', 'filledAt'),
        limitPrice: (j['limitPrice'] as num?)?.toDouble(),
        simulatedFill: j['simulatedFill'] as bool?,
        exitIbkrOrderId: (j['exitIbkrOrderId'] as num?)?.toInt(),
        exitOrderStatus: j['exitOrderStatus'] as String?,
        exitOrderType: j['exitOrderType'] as String?,
        exitLimitPrice: (j['exitLimitPrice'] as num?)?.toDouble(),
        exitOrderLifecycle: j['exitOrderLifecycle'] as String?,
        markSource: j['markSource'] as String?,
        markAsOfEpochMs: (j['markAsOfEpochMs'] as num?)?.toInt(),
        markFreshness: j['markFreshness'] as String?,
      );

  static int? _instantMs(Map<String, dynamic> j, String primary, String fallback) {
    final p = j[primary];
    if (p is String) return DateTime.parse(p).millisecondsSinceEpoch;
    final f = j[fallback];
    if (f is String) return DateTime.parse(f).millisecondsSinceEpoch;
    return (j['${primary}Ms'] as num?)?.toInt();
  }
}

class PnlSummary {
  const PnlSummary({
    required this.unrealizedSumR,
    required this.realizedSumR,
    required this.openPositions,
    required this.closedToday,
    this.avgRealizedR,
    this.continuationCaptures,
    this.snapshotStatus,
    this.avgFavorableExcursion,
    this.avgAdverseExcursion,
    this.excursionUnit,
  });

  final double? unrealizedSumR;
  final double? realizedSumR;
  final int? openPositions;
  final int? closedToday;
  final double? avgRealizedR;
  final int? continuationCaptures;
  final String? snapshotStatus;
  final double? avgFavorableExcursion;
  final double? avgAdverseExcursion;
  final String? excursionUnit;

  factory PnlSummary.fromJson(Map<String, dynamic> j) => PnlSummary(
        unrealizedSumR: (j['unrealizedSumR'] as num?)?.toDouble(),
        realizedSumR: (j['realizedSumR'] as num?)?.toDouble(),
        openPositions: (j['openPositions'] as num?)?.toInt(),
        closedToday: (j['closedToday'] as num?)?.toInt(),
        avgRealizedR: (j['avgRealizedR'] as num?)?.toDouble(),
        continuationCaptures: (j['continuationCaptures'] as num?)?.toInt(),
        snapshotStatus: j['snapshotStatus'] as String?,
        avgFavorableExcursion: (j['avgFavorableExcursion'] as num?)?.toDouble(),
        avgAdverseExcursion: (j['avgAdverseExcursion'] as num?)?.toDouble(),
        excursionUnit: j['excursionUnit'] as String?,
      );
}

class ExecutionAnalytics {
  const ExecutionAnalytics({
    required this.closedCount,
    required this.openCount,
    this.avgRealizedR,
    this.avgMfeR,
    this.avgMaeR,
  });

  final int closedCount;
  final int openCount;
  final double? avgRealizedR;
  final double? avgMfeR;
  final double? avgMaeR;

  factory ExecutionAnalytics.fromJson(Map<String, dynamic> j) => ExecutionAnalytics(
        closedCount: (j['closedCount'] as num?)?.toInt() ?? 0,
        openCount: (j['openCount'] as num?)?.toInt() ?? 0,
        avgRealizedR: (j['avgRealizedR'] as num?)?.toDouble(),
        avgMfeR: (j['avgMfeR'] as num?)?.toDouble(),
        avgMaeR: (j['avgMaeR'] as num?)?.toDouble(),
      );
}

class PaperMonitorSnapshot {
  const PaperMonitorSnapshot({
    required this.activePositions,
    required this.analytics,
  });

  final List<PaperPosition> activePositions;
  final ExecutionAnalytics? analytics;

  factory PaperMonitorSnapshot.fromJson(Map<String, dynamic> j) {
    List<PaperPosition> pos(dynamic raw) {
      if (raw is! List) return const [];
      return raw
          .whereType<Map<String, dynamic>>()
          .map(PaperPosition.fromJson)
          .toList();
    }

    ExecutionAnalytics? analytics;
    final a = j['analytics'];
    if (a is Map<String, dynamic>) analytics = ExecutionAnalytics.fromJson(a);

    return PaperMonitorSnapshot(
      activePositions: pos(j['activePositions']),
      analytics: analytics,
    );
  }
}
