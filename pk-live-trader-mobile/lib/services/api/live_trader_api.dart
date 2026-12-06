import 'package:dio/dio.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../models/live_trader_snapshot.dart';
import '../../models/operational_monitor.dart';
import '../../models/portfolio_state.dart';
import '../../models/stream_state.dart';
import '../../models/runtime_controls.dart';
import '../../models/tier1_snapshot.dart';
import 'api_options.dart';
import 'dio_client.dart';

class LiveTraderApi {
  LiveTraderApi(this._dio);

  final Dio _dio;

  Future<Tier1Snapshot> tier1() async {
    final r = await _dio.get<Map<String, dynamic>>(
      '/api/live-trader/tier1',
      options: ApiOptions.slow(),
    );
    return Tier1Snapshot.fromJson(r.data ?? {});
  }

  /// Phase 187 — realtime 5m intraday rankings (Intraday tab).
  Future<Tier1Snapshot> liveScan({int limit = 8}) async {
    final r = await _dio.get<Map<String, dynamic>>(
      '/api/live-trader/live-scan',
      queryParameters: {'limit': limit},
      options: ApiOptions.slow(),
    );
    return Tier1Snapshot.fromJson(r.data ?? {});
  }

  Future<LiveTraderSnapshot> snapshot() async {
    final r = await _dio.get<Map<String, dynamic>>(
      '/api/live-trader/snapshot',
      options: ApiOptions.slow(),
    );
    return LiveTraderSnapshot.fromJson(r.data ?? {});
  }

  Future<RuntimeControls> runtime() async {
    final r = await _dio.get<Map<String, dynamic>>('/api/live-trader/runtime');
    return RuntimeControls.fromJson(r.data ?? {});
  }

  Future<RuntimeControls> putRuntime(RuntimeControls patch) async {
    final r = await _dio.put<Map<String, dynamic>>(
      '/api/live-trader/runtime',
      data: patch.toPatchJson(),
    );
    return RuntimeControls.fromJson(r.data ?? {});
  }

  /// Execution only. Body is exactly {"enabled": true|false}.
  Future<Map<String, dynamic>> putExecutionEnabled(bool enabled) async {
    try {
      final r = await _dio.put<Map<String, dynamic>>(
        '/api/live-trader/runtime/execution',
        data: {'enabled': enabled},
      );
      return r.data ?? {};
    } on DioException catch (e) {
      if (e.response?.statusCode == 409) {
        throw ExecutionUpdateException(executionGuardReason(e.response?.data));
      }
      rethrow;
    }
  }

  /// SCAN only. Does not send execution, auto, or Telegram fields.
  Future<Map<String, dynamic>> putScanningEnabled(bool enabled) async {
    try {
      final r = await _dio.put<Map<String, dynamic>>(
        '/api/live-trader/runtime/scanning',
        data: {'enabled': enabled},
      );
      return r.data ?? {};
    } on DioException catch (e) {
      if (e.response?.statusCode == 409) {
        throw ScanningUpdateException(
          'Kill switch is active. Scanning stays off.',
          killSwitch: true,
        );
      }
      throw ScanningUpdateException(e.message ?? 'Scanning update failed');
    }
  }

  Future<void> testTelegram() async {
    await _dio.post<void>('/api/live-trader/telegram/test');
  }

  Future<PortfolioState> portfolioState() async {
    final r = await _dio.get<Map<String, dynamic>>(
      '/api/live-trader/portfolio-state',
      options: ApiOptions.slow(),
    );
    return PortfolioState.fromJson(r.data ?? {});
  }

  Future<OperationalMonitor> ops() async {
    final r = await _dio.get<Map<String, dynamic>>(
      '/api/live-trader/ops',
      options: ApiOptions.slow(),
    );
    return OperationalMonitor.fromJson(r.data ?? {});
  }

  Future<StreamState> streamState() async {
    final r = await _dio.get<Map<String, dynamic>>('/api/live-trader/stream-state');
    return StreamState.fromJson(r.data ?? {});
  }

  Future<void> killSwitch() async {
    await _dio.post<void>('/api/live-trader/kill-switch');
  }

  Future<void> resetKillSwitch() async {
    await _dio.post<void>('/api/live-trader/kill-switch/reset');
  }
}

final liveTraderApiProvider = Provider<LiveTraderApi>(
  (ref) => LiveTraderApi(ref.watch(dioProvider)),
);

class ExecutionUpdateException implements Exception {
  ExecutionUpdateException(this.message);

  final String message;

  @override
  String toString() => message;
}

/// Reads the guard text from a 409 body. A generic status word is not a reason.
String executionGuardReason(Object? data) {
  if (data is String && data.trim().isNotEmpty) return data.trim();
  if (data is Map) {
    for (final key in ['message', 'reason', 'safetyReason', 'detail']) {
      final value = data[key];
      if (value is String && value.trim().isNotEmpty) return value.trim();
    }
    final safety = data['safety'];
    if (safety is Map) {
      final reason = safety['reason'];
      if (reason is String && reason.trim().isNotEmpty) return reason.trim();
    }
    final error = data['error'];
    if (error is String) {
      final text = error.trim();
      if (text.isNotEmpty && text.toLowerCase() != 'conflict') return text;
    }
  }
  return 'Execution stayed off.';
}

class ScanningUpdateException implements Exception {
  ScanningUpdateException(this.message, {this.killSwitch = false});

  final String message;
  final bool killSwitch;

  @override
  String toString() => message;
}
