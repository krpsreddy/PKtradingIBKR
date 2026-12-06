import 'package:dio/dio.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../models/live_trader_snapshot.dart';
import '../../models/paper_position.dart';
import 'api_options.dart';
import 'dio_client.dart';

class PaperExecutionApi {
  PaperExecutionApi(this._dio);

  final Dio _dio;

  Future<void> setMode(String mode) async {
    await _dio.put<void>(
      '/api/paper-execution/mode',
      data: {'mode': mode},
    );
  }

  /// Read-only paper execution status. Not used to change the mode.
  Future<PaperStatus> status() async {
    final r = await _dio.get<Map<String, dynamic>>('/api/paper-execution/status');
    return PaperStatus.fromJson(r.data);
  }

  Future<PaperMonitorSnapshot> monitor() async {
    final r = await _dio.get<Map<String, dynamic>>(
      '/api/paper-execution/monitor',
      options: ApiOptions.slow(),
    );
    return PaperMonitorSnapshot.fromJson(r.data ?? {});
  }

  Future<PaperPosition> exitMarket(int positionId) async {
    final r = await _dio.post<Map<String, dynamic>>(
      '/api/positions/$positionId/exit-market',
      options: ApiOptions.slow(),
    );
    return PaperPosition.fromJson(r.data ?? {});
  }

  Future<PaperPosition> exitLimit(int positionId, double limitPrice) async {
    final r = await _dio.post<Map<String, dynamic>>(
      '/api/positions/$positionId/exit-limit',
      data: {'limitPrice': limitPrice},
      options: ApiOptions.slow(),
    );
    return PaperPosition.fromJson(r.data ?? {});
  }

  Future<PaperPosition> cancelExit(int positionId) async {
    final r = await _dio.post<Map<String, dynamic>>(
      '/api/positions/$positionId/exit-cancel',
      options: ApiOptions.slow(),
    );
    return PaperPosition.fromJson(r.data ?? {});
  }

  Future<ExecutionAnalytics> analytics() async {
    final r = await _dio.get<Map<String, dynamic>>(
      '/api/paper-execution/analytics',
      options: ApiOptions.slow(),
    );
    return ExecutionAnalytics.fromJson(r.data ?? {});
  }
}

final paperExecutionApiProvider = Provider<PaperExecutionApi>(
  (ref) => PaperExecutionApi(ref.watch(dioProvider)),
);
