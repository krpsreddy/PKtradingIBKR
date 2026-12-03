import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:shared_preferences/shared_preferences.dart';

import 'scanner_ui_config.dart';

class ScannerUiSettingsState {
  const ScannerUiSettingsState({
    required this.baseUrl,
    this.pin,
    this.sessionCookie,
    this.ready = false,
  });

  final String baseUrl;
  final String? pin;
  final String? sessionCookie;
  final bool ready;

  bool get hasSavedPin => pin != null && pin!.isNotEmpty;
  bool get isDefaultUrl => baseUrl == ScannerUiConfig.defaultBaseUrl;

  ScannerUiSettingsState copyWith({
    String? baseUrl,
    String? pin,
    String? sessionCookie,
    bool? ready,
    bool clearPin = false,
    bool clearCookie = false,
  }) =>
      ScannerUiSettingsState(
        baseUrl: baseUrl ?? this.baseUrl,
        pin: clearPin ? null : (pin ?? this.pin),
        sessionCookie:
            clearCookie ? null : (sessionCookie ?? this.sessionCookie),
        ready: ready ?? this.ready,
      );
}

class ScannerUiSettingsNotifier extends Notifier<ScannerUiSettingsState> {
  @override
  ScannerUiSettingsState build() {
    Future.microtask(_load);
    return const ScannerUiSettingsState(
      baseUrl: ScannerUiConfig.defaultBaseUrl,
      ready: false,
    );
  }

  Future<void> _load() async {
    final prefs = await SharedPreferences.getInstance();
    final stored = prefs.getString(ScannerUiConfig.prefBaseUrl);
    final normalized =
        stored == null ? null : ScannerUiConfig.normalizeBase(stored);
    state = ScannerUiSettingsState(
      baseUrl: normalized ?? ScannerUiConfig.defaultBaseUrl,
      pin: prefs.getString(ScannerUiConfig.prefPin),
      sessionCookie: prefs.getString(ScannerUiConfig.prefSessionCookie),
      ready: true,
    );
  }

  Future<String?> setBaseUrl(String input) async {
    final normalized = ScannerUiConfig.normalizeBase(input);
    if (normalized == null) {
      return 'Enter host or URL (e.g. 100.82.103.68 or http://100.82.103.68:8765)';
    }
    final prefs = await SharedPreferences.getInstance();
    if (normalized == ScannerUiConfig.defaultBaseUrl) {
      await prefs.remove(ScannerUiConfig.prefBaseUrl);
    } else {
      await prefs.setString(ScannerUiConfig.prefBaseUrl, normalized);
    }
    // New host needs a new session.
    await prefs.remove(ScannerUiConfig.prefSessionCookie);
    state = state.copyWith(baseUrl: normalized, clearCookie: true, ready: true);
    return null;
  }

  Future<void> resetBaseUrl() async {
    final prefs = await SharedPreferences.getInstance();
    await prefs.remove(ScannerUiConfig.prefBaseUrl);
    await prefs.remove(ScannerUiConfig.prefSessionCookie);
    state = state.copyWith(
      baseUrl: ScannerUiConfig.defaultBaseUrl,
      clearCookie: true,
      ready: true,
    );
  }

  Future<void> savePin(String pin) async {
    final trimmed = pin.trim();
    final prefs = await SharedPreferences.getInstance();
    if (trimmed.isEmpty) {
      await prefs.remove(ScannerUiConfig.prefPin);
      state = state.copyWith(clearPin: true);
      return;
    }
    await prefs.setString(ScannerUiConfig.prefPin, trimmed);
    state = state.copyWith(pin: trimmed);
  }

  Future<void> clearPin() async {
    final prefs = await SharedPreferences.getInstance();
    await prefs.remove(ScannerUiConfig.prefPin);
    await prefs.remove(ScannerUiConfig.prefSessionCookie);
    state = state.copyWith(clearPin: true, clearCookie: true);
  }

  Future<void> saveSessionCookie(String cookie) async {
    if (cookie == state.sessionCookie) return;
    final prefs = await SharedPreferences.getInstance();
    await prefs.setString(ScannerUiConfig.prefSessionCookie, cookie);
    state = state.copyWith(sessionCookie: cookie);
  }

  Future<void> clearSessionCookie() async {
    final prefs = await SharedPreferences.getInstance();
    await prefs.remove(ScannerUiConfig.prefSessionCookie);
    state = state.copyWith(clearCookie: true);
  }
}

final scannerUiSettingsProvider =
    NotifierProvider<ScannerUiSettingsNotifier, ScannerUiSettingsState>(
  ScannerUiSettingsNotifier.new,
);
