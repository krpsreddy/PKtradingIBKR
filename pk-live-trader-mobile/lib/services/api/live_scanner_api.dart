import 'package:dio/dio.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../models/scanner_snapshot.dart';
import 'dio_client.dart';

class LiveScannerApi {
  LiveScannerApi(this._dio);

  final Dio _dio;

  /// Live scanner snapshot. A 200 response is not a live tick.
  Future<ScannerSnapshot> snapshot() async {
    final r = await _dio.get<Map<String, dynamic>>('/api/live-scanner/snapshot');
    return ScannerSnapshot.fromJson(r.data ?? {});
  }
}

final liveScannerApiProvider = Provider<LiveScannerApi>(
  (ref) => LiveScannerApi(ref.watch(dioProvider)),
);
