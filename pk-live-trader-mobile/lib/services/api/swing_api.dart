import 'package:dio/dio.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../models/swing_opportunity.dart';
import '../../models/swing_portfolio.dart';
import '../../models/swing_validation.dart';
import 'api_options.dart';
import 'dio_client.dart';

class SwingListResponse {
  const SwingListResponse({required this.opportunities, this.generatedAt});

  final List<SwingOpportunity> opportunities;
  final String? generatedAt;
}

class SwingApi {
  SwingApi(this._dio);

  final Dio _dio;

  Future<SwingListResponse> longs({int limit = 40}) async {
    final r = await _dio.get<Map<String, dynamic>>(
      '/api/swing/longs',
      queryParameters: {'limit': limit},
      options: ApiOptions.slow(),
    );
    return _parseList(r.data, isShort: false);
  }

  Future<SwingListResponse> shorts({int limit = 40}) async {
    final r = await _dio.get<Map<String, dynamic>>(
      '/api/swing/shorts',
      queryParameters: {'limit': limit},
      options: ApiOptions.slow(),
    );
    return _parseList(r.data, isShort: true);
  }

  Future<SwingScannerSnapshot> refreshServer() async {
    final r = await _dio.post<Map<String, dynamic>>(
      '/api/swing/refresh',
      options: ApiOptions.slow(),
    );
    final data = r.data ?? {};
    final longsRaw = data['longs'];
    final shortsRaw = data['shorts'];
    List<SwingOpportunity> parseList(dynamic raw, {required bool isShort}) {
      if (raw is! List) return const [];
      return raw
          .whereType<Map<String, dynamic>>()
          .map((j) => SwingOpportunity.fromJson(j, isShort: isShort))
          .toList();
    }

    return SwingScannerSnapshot(
      longs: parseList(longsRaw, isShort: false),
      shorts: parseList(shortsRaw, isShort: true),
      refreshedAt: data['refreshedAt'] as String?,
      symbolCount: (data['symbolCount'] as num?)?.toInt(),
    );
  }

  Future<SwingOpportunity?> tradePlan(String sym) async {
    final r = await _dio.get<Map<String, dynamic>>(
      '/api/swing/trade-plan/${sym.toUpperCase()}',
      options: ApiOptions.slow(),
    );
    final data = r.data;
    if (data == null) return null;
    final opp = data['opportunity'] as Map<String, dynamic>?;
    if (opp != null) {
      final side = data['side'] as String? ?? 'LONG';
      return SwingOpportunity.fromJson(opp, isShort: side == 'SHORT');
    }
    return SwingOpportunity.fromJson(data, isShort: false);
  }

  Future<SwingPortfolioSnapshot> portfolio({double? capital}) async {
    final r = await _dio.get<Map<String, dynamic>>(
      '/api/swing/portfolio',
      queryParameters: capital != null ? {'capital': capital} : null,
      options: ApiOptions.slow(),
    );
    return SwingPortfolioSnapshot.fromJson(r.data ?? {});
  }

  Future<SwingPortfolioSnapshot> rebuildPortfolio({double? capital}) async {
    final r = await _dio.post<Map<String, dynamic>>(
      '/api/swing/portfolio/rebuild',
      queryParameters: capital != null ? {'capital': capital} : null,
      options: ApiOptions.slow(),
    );
    return SwingPortfolioSnapshot.fromJson(r.data ?? {});
  }

  Future<SwingValidationDashboard> validationDashboard({int days = 30}) async {
    final r = await _dio.get<Map<String, dynamic>>(
      '/api/swing/validation/dashboard',
      queryParameters: {'days': days},
      options: ApiOptions.slow(),
    );
    return SwingValidationDashboard.fromJson(r.data ?? {});
  }

  Future<SwingOpportunity?> symbol(String sym) async {
    final r = await _dio.get<Map<String, dynamic>>(
      '/api/swing/intelligence/${sym.toUpperCase()}',
      options: ApiOptions.slow(),
    );
    final data = r.data;
    if (data == null) return null;
    final isShort = (data['dailyShortGrade'] as String? ?? 'NONE') != 'NONE'
        && (data['dailyLongGrade'] as String? ?? 'AVOID') == 'AVOID';
    return SwingOpportunity.fromJson(data, isShort: isShort);
  }

  SwingListResponse _parseList(Map<String, dynamic>? raw, {required bool isShort}) {
    if (raw == null) {
      return const SwingListResponse(opportunities: []);
    }
    final list = raw['opportunities'];
    if (list is! List) {
      return SwingListResponse(
        opportunities: const [],
        generatedAt: raw['generatedAt'] as String?,
      );
    }
    final opps = list
        .whereType<Map<String, dynamic>>()
        .map((j) => SwingOpportunity.fromJson(j, isShort: isShort))
        .toList();
    return SwingListResponse(
      opportunities: opps,
      generatedAt: raw['generatedAt'] as String?,
    );
  }
}

final swingApiProvider = Provider<SwingApi>((ref) {
  return SwingApi(ref.watch(dioProvider));
});
