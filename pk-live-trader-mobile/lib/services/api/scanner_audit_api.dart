import 'package:dio/dio.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../models/missed_opportunity.dart';
import '../../models/regime_decision_audit.dart';
import '../../models/false_negative_outcome.dart';
import '../../models/rvol_health.dart';
import 'dio_client.dart';

class ScannerAuditApi {
  ScannerAuditApi(this._dio);

  final Dio _dio;

  Future<List<MissedOpportunity>> missedOpportunities({int limit = 50}) async {
    final r = await _dio.get<List<dynamic>>(
      '/api/scanner/missed-opportunities',
      queryParameters: {'limit': limit},
    );
    final raw = r.data ?? const [];
    return raw
        .whereType<Map<String, dynamic>>()
        .map(MissedOpportunity.fromJson)
        .toList();
  }

  Future<RegimeDecisionAudit> decisionAudit(String symbol) async {
    final r = await _dio.get<Map<String, dynamic>>(
      '/api/scanner/decision-audit/${symbol.toUpperCase()}',
    );
    return RegimeDecisionAudit.fromJson(r.data ?? {});
  }

  Future<List<RegimeConflictRow>> regimeConflicts() async {
    final r = await _dio.get<List<dynamic>>('/api/scanner/regime-conflicts');
    return (r.data ?? const [])
        .whereType<Map<String, dynamic>>()
        .map(RegimeConflictRow.fromJson)
        .toList();
  }

  Future<RvolHealthReport> rvolHealth() async {
    final r = await _dio.get<Map<String, dynamic>>('/api/scanner/rvol-health');
    return RvolHealthReport.fromJson(r.data ?? {});
  }

  Future<FalseNegativeOutcomesReport> falseNegativeOutcomes({int limit = 20}) async {
    final r = await _dio.get<Map<String, dynamic>>(
      '/api/scanner/false-negative-outcomes',
      queryParameters: {'limit': limit},
    );
    return FalseNegativeOutcomesReport.fromJson(r.data ?? {});
  }
}

final scannerAuditApiProvider = Provider<ScannerAuditApi>(
  (ref) => ScannerAuditApi(ref.watch(dioProvider)),
);
