import 'dart:convert';

import 'package:dio/dio.dart';

import '../../core/config/scanner_ui_config.dart';
import '../../models/scanner_v2_models.dart';

class ScannerV2AuthException implements Exception {
  ScannerV2AuthException([this.message = 'PIN required']);
  final String message;
  @override
  String toString() => message;
}

class ScannerV2BusyException implements Exception {
  ScannerV2BusyException([this.message = 'A scan is already running']);
  final String message;
  @override
  String toString() => message;
}

class ScannerV2ApiException implements Exception {
  ScannerV2ApiException(this.message, {this.statusCode});
  final String message;
  final int? statusCode;
  @override
  String toString() => message;
}

abstract class ScannerV2Client {
  Future<bool> checkSession();
  Future<bool> login(String pin);
  Future<ScannerV2StatusResponse> status();
  Future<void> startScan();
  Future<ScannerUiApiSettings> setGrokNewsCheck(bool enabled);

  /// Body of GET `/raw/run/RUN/morning.json` (PIN-protected). Null when
  /// it is missing or the run name is not a plain folder name.
  /// Auth failures still throw [ScannerV2AuthException].
  Future<String?> morningRunJson(String runName);
}

typedef ScannerV2ClientFactory = ScannerV2Client Function({
  required String baseUrl,
  String? sessionCookie,
  void Function(String cookie)? onCookie,
  void Function()? onUnauthorized,
});

ScannerV2Client createScannerV2Client({
  required String baseUrl,
  String? sessionCookie,
  void Function(String cookie)? onCookie,
  void Function()? onUnauthorized,
}) {
  return ScannerV2Api(
    baseUrl: baseUrl,
    sessionCookie: sessionCookie,
    onCookie: onCookie,
    onUnauthorized: onUnauthorized,
  );
}

/// HTTP client for the Scanner v2 FastAPI web UI (cookie session after PIN login).
class ScannerV2Api implements ScannerV2Client {
  ScannerV2Api({
    required String baseUrl,
    String? sessionCookie,
    void Function(String cookie)? onCookie,
    void Function()? onUnauthorized,
    Dio? dio,
  })  : _onCookie = onCookie,
        _sessionCookie = sessionCookie,
        _dio = dio ??
            Dio(BaseOptions(
              baseUrl: baseUrl,
              connectTimeout: ScannerUiConfig.connectTimeout,
              receiveTimeout: ScannerUiConfig.receiveTimeout,
              headers: {'Accept': 'application/json'},
            )) {
    _dio.interceptors.add(
      InterceptorsWrapper(
        onRequest: (options, handler) {
          final cookie = _sessionCookie;
          if (cookie != null && cookie.isNotEmpty) {
            options.headers['Cookie'] = cookie;
          }
          handler.next(options);
        },
        onResponse: (response, handler) {
          final extracted = extractSessionCookie(response.headers);
          if (extracted != null) {
            _sessionCookie = extracted;
            _onCookie?.call(extracted);
          }
          handler.next(response);
        },
        onError: (err, handler) {
          if (err.response?.statusCode == 401) {
            onUnauthorized?.call();
          }
          handler.next(err);
        },
      ),
    );
  }

  final Dio _dio;
  final void Function(String cookie)? _onCookie;
  String? _sessionCookie;

  void updateSessionCookie(String? cookie) {
    _sessionCookie = cookie;
  }

  @override
  Future<bool> checkSession() async {
    try {
      final res = await _dio.get<Map<String, dynamic>>(
        '/api/session',
        options: Options(validateStatus: (s) => s != null && s < 500),
      );
      if (res.statusCode == 200) return true;
      if (res.statusCode == 401) return false;
      throw ScannerV2ApiException(
        'Session check failed (${res.statusCode})',
        statusCode: res.statusCode,
      );
    } on DioException catch (e) {
      if (e.response?.statusCode == 401) return false;
      throw _wrap(e, 'Cannot reach scanner server');
    }
  }

  /// Returns true if the PIN was accepted. Does not log or echo the PIN.
  @override
  Future<bool> login(String pin) async {
    try {
      final res = await _dio.post<Map<String, dynamic>>(
        '/login',
        data: {'pin': pin},
        options: Options(
          contentType: 'application/json',
          validateStatus: (s) => s != null && s < 500,
        ),
      );
      if (res.statusCode == 200) {
        final extracted = extractSessionCookie(res.headers);
        if (extracted != null) {
          _sessionCookie = extracted;
          _onCookie?.call(extracted);
        }
        return true;
      }
      if (res.statusCode == 401) return false;
      throw ScannerV2ApiException(
        _errorMessage(res.data, 'Login failed'),
        statusCode: res.statusCode,
      );
    } on DioException catch (e) {
      if (e.response?.statusCode == 401) return false;
      throw _wrap(e, 'Cannot reach scanner server');
    }
  }

  @override
  Future<ScannerV2StatusResponse> status() async {
    try {
      final res = await _dio.get<Map<String, dynamic>>(
        '/api/status',
        options: Options(validateStatus: (s) => s != null && s < 500),
      );
      if (res.statusCode == 401) {
        throw ScannerV2AuthException();
      }
      if (res.statusCode != 200 || res.data == null) {
        throw ScannerV2ApiException(
          _errorMessage(res.data, 'Status request failed'),
          statusCode: res.statusCode,
        );
      }
      return ScannerV2StatusResponse.fromJson(res.data!);
    } on ScannerV2AuthException {
      rethrow;
    } on DioException catch (e) {
      if (e.response?.statusCode == 401) throw ScannerV2AuthException();
      throw _wrap(e, 'Cannot reach scanner server');
    }
  }

  @override
  Future<void> startScan() async {
    try {
      final res = await _dio.post<Map<String, dynamic>>(
        '/api/scan',
        options: Options(validateStatus: (s) => s != null && s < 500),
      );
      if (res.statusCode == 401) {
        throw ScannerV2AuthException();
      }
      if (res.statusCode == 409) {
        throw ScannerV2BusyException(
            _errorMessage(res.data, 'A scan is already running'));
      }
      if (res.statusCode != 200) {
        throw ScannerV2ApiException(
          _errorMessage(res.data, 'Could not start the scan'),
          statusCode: res.statusCode,
        );
      }
    } on ScannerV2AuthException {
      rethrow;
    } on ScannerV2BusyException {
      rethrow;
    } on DioException catch (e) {
      if (e.response?.statusCode == 401) throw ScannerV2AuthException();
      if (e.response?.statusCode == 409) {
        throw ScannerV2BusyException(
            _errorMessage(e.response?.data, 'A scan is already running'));
      }
      throw _wrap(e, 'Could not start the scan');
    }
  }

  @override
  Future<String?> morningRunJson(String runName) async {
    final name = runName.trim();
    if (!RegExp(r'^[A-Za-z0-9_-]+$').hasMatch(name)) return null;
    try {
      final res = await _dio.get<dynamic>(
        '/raw/run/$name/morning.json',
        options: Options(
          responseType: ResponseType.plain,
          validateStatus: (s) => s != null && s < 500,
        ),
      );
      if (res.statusCode == 401) throw ScannerV2AuthException();
      if (res.statusCode != 200 || res.data == null) return null;
      final data = res.data;
      if (data is String) return data;
      if (data is Map || data is List) return jsonEncode(data);
      return data.toString();
    } on ScannerV2AuthException {
      rethrow;
    } on DioException catch (e) {
      if (e.response?.statusCode == 401) throw ScannerV2AuthException();
      return null;
    }
  }

  @override
  Future<ScannerUiApiSettings> setGrokNewsCheck(bool enabled) async {
    try {
      final res = await _dio.post<Map<String, dynamic>>(
        '/api/settings',
        data: {'grok_news_check': enabled},
        options: Options(
          contentType: 'application/json',
          validateStatus: (s) => s != null && s < 500,
        ),
      );
      if (res.statusCode == 401) throw ScannerV2AuthException();
      if (res.statusCode != 200 || res.data == null) {
        throw ScannerV2ApiException(
          _errorMessage(res.data, 'Could not save settings'),
          statusCode: res.statusCode,
        );
      }
      return ScannerUiApiSettings.fromJson(res.data!);
    } on ScannerV2AuthException {
      rethrow;
    } on DioException catch (e) {
      if (e.response?.statusCode == 401) throw ScannerV2AuthException();
      throw _wrap(e, 'Could not save settings');
    }
  }

  static String? extractSessionCookie(Headers headers) {
    final raw = headers['set-cookie'];
    if (raw == null) return null;
    const prefix = '${ScannerUiConfig.cookieName}=';
    for (final line in raw) {
      // Do not split the header on commas; Expires values contain commas.
      final firstPair = line.split(';').first.trim();
      if (firstPair.startsWith(prefix)) return firstPair;
      final idx = line.indexOf(prefix);
      if (idx >= 0) {
        final prevOk = idx == 0 || line[idx - 1] == ' ' || line[idx - 1] == ',';
        if (prevOk) return line.substring(idx).split(';').first.trim();
      }
    }
    return null;
  }

  static String _errorMessage(dynamic data, String fallback) {
    if (data is Map && data['error'] != null) {
      return data['error'].toString();
    }
    return fallback;
  }

  static Exception _wrap(DioException e, String fallback) {
    if (e.response?.statusCode == 401) {
      return ScannerV2AuthException();
    }
    if (e.type == DioExceptionType.connectionTimeout ||
        e.type == DioExceptionType.receiveTimeout ||
        e.type == DioExceptionType.connectionError) {
      return ScannerV2ApiException(fallback);
    }
    return ScannerV2ApiException(e.message ?? fallback);
  }

  /// Visible for tests: 401 is auth, not an unreachable server.
  static Exception mapDioException(DioException e, String fallback) =>
      _wrap(e, fallback);
}
