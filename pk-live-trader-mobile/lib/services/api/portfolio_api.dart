import 'package:dio/dio.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../models/portfolio.dart';
import 'api_options.dart';
import 'dio_client.dart';

/// Read-only cross-strategy endpoints. GET only; never places or changes orders.
class PortfolioApi {
  PortfolioApi(this._dio);

  final Dio _dio;

  Future<PortfolioPositions> positions({String strategy = 'ALL'}) async {
    final r = await _dio.get<Map<String, dynamic>>(
      '/api/portfolio/positions',
      queryParameters: {'strategy': strategy},
      options: ApiOptions.slow(),
    );
    return PortfolioPositions.fromJson(r.data ?? const {});
  }

  Future<PortfolioPnl> pnl() async {
    final r = await _dio.get<Map<String, dynamic>>('/api/portfolio/pnl',
        options: ApiOptions.slow());
    return PortfolioPnl.fromJson(r.data ?? const {});
  }

  Future<StrategyHealth> health() async {
    final r = await _dio.get<Map<String, dynamic>>('/api/strategies/health',
        options: ApiOptions.slow());
    return StrategyHealth.fromJson(r.data ?? const {});
  }

  Future<StrategyTradePage> trades(String strategyId, {String limit = 'all'}) async {
    final r = await _dio.get<Map<String, dynamic>>(
      '/api/strategies/${Uri.encodeComponent(strategyId)}/trades',
      queryParameters: {'limit': limit},
      options: ApiOptions.slow(),
    );
    return StrategyTradePage.fromJson(r.data ?? const {});
  }
}

final portfolioApiProvider = Provider<PortfolioApi>((ref) {
  return PortfolioApi(ref.watch(dioProvider));
});
