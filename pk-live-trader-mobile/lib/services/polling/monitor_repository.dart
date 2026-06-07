import 'dart:async';

import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../core/config/backend_config.dart';
import '../../core/util/api_errors.dart';
import '../../models/current_position_slot.dart';
import '../../models/missed_opportunity.dart';
import '../../models/execution_readiness.dart';
import '../../models/operational_monitor.dart';
import '../../models/paper_position.dart';
import '../../models/false_negative_outcome.dart';
import '../../models/rvol_health.dart';
import '../../models/stream_state.dart';
import '../../models/trading_readiness.dart';
import '../api/mobile_dashboard_api.dart';
import '../api/scanner_audit_api.dart';

class MonitorState {
  const MonitorState({
    this.snapshot,
    this.analytics,
    this.ops,
    this.streamState,
    this.executionReadiness,
    this.currentPositionSlot,
    this.missedOpportunities = const [],
    this.rvolHealth,
    this.falseNegativeOutcomes,
    this.tradingReadiness,
    this.loading = true,
    this.error,
  });

  final PaperMonitorSnapshot? snapshot;
  final ExecutionAnalytics? analytics;
  final OperationalMonitor? ops;
  final StreamState? streamState;
  final ExecutionReadiness? executionReadiness;
  final CurrentPositionSlot? currentPositionSlot;
  final List<MissedOpportunity> missedOpportunities;
  final RvolHealthReport? rvolHealth;
  final FalseNegativeOutcomesReport? falseNegativeOutcomes;
  final TradingReadiness? tradingReadiness;
  final bool loading;
  final String? error;
}

class MonitorRepository extends Notifier<MonitorState> {
  Timer? _timer;
  int _pollGen = 0;

  @override
  MonitorState build() {
    ref.onDispose(() {
      _timer?.cancel();
      _pollGen++;
    });
    ref.listen(backendConfigProvider, (prev, next) {
      if (!next.ready) return;
      final urlChanged = prev == null || prev.apiBase != next.apiBase;
      final becameReady = prev == null || (!prev.ready && next.ready);
      if (urlChanged || becameReady) {
        Future.microtask(reconnect);
      }
    }, fireImmediately: true);
    return const MonitorState(loading: true);
  }

  Future<void> reconnect() async {
    if (!ref.read(backendConfigProvider).ready) return;
    _timer?.cancel();
    final gen = ++_pollGen;
    state = const MonitorState(loading: true);
    await _poll(gen);
  }

  void setRefreshInterval(Duration? interval) {
    _timer?.cancel();
    _timer = null;
    if (interval == null || !ref.read(backendConfigProvider).ready) return;
    final gen = _pollGen;
    _timer = Timer.periodic(interval, (_) => _poll(gen));
  }

  Future<void> _poll(int gen) async {
    if (!ref.read(backendConfigProvider).ready) return;
    try {
      final dash = await ref.read(mobileDashboardApiProvider).dashboard().timeout(
            const Duration(seconds: 45),
          );
      if (gen != _pollGen) return;
      final positions = dash.snapshot.activePositions;
      var missed = dash.missedOpportunities;
      if (missed.isEmpty) {
        try {
          missed = await ref
              .read(scannerAuditApiProvider)
              .missedOpportunities(limit: 50)
              .timeout(const Duration(seconds: 15));
        } catch (_) {
          missed = const [];
        }
      }
      var tradingReadiness = dash.tradingReadiness;
      if (tradingReadiness == null && dash.integrity.ibkrConnected) {
        tradingReadiness = TradingReadiness.fromOperationalMonitor(dash.integrity);
      }
      RvolHealthReport? rvolHealth;
      FalseNegativeOutcomesReport? fnOutcomes;
      try {
        rvolHealth = await ref
            .read(scannerAuditApiProvider)
            .rvolHealth()
            .timeout(const Duration(seconds: 15));
      } catch (_) {
        rvolHealth = state.rvolHealth;
      }
      try {
        fnOutcomes = await ref
            .read(scannerAuditApiProvider)
            .falseNegativeOutcomes(limit: 20)
            .timeout(const Duration(seconds: 15));
      } catch (_) {
        fnOutcomes = state.falseNegativeOutcomes;
      }
      state = MonitorState(
        snapshot: PaperMonitorSnapshot(
          activePositions: positions,
          analytics: dash.analytics,
        ),
        analytics: dash.analytics,
        ops: dash.integrity,
        streamState: dash.streamState,
        executionReadiness: dash.executionReadiness,
        currentPositionSlot: dash.currentPositionSlot,
        missedOpportunities: missed,
        rvolHealth: rvolHealth,
        falseNegativeOutcomes: fnOutcomes,
        tradingReadiness: tradingReadiness,
        loading: false,
      );
    } catch (e) {
      if (gen != _pollGen) return;
      final hasCache = state.snapshot != null || state.ops != null;
      if (isTransientApiError(e) && hasCache) {
        state = MonitorState(
          snapshot: state.snapshot,
          analytics: state.analytics,
          ops: state.ops,
          streamState: state.streamState,
          executionReadiness: state.executionReadiness,
          currentPositionSlot: state.currentPositionSlot,
          missedOpportunities: state.missedOpportunities,
          rvolHealth: state.rvolHealth,
          falseNegativeOutcomes: state.falseNegativeOutcomes,
          tradingReadiness: state.tradingReadiness,
          loading: false,
        );
        return;
      }
      state = MonitorState(loading: false, error: friendlyApiError(e));
    }
  }

  Future<void> refresh() => _poll(_pollGen);
}

final monitorProvider = NotifierProvider<MonitorRepository, MonitorState>(
  MonitorRepository.new,
);
