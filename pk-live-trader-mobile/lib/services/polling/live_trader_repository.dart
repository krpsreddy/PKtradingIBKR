import 'dart:async';

import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../core/config/app_config.dart';
import '../../core/config/backend_config.dart';
import '../../core/util/api_errors.dart';
import '../../models/live_trader_snapshot.dart';
import '../../models/paper_position.dart';
import '../../models/quote.dart';
import '../../models/portfolio_state.dart';
import '../../models/runtime_controls.dart';
import '../../models/tier1_snapshot.dart';
import '../api/live_trader_api.dart';
import '../api/mobile_dashboard_api.dart';
import '../api/paper_execution_api.dart';
import '../api/quotes_api.dart';

bool _backendReady(Ref ref) => ref.read(backendConfigProvider).ready;

/// Phase 231 — viewer mode: reads cached dashboard only (no scan/quote polling).
class LiveTerminalState {
  const LiveTerminalState({
    this.tier1,
    this.liveScan,
    this.snapshot,
    this.runtime,
    this.quotes = const {},
    this.quoteDelayed = false,
    this.loading = true,
    this.error,
    this.executionUpdatePending = false,
    this.executionRejection,
    this.lastDashboardAt,
    this.portfolio,
    this.dashboardGeneratedAt,
    this.analytics,
  });

  final Tier1Snapshot? tier1;
  final Tier1Snapshot? liveScan;
  final LiveTraderSnapshot? snapshot;
  final RuntimeControls? runtime;
  final Map<String, SymbolQuote> quotes;
  final bool quoteDelayed;
  final bool loading;
  final String? error;
  final bool executionUpdatePending;

  /// Last rejected execution request. Not the current execution mode.
  final String? executionRejection;
  final DateTime? lastDashboardAt;
  final PortfolioState? portfolio;
  final int? dashboardGeneratedAt;
  final ExecutionAnalytics? analytics;

  LiveTerminalState copyWith({
    Tier1Snapshot? tier1,
    Tier1Snapshot? liveScan,
    LiveTraderSnapshot? snapshot,
    RuntimeControls? runtime,
    Map<String, SymbolQuote>? quotes,
    bool? quoteDelayed,
    bool? loading,
    String? error,
    bool? executionUpdatePending,
    String? executionRejection,
    DateTime? lastDashboardAt,
    PortfolioState? portfolio,
    int? dashboardGeneratedAt,
    ExecutionAnalytics? analytics,
    bool clearError = false,
    bool clearExecutionRejection = false,
  }) =>
      LiveTerminalState(
        tier1: tier1 ?? this.tier1,
        liveScan: liveScan ?? this.liveScan,
        snapshot: snapshot ?? this.snapshot,
        runtime: runtime ?? this.runtime,
        quotes: quotes ?? this.quotes,
        quoteDelayed: quoteDelayed ?? this.quoteDelayed,
        loading: loading ?? this.loading,
        error: clearError ? null : (error ?? this.error),
        executionUpdatePending: executionUpdatePending ?? this.executionUpdatePending,
        executionRejection: clearExecutionRejection
            ? null
            : (executionRejection ?? this.executionRejection),
        lastDashboardAt: lastDashboardAt ?? this.lastDashboardAt,
        portfolio: portfolio ?? this.portfolio,
        dashboardGeneratedAt: dashboardGeneratedAt ?? this.dashboardGeneratedAt,
        analytics: analytics ?? this.analytics,
      );
}

class LiveTraderRepository extends Notifier<LiveTerminalState> {
  /// Always-on viewer refresh (backend publishes cache every 5s).
  Timer? _dashboardTimer;
  Timer? _quoteTimer;
  bool _disposed = false;
  int _bootGen = 0;
  int _scanGen = 0;
  bool _executionBusy = false;

  LiveTraderApi get _api => ref.read(liveTraderApiProvider);
  MobileDashboardApi get _dashboardApi => ref.read(mobileDashboardApiProvider);
  PaperExecutionApi get _paperApi => ref.read(paperExecutionApiProvider);
  QuotesApi get _quotesApi => ref.read(quotesApiProvider);

  @override
  LiveTerminalState build() {
    ref.onDispose(_dispose);
    ref.listen(backendConfigProvider, (prev, next) {
      if (!next.ready) return;
      final urlChanged = prev == null || prev.apiBase != next.apiBase;
      final becameReady = prev == null || (!prev.ready && next.ready);
      if (urlChanged || becameReady) {
        Future.microtask(reconnect);
      }
    }, fireImmediately: true);
    return const LiveTerminalState(loading: true);
  }

  /// Phase 231 — legacy hook; dashboard polling is always on after connect.
  void setViewerRefreshInterval(Duration? interval) {
    if (interval != null && _backendReady(ref)) {
      unawaited(refreshDashboard());
    }
  }

  void _startDashboardPolling() {
    _dashboardTimer?.cancel();
    _dashboardTimer = Timer.periodic(
      AppConfig.intradayRefreshInterval,
      (_) => refreshDashboard(),
    );
  }

  /// Live IBKR marks for visible symbols (intraday / positions tabs).
  void setQuoteRefreshInterval(Duration? interval) {
    _quoteTimer?.cancel();
    _quoteTimer = null;
    if (interval != null) {
      unawaited(refreshQuotes());
      _quoteTimer = Timer.periodic(interval, (_) => refreshQuotes());
    }
  }

  Future<void> reconnect() async {
    if (!_backendReady(ref)) return;
    _dashboardTimer?.cancel();
    _quoteTimer?.cancel();
    final gen = ++_bootGen;
    state = state.copyWith(loading: true, clearError: true);
    await refreshDashboard(gen: gen);
    _startDashboardPolling();
    await refreshQuotes(gen: gen);
  }

  Future<void> refreshDashboard({int? gen}) async {
    if (!_backendReady(ref)) return;
    final g = gen ?? _bootGen;
    try {
      final dash = await _dashboardApi.dashboard().timeout(const Duration(seconds: 25));
      if (_disposed || g != _bootGen) return;
      state = LiveTerminalState(
        tier1: dash.tier1,
        liveScan: dash.liveScan,
        snapshot: dash.snapshot,
        runtime: dash.runtime,
        loading: false,
        lastDashboardAt: DateTime.now(),
        dashboardGeneratedAt: dash.generatedAt,
        analytics: dash.analytics,
        quotes: state.quotes,
        quoteDelayed: state.quoteDelayed,
        executionUpdatePending: state.executionUpdatePending,
        executionRejection: state.executionRejection,
      );
      unawaited(refreshQuotes(gen: g));
    } catch (e) {
      if (_disposed || g != _bootGen) return;
      final msg = e is TimeoutException
          ? 'Connection timed out'
          : (e is Exception ? e.toString().replaceFirst('Exception: ', '') : '$e');
      final hasCache = state.tier1 != null || state.snapshot != null;
      if (isTransientApiError(e) && hasCache) return;
      state = state.copyWith(
        loading: false,
        error: hasCache ? friendlyApiError(e) : 'Backend unreachable: $msg',
      );
    }
  }

  Future<void> updateRuntime(RuntimeControls next) async {
    state = state.copyWith(runtime: next);
    try {
      final rt = await _api.putRuntime(next);
      if (next.executionMode == 'OFF' || next.executionMode == 'PAPER_RESEARCH') {
        await _paperApi.setMode(next.executionMode);
      }
      state = state.copyWith(runtime: rt, clearError: true);
      await refreshDashboard();
    } catch (e) {
      state = state.copyWith(error: e.toString());
    }
  }

  Future<void> toggleScanning() async {
    final rt = state.runtime;
    if (rt == null) return;
    final enabled = !rt.scanningEnabled;
    final gen = ++_scanGen;
    try {
      final confirmed = await _api.putScanningEnabled(enabled);
      if (_disposed || gen != _scanGen) return;
      final next = rt.applyConfirmed(confirmed);
      state = state.copyWith(runtime: next, clearError: true);
      await refreshDashboard();
    } on ScanningUpdateException catch (e) {
      if (_disposed || gen != _scanGen) return;
      state = state.copyWith(
        runtime: e.killSwitch ? rt.copyWith(scanningEnabled: false) : rt,
        error: e.message,
      );
    } catch (e) {
      if (_disposed || gen != _scanGen) return;
      state = state.copyWith(runtime: rt, error: e.toString());
    }
  }

  Future<void> toggleTelegram() async {
    final rt = state.runtime;
    if (rt == null) return;
    await updateRuntime(rt.copyWith(telegramEnabled: !rt.telegramEnabled));
  }

  Future<void> toggleBackgroundHydration() async {
    final rt = state.runtime;
    if (rt == null) return;
    await updateRuntime(
      rt.copyWith(backgroundHydrationEnabled: !rt.backgroundHydrationEnabled),
    );
  }

  Future<void> togglePutAssist() async {
    final rt = state.runtime;
    if (rt == null) return;
    await updateRuntime(rt.copyWith(
      bearishAssistMode: rt.putAssistEnabled ? 'LONG_ONLY' : 'LONG_PLUS_PUT_ASSIST',
    ));
  }

  Future<void> toggleAutoExec() async {
    final rt = state.runtime;
    if (rt == null || _executionBusy) return;
    final enabling = !rt.executionEngaged;
    _executionBusy = true;
    state = state.copyWith(
      executionUpdatePending: true,
      clearError: true,
      clearExecutionRejection: true,
    );
    try {
      final confirmed = await _api.putExecutionEnabled(enabling);
      if (_disposed) return;
      state = state.copyWith(
        runtime: rt.applyConfirmed(confirmed),
        executionUpdatePending: false,
        clearError: true,
        clearExecutionRejection: true,
      );
    } on ExecutionUpdateException catch (e) {
      if (_disposed) return;
      state = state.copyWith(
        runtime: rt.copyWith(autoExecutionEnabled: false, executionMode: 'OFF'),
        executionUpdatePending: false,
        executionRejection: e.message,
        clearError: true,
      );
    } catch (e) {
      if (_disposed) return;
      if (isUnknownExecutionOutcome(e)) {
        await _refreshAfterUnknownExecution(rt);
      } else {
        state = state.copyWith(
          runtime: rt,
          executionUpdatePending: false,
          error: e.toString(),
        );
      }
    } finally {
      _executionBusy = false;
    }
  }

  /// Reads runtime and paper status before choosing what to show.
  Future<void> _refreshAfterUnknownExecution(RuntimeControls prior) async {
    RuntimeControls? runtime;
    PaperStatus? paper;
    Object? failure;
    try {
      runtime = await _api.runtime();
    } catch (e) {
      failure = e;
    }
    try {
      paper = await _paperApi.status();
    } catch (e) {
      failure ??= e;
    }
    if (_disposed) return;
    final snap = state.snapshot;
    state = state.copyWith(
      runtime: runtime ?? prior,
      snapshot: snap != null && paper != null ? snap.copyWith(paperStatus: paper) : null,
      executionUpdatePending: false,
      error: failure == null
          ? null
          : 'Execution result was not confirmed. Status was refreshed.',
      clearError: failure == null,
    );
  }

  /// Seeds confirmed runtime without a network call. Tests only.
  void seedForExecutionTest({
    required RuntimeControls runtime,
    LiveTraderSnapshot? snapshot,
  }) {
    state = state.copyWith(runtime: runtime, snapshot: snapshot, loading: false, clearError: true);
  }

  void dismissExecutionRejection() {
    state = state.copyWith(clearExecutionRejection: true);
  }

  Future<void> testTelegram() => _api.testTelegram();

  Future<void> activateKillSwitch() async {
    await _api.killSwitch();
    await refreshDashboard();
    _dashboardTimer?.cancel();
  }

  Future<void> resetKillSwitch() async {
    await _api.resetKillSwitch();
    await refreshDashboard();
  }

  Future<void> refreshNow() async {
    if (!_backendReady(ref)) return;
    await refreshDashboard();
    await refreshQuotes();
  }

  Future<void> refreshQuotes({int? gen}) async {
    if (!_backendReady(ref)) return;
    final g = gen ?? _bootGen;
    final symbols = _symbolsForQuotes();
    if (symbols.isEmpty) return;
    try {
      final batch = await _quotesApi.fetch(symbols).timeout(const Duration(seconds: 12));
      if (_disposed || g != _bootGen) return;
      final delayed = batch.values.any((q) => q.stale);
      state = state.copyWith(quotes: batch, quoteDelayed: delayed, clearError: true);
    } catch (e) {
      if (_disposed || g != _bootGen) return;
      if (isTransientApiError(e) && state.quotes.isNotEmpty) return;
      state = state.copyWith(quoteDelayed: true);
    }
  }

  List<String> _symbolsForQuotes() {
    final out = <String>{};
    void addTier(Tier1Snapshot? t) {
      if (t == null) return;
      if (t.dominant != null) out.add(t.dominant!.symbol);
      for (final o in t.topRanked) {
        out.add(o.symbol);
      }
      for (final o in t.degrading) {
        out.add(o.symbol);
      }
    }
    addTier(state.tier1);
    addTier(state.liveScan);
    for (final p in state.snapshot?.activePositions ?? const []) {
      out.add(p.symbol);
    }
    for (final b in state.snapshot?.topBearishOpportunities ?? const []) {
      out.add(b.symbol);
    }
    return out.where((s) => s.isNotEmpty).toList();
  }

  void _dispose() {
    _disposed = true;
    _bootGen++;
    _dashboardTimer?.cancel();
    _dashboardTimer = null;
    _quoteTimer?.cancel();
    _quoteTimer = null;
  }
}

final liveTerminalProvider =
    NotifierProvider<LiveTraderRepository, LiveTerminalState>(
  LiveTraderRepository.new,
);

final symbolQuoteProvider = Provider.family<SymbolQuote?, String>((ref, sym) {
  return ref.watch(liveTerminalProvider).quotes[sym.toUpperCase()];
});
