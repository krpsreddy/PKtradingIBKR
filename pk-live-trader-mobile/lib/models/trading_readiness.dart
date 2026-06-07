import 'operational_monitor.dart';

/// Phase 241 — unified autonomous trading readiness.
class TradingReadiness {
  const TradingReadiness({
    required this.tradingReady,
    required this.ibkrConnected,
    required this.ibkrReady,
    required this.ibkrStreaming,
    required this.scannerRunning,
    required this.scanningEnabled,
    required this.integrityState,
    required this.allowsExecution,
    required this.rvolHealthState,
    required this.rvolDataFailure,
    required this.paperExecutionEnabled,
    required this.executionMode,
    required this.qualifiedOpportunityCount,
    required this.activePositions,
    required this.maxPositions,
    required this.verifiedStreams,
    required this.maxStreams,
    required this.blockingReasons,
    required this.satisfiedChecks,
    required this.generatedAt,
  });

  final bool tradingReady;
  final bool ibkrConnected;
  final bool ibkrReady;
  final bool ibkrStreaming;
  final bool scannerRunning;
  final bool scanningEnabled;
  final String integrityState;
  final bool allowsExecution;
  final String rvolHealthState;
  final bool rvolDataFailure;
  final bool paperExecutionEnabled;
  final String executionMode;
  final int qualifiedOpportunityCount;
  final int activePositions;
  final int maxPositions;
  final int verifiedStreams;
  final int maxStreams;
  final List<String> blockingReasons;
  final List<String> satisfiedChecks;
  final String generatedAt;

  factory TradingReadiness.fromJson(Map<String, dynamic> j) {
    List<String> strings(dynamic raw) {
      if (raw is! List) return const [];
      return raw.whereType<String>().toList();
    }

    return TradingReadiness(
      tradingReady: j['tradingReady'] as bool? ?? false,
      ibkrConnected: j['ibkrConnected'] as bool? ?? false,
      ibkrReady: j['ibkrReady'] as bool? ?? false,
      ibkrStreaming: j['ibkrStreaming'] as bool? ?? false,
      scannerRunning: j['scannerRunning'] as bool? ?? false,
      scanningEnabled: j['scanningEnabled'] as bool? ?? false,
      integrityState: j['integrityState'] as String? ?? 'UNKNOWN',
      allowsExecution: j['allowsExecution'] as bool? ?? false,
      rvolHealthState: j['rvolHealthState'] as String? ?? 'UNKNOWN',
      rvolDataFailure: j['rvolDataFailure'] as bool? ?? false,
      paperExecutionEnabled: j['paperExecutionEnabled'] as bool? ?? false,
      executionMode: j['executionMode'] as String? ?? 'OFF',
      qualifiedOpportunityCount: (j['qualifiedOpportunityCount'] as num?)?.toInt() ?? 0,
      activePositions: (j['activePositions'] as num?)?.toInt() ?? 0,
      maxPositions: (j['maxPositions'] as num?)?.toInt() ?? 0,
      verifiedStreams: (j['verifiedStreams'] as num?)?.toInt() ?? 0,
      maxStreams: (j['maxStreams'] as num?)?.toInt() ?? 0,
      blockingReasons: strings(j['blockingReasons']),
      satisfiedChecks: strings(j['satisfiedChecks']),
      generatedAt: j['generatedAt'] as String? ?? '',
    );
  }

  /// Lightweight fallback when bundled readiness is absent but ops snapshot exists.
  factory TradingReadiness.fromOperationalMonitor(OperationalMonitor ops) {
    final blockers = <String>[];
    if (!ops.ibkrConnected) blockers.add('IBKR_DISCONNECTED');
    if (!ops.ibkrReady) blockers.add('IBKR_NOT_READY');
    if (!ops.ibkrStreaming) blockers.add('NO_VERIFIED_STREAMS');
    if (!ops.scannerEnabled || ops.scannerAgeMs > 30000) {
      blockers.add('SCANNER_OFF');
    }
    if (ops.dataIntegrityState != 'LIVE') {
      blockers.add('INTEGRITY_${ops.dataIntegrityState}');
    }
    if (ops.executionBlockedByData) blockers.add('INTEGRITY_DEGRADED');
    final ready = blockers.isEmpty && ops.ibkrConnected && ops.ibkrStreaming;
    return TradingReadiness(
      tradingReady: ready,
      ibkrConnected: ops.ibkrConnected,
      ibkrReady: ops.ibkrReady,
      ibkrStreaming: ops.ibkrStreaming,
      scannerRunning: ops.scannerGeneration > 0 && ops.scannerAgeMs < 30000,
      scanningEnabled: ops.scannerEnabled,
      integrityState: ops.dataIntegrityState,
      allowsExecution: !ops.executionBlockedByData,
      rvolHealthState: 'UNKNOWN',
      rvolDataFailure: false,
      paperExecutionEnabled: ops.executionMode.contains('PAPER'),
      executionMode: 'IBKR_PAPER',
      qualifiedOpportunityCount: 0,
      activePositions: ops.openPaperPositions,
      maxPositions: 5,
      verifiedStreams: ops.verifiedActiveStreams,
      maxStreams: ops.registrySubscriptions > 0 ? ops.registrySubscriptions : 8,
      blockingReasons: blockers,
      satisfiedChecks: const [],
      generatedAt: '',
    );
  }
}
