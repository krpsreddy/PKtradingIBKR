import 'package:dio/dio.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../models/bearish_opportunity.dart';
import '../../models/current_position_slot.dart';
import '../../models/missed_opportunity.dart';
import '../../models/execution_readiness.dart';
import '../../models/live_trader_snapshot.dart';
import '../../models/operational_monitor.dart';
import '../../models/paper_position.dart';
import '../../models/runtime_controls.dart';
import '../../models/stream_state.dart';
import '../../models/tier1_snapshot.dart';
import '../../models/trading_readiness.dart';
import 'api_options.dart';
import 'dio_client.dart';

/// Phase 231 — read-only cached dashboard from backend producer.
class MobileDashboardPayload {
  const MobileDashboardPayload({
    required this.generatedAt,
    required this.runtime,
    required this.tier1,
    required this.liveScan,
    required this.snapshot,
    required this.integrity,
    this.analytics,
    this.streamState,
    this.executionReadiness,
    this.currentPositionSlot,
    this.missedOpportunities = const [],
    this.tradingReadiness,
  });

  final int generatedAt;
  final RuntimeControls runtime;
  final Tier1Snapshot tier1;
  final Tier1Snapshot liveScan;
  final LiveTraderSnapshot snapshot;
  final OperationalMonitor integrity;
  final ExecutionAnalytics? analytics;
  final StreamState? streamState;
  final ExecutionReadiness? executionReadiness;
  final CurrentPositionSlot? currentPositionSlot;
  final List<MissedOpportunity> missedOpportunities;
  final TradingReadiness? tradingReadiness;

  factory MobileDashboardPayload.fromJson(Map<String, dynamic> j) {
    List<PaperPosition> positions(dynamic raw) {
      if (raw is! List) return const [];
      return raw
          .whereType<Map<String, dynamic>>()
          .map(PaperPosition.fromJson)
          .toList();
    }

    final tier1 = Tier1Snapshot.fromJson(j['tier1'] as Map<String, dynamic>? ?? {});
    final runtime = RuntimeControls.fromJson(j['runtime'] as Map<String, dynamic>? ?? {});

    final snapshot = LiveTraderSnapshot(
      tier1: tier1,
      market: MarketHeartbeat.fromJson(j['market'] as Map<String, dynamic>?),
      paperStatus: PaperStatus.fromJson(j['paperStatus'] as Map<String, dynamic>?),
      activePositions: positions(j['activePositions']),
      pnl: PnlSummary.fromJson(j['pnl'] as Map<String, dynamic>? ?? {}),
      advisories: (j['advisories'] as List?)?.whereType<String>().toList() ?? const [],
      runtime: runtime,
      topBearishOpportunities: _bearish(j['topBearish']),
    );

    return MobileDashboardPayload(
      generatedAt: (j['generatedAt'] as num?)?.toInt() ?? 0,
      runtime: runtime,
      tier1: tier1,
      liveScan: Tier1Snapshot.fromJson(j['liveScan'] as Map<String, dynamic>? ?? {}),
      snapshot: snapshot,
      integrity: OperationalMonitor.fromJson(j['integrity'] as Map<String, dynamic>? ?? {}),
      analytics: j['analytics'] is Map<String, dynamic>
          ? ExecutionAnalytics.fromJson(j['analytics'] as Map<String, dynamic>)
          : null,
      streamState: j['streamState'] is Map<String, dynamic>
          ? StreamState.fromJson(j['streamState'] as Map<String, dynamic>)
          : null,
      executionReadiness: j['executionReadiness'] is Map<String, dynamic>
          ? ExecutionReadiness.fromJson(j['executionReadiness'] as Map<String, dynamic>)
          : null,
      currentPositionSlot: j['currentPositionSlot'] is Map<String, dynamic>
          ? CurrentPositionSlot.fromJson(j['currentPositionSlot'] as Map<String, dynamic>)
          : null,
      missedOpportunities: _missed(j['missedOpportunities']),
      tradingReadiness: j['tradingReadiness'] is Map<String, dynamic>
          ? TradingReadiness.fromJson(j['tradingReadiness'] as Map<String, dynamic>)
          : null,
    );
  }
}

class MobileDashboardApi {
  MobileDashboardApi(this._dio);

  final Dio _dio;

  Future<MobileDashboardPayload> dashboard() async {
    final r = await _dio.get<Map<String, dynamic>>(
      '/api/mobile/dashboard',
      options: ApiOptions.slow(),
    );
    return MobileDashboardPayload.fromJson(r.data ?? {});
  }
}

List<MissedOpportunity> _missed(dynamic raw) {
  if (raw is! List) return const [];
  return raw
      .whereType<Map<String, dynamic>>()
      .map(MissedOpportunity.fromJson)
      .toList();
}

List<BearishOpportunity> _bearish(dynamic raw) {
  if (raw is! List) return const [];
  return raw
      .whereType<Map<String, dynamic>>()
      .map(BearishOpportunity.fromJson)
      .toList();
}

final mobileDashboardApiProvider = Provider<MobileDashboardApi>(
  (ref) => MobileDashboardApi(ref.watch(dioProvider)),
);
