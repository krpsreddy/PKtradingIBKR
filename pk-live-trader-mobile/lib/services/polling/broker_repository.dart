import 'dart:async';

import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../core/config/backend_config.dart';
import '../../core/util/api_errors.dart';
import '../../models/broker_connection_status.dart';
import '../../models/broker_profile.dart';
import '../api/broker_api.dart';
import 'live_trader_repository.dart';
import 'monitor_repository.dart';

class BrokerUiState {
  const BrokerUiState({
    this.status,
    this.profiles = const [],
    this.loading = true,
    this.switching = false,
    this.error,
    this.statusFromFallback = false,
  });

  final BrokerConnectionStatus? status;
  final List<BrokerProfile> profiles;
  final bool loading;
  final bool switching;
  final String? error;
  final bool statusFromFallback;

  BrokerUiState copyWith({
    BrokerConnectionStatus? status,
    List<BrokerProfile>? profiles,
    bool? loading,
    bool? switching,
    String? error,
    bool? statusFromFallback,
    bool clearError = false,
  }) =>
      BrokerUiState(
        status: status ?? this.status,
        profiles: profiles ?? this.profiles,
        loading: loading ?? this.loading,
        switching: switching ?? this.switching,
        error: clearError ? null : (error ?? this.error),
        statusFromFallback: statusFromFallback ?? this.statusFromFallback,
      );
}

class BrokerRepository extends Notifier<BrokerUiState> {
  Timer? _statusTimer;
  bool _disposed = false;
  int _bootGen = 0;

  BrokerApi get _api => ref.read(brokerApiProvider);

  @override
  BrokerUiState build() {
    ref.onDispose(_dispose);
    ref.listen(backendConfigProvider, (prev, next) {
      if (!next.ready) return;
      final urlChanged = prev == null || prev.apiBase != next.apiBase;
      final becameReady = prev == null || (!prev.ready && next.ready);
      if (urlChanged || becameReady) {
        Future.microtask(bootstrap);
      }
    }, fireImmediately: true);
    ref.listen(monitorProvider, (prev, next) {
      if (state.status != null && !state.statusFromFallback && state.error == null) {
        return;
      }
      final ops = next.ops;
      if (ops == null || !ops.ibkrConnected) return;
      state = state.copyWith(
        status: BrokerConnectionStatus.fromOperationalMonitor(ops),
        loading: false,
        statusFromFallback: true,
        error: state.error ?? 'Broker API unreachable — showing dashboard IBKR state',
      );
    });
    return const BrokerUiState(loading: true);
  }

  Future<void> bootstrap() async {
    _statusTimer?.cancel();
    final gen = ++_bootGen;
    state = state.copyWith(loading: true, clearError: true);
    Object? lastError;
    for (var attempt = 0; attempt < 3; attempt++) {
      try {
        final profiles = await _api.profiles();
        final status = await _api.status();
        if (_disposed || gen != _bootGen) return;
        state = state.copyWith(
          profiles: profiles,
          status: status,
          loading: false,
          statusFromFallback: false,
          clearError: true,
        );
        _startPolling();
        return;
      } catch (e) {
        lastError = e;
        if (_disposed || gen != _bootGen) return;
        if (attempt < 2 && isTransientApiError(e)) {
          await Future.delayed(Duration(seconds: 2 + attempt));
          continue;
        }
        break;
      }
    }
    final fallback = _fallbackStatus();
    if (_disposed || gen != _bootGen) return;
    if (fallback != null) {
      state = state.copyWith(
        status: fallback,
        loading: false,
        statusFromFallback: true,
        error: 'Broker API unreachable — showing dashboard IBKR state',
      );
      _startPolling();
      return;
    }
    state = state.copyWith(
      loading: false,
      error: friendlyApiError(lastError ?? 'Broker unreachable'),
    );
  }

  BrokerConnectionStatus? _fallbackStatus() {
    final ops = ref.read(monitorProvider).ops;
    if (ops != null && (ops.ibkrConnected || ops.ibkrReady)) {
      return BrokerConnectionStatus.fromOperationalMonitor(ops);
    }
    final paper = ref.read(liveTerminalProvider).snapshot?.paperStatus;
    if (paper != null && paper.ibkrConnected) {
      return BrokerConnectionStatus(
        status: 'CONNECTED',
        phase: 'CONNECTED',
        mode: paper.mode,
        profile: 'Evolution',
        profileId: '',
        host: '',
        port: 0,
        clientId: 0,
        connected: true,
        ready: true,
        streaming: false,
        message: 'From dashboard snapshot',
        updatedAt: DateTime.now().millisecondsSinceEpoch,
      );
    }
    return null;
  }

  void _startPolling() {
    _statusTimer?.cancel();
    _statusTimer = Timer.periodic(const Duration(seconds: 4), (_) => refreshStatus());
  }

  Future<void> refreshStatus() async {
    try {
      final s = await _api.status();
      if (_disposed) return;
      final switching = state.switching && !s.connected;
      state = state.copyWith(
        status: s,
        switching: switching ? state.switching : false,
        statusFromFallback: false,
        clearError: true,
      );
    } catch (e) {
      if (_disposed) return;
      if (isTransientApiError(e) && state.status != null) {
        return;
      }
      final fallback = _fallbackStatus();
      if (fallback != null) {
        state = state.copyWith(
          status: fallback,
          statusFromFallback: true,
          error: 'Broker API slow — dashboard IBKR state',
        );
        return;
      }
      state = state.copyWith(error: friendlyApiError(e));
    }
  }

  Future<void> connect(String profileId) async {
    state = state.copyWith(switching: true, clearError: true);
    try {
      final s = await _api.connect(profileId);
      if (_disposed) return;
      state = state.copyWith(
        status: s,
        switching: false,
        statusFromFallback: false,
        clearError: true,
      );
      await ref.read(liveTerminalProvider.notifier).refreshNow();
    } catch (e) {
      if (_disposed) return;
      state = state.copyWith(
        switching: false,
        error: friendlyApiError(e),
      );
      try {
        final s = await _api.status();
        state = state.copyWith(status: s, statusFromFallback: false);
      } catch (_) {}
    }
  }

  Future<void> reconnect() async {
    state = state.copyWith(switching: true, clearError: true);
    try {
      final s = await _api.reconnect();
      if (_disposed) return;
      state = state.copyWith(
        status: s,
        switching: false,
        statusFromFallback: false,
        clearError: true,
      );
      await ref.read(liveTerminalProvider.notifier).refreshNow();
    } catch (e) {
      if (_disposed) return;
      state = state.copyWith(
        switching: false,
        error: friendlyApiError(e),
      );
    }
  }

  void _dispose() {
    _disposed = true;
    _bootGen++;
    _statusTimer?.cancel();
    _statusTimer = null;
  }
}

final brokerConnectionProvider =
    NotifierProvider<BrokerRepository, BrokerUiState>(BrokerRepository.new);
