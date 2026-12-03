import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:shared_preferences/shared_preferences.dart';

import '../../services/api/dio_client.dart';
import 'app_config.dart';
import 'backend_endpoint_resolver.dart';
import 'backend_link_mode.dart';

const _prefLinkMode = 'pk_backend_link_mode';
const _prefRemoteLegacy = 'pk_backend_use_remote';
const _prefManualApiBase = 'pk_backend_manual_api_base';

class BackendConfigState {
  const BackendConfigState({
    required this.linkMode,
    required this.apiBase,
    this.ready = true,
    this.switching = false,
    this.lastError,
  });

  final BackendLinkMode linkMode;
  final String apiBase;
  final bool ready;
  final bool switching;
  final String? lastError;

  String get modeLabel => linkMode.label;

  String get addressLabel => AppConfig.hostPortLabel(apiBase);

  BackendConfigState copyWith({
    BackendLinkMode? linkMode,
    String? apiBase,
    bool? ready,
    bool? switching,
    String? lastError,
    bool clearError = false,
  }) =>
      BackendConfigState(
        linkMode: linkMode ?? this.linkMode,
        apiBase: apiBase ?? this.apiBase,
        ready: ready ?? this.ready,
        switching: switching ?? this.switching,
        lastError: clearError ? null : (lastError ?? this.lastError),
      );
}

class BackendConfigNotifier extends Notifier<BackendConfigState> {
  @override
  BackendConfigState build() {
    Future.microtask(_loadFromPrefs);
    return BackendConfigState(
      linkMode: BackendLinkMode.localMac,
      apiBase: AppConfig.defaultLocalBase,
      ready: false,
    );
  }

  Future<void> _loadFromPrefs() async {
    final prefs = await SharedPreferences.getInstance();
    final legacyRemote = prefs.getBool(_prefRemoteLegacy);
    final mode = BackendLinkModeX.fromPref(
      prefs.getString(_prefLinkMode),
      legacyUseRemote: legacyRemote,
    );
    String? manualBase;
    if (mode == BackendLinkMode.manual) {
      manualBase = prefs.getString(_prefManualApiBase);
    }
    final fallback = ResolveResult(
      apiBase: AppConfig.apiBaseForLink(mode, manualBase: manualBase),
      linkMode: mode,
    );
    const delays = [
      Duration.zero,
      Duration(milliseconds: 400),
      Duration(milliseconds: 900),
      Duration(milliseconds: 1800),
    ];
    for (final wait in delays) {
      if (wait > Duration.zero) await Future<void>.delayed(wait);
      final resolved = await resolveReachableEndpoint(
          linkMode: mode, manualApiBase: manualBase);
      if (resolved != null) {
        _applyResolved(resolved);
        return;
      }
    }
    _applyResolved(fallback);
  }

  Future<({String? error, String? info})> trySetLinkMode(
      BackendLinkMode mode) async {
    if (state.switching) {
      return (error: 'Switch already in progress', info: null);
    }
    if (mode == BackendLinkMode.localMac) {
      return trySetManualHost(AppConfig.localMacLanApiBase);
    }
    return (error: null, info: null);
  }

  Future<({String? error, String? info})> trySetManualHost(
      String hostOrUrl) async {
    if (state.switching) {
      return (error: 'Switch already in progress', info: null);
    }

    final normalized = AppConfig.normalizeManualBase(hostOrUrl);
    if (normalized == null) {
      return (
        error: 'Enter host or IP (e.g. 100.82.103.68 or 100.82.103.68:8180)',
        info: null
      );
    }

    state = state.copyWith(switching: true, clearError: true);
    try {
      final isLocalMac = AppConfig.isLocalMacLanBase(normalized);
      final mode =
          isLocalMac ? BackendLinkMode.localMac : BackendLinkMode.manual;

      final resolved = await resolveReachableEndpoint(
        linkMode: mode,
        manualApiBase: normalized,
      );
      if (resolved == null) {
        state = state.copyWith(
            switching: false, lastError: 'Cannot reach $normalized');
        return (
          error:
              'Cannot reach backend at ${AppConfig.hostPortLabel(normalized)}',
          info: null
        );
      }

      final prefs = await SharedPreferences.getInstance();
      await prefs.setString(_prefLinkMode, mode.prefValue);
      if (mode == BackendLinkMode.manual) {
        await prefs.setString(_prefManualApiBase, normalized);
      } else {
        await prefs.remove(_prefManualApiBase);
      }
      await prefs.remove(_prefRemoteLegacy);
      _applyResolved(resolved);
      state = state.copyWith(switching: false, clearError: true);
      return (
        error: null,
        info: 'Connected to ${AppConfig.hostPortLabel(normalized)}'
      );
    } finally {
      if (state.switching) {
        state = state.copyWith(switching: false);
      }
    }
  }

  void _applyResolved(ResolveResult r) {
    state = BackendConfigState(
      linkMode: r.linkMode,
      apiBase: r.apiBase,
      ready: true,
      switching: false,
      lastError: state.lastError,
    );
    ref.invalidate(dioProvider);
  }
}

final backendConfigProvider =
    NotifierProvider<BackendConfigNotifier, BackendConfigState>(
  BackendConfigNotifier.new,
);
