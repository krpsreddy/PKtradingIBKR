import 'package:dio/dio.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../models/trading_readiness.dart';
import 'api_options.dart';
import 'dio_client.dart';

class SystemApi {
  SystemApi(this._dio);

  final Dio _dio;

  Future<TradingReadiness> tradingReadiness() async {
    final r = await _dio.get<Map<String, dynamic>>(
      '/api/system/trading-readiness',
      options: ApiOptions.slow(),
    );
    return TradingReadiness.fromJson(r.data ?? {});
  }
}

final systemApiProvider = Provider<SystemApi>((ref) {
  return SystemApi(ref.watch(dioProvider));
});
