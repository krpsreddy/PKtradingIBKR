import 'package:dio/dio.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../models/strategy_dashboard.dart';
import 'api_options.dart';
import 'dio_client.dart';

/// Strategy selector and per-strategy dashboard (backend `/api/strategies`).
class StrategyApi {
  StrategyApi(this._dio);

  final Dio _dio;

  Future<StrategyCatalog> catalog() async {
    final r = await _dio.get<Map<String, dynamic>>('/api/strategies');
    return StrategyCatalog.fromJson(r.data ?? const {});
  }

  Future<void> select(String strategyId) async {
    await _dio.post<Map<String, dynamic>>(
      '/api/strategies/active',
      data: {'strategyId': strategyId, 'changedBy': 'mobile'},
    );
  }

  Future<StrategyDashboard> dashboard(String strategyId) async {
    final r = await _dio.get<Map<String, dynamic>>(
      '/api/strategies/${Uri.encodeComponent(strategyId)}/dashboard',
      options: ApiOptions.slow(),
    );
    return StrategyDashboard.fromJson(r.data ?? const {});
  }
}

final strategyApiProvider = Provider<StrategyApi>((ref) {
  return StrategyApi(ref.watch(dioProvider));
});
