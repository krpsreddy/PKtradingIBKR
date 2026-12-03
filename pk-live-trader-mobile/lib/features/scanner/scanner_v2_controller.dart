import 'dart:async';

import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../core/config/scanner_ui_config.dart';
import '../../core/config/scanner_ui_settings.dart';
import '../../models/scanner_v2_models.dart';
import '../../services/api/scanner_v2_api.dart';

final scannerV2ClientFactoryProvider = Provider<ScannerV2ClientFactory>((ref) {
  return createScannerV2Client;
});

enum ScannerDotKind { gray, green, yellow, red }

class ScannerV2ViewState {
  const ScannerV2ViewState({
    this.settingsReady = false,
    this.connecting = false,
    this.authorized = false,
    this.pinRequired = false,
    this.offline = false,
    this.status,
    this.error,
    this.symbolQuery = '',
    this.category = '',
    this.startingScan = false,
    this.savingGrok = false,
  });

  final bool settingsReady;
  final bool connecting;
  final bool authorized;
  final bool pinRequired;
  final bool offline;
  final ScannerV2StatusResponse? status;
  final String? error;
  final String symbolQuery;
  final String category;
  final bool startingScan;
  final bool savingGrok;

  ScannerRunnerStatus? get runner => status?.runner;
  bool get isRunning => runner?.isRunning == true;
  bool get scanButtonEnabled =>
      authorized && !isRunning && !startingScan && !connecting;

  String get statusLabel {
    if (!settingsReady || connecting) return 'Connecting';
    if (offline) return 'Offline';
    if (pinRequired || !authorized) return 'PIN required';
    return runner?.statusLabel ?? 'Ready';
  }

  ScannerDotKind get dotKind {
    if (offline) return ScannerDotKind.red;
    if (!authorized || pinRequired) return ScannerDotKind.gray;
    if (isRunning) return ScannerDotKind.yellow;
    if (runner?.isFailed == true) return ScannerDotKind.red;
    if (status != null && !status!.latest.available) return ScannerDotKind.red;
    if (authorized) return ScannerDotKind.green;
    return ScannerDotKind.gray;
  }

  String get dotLabel {
    if (offline) return 'Offline';
    if (!authorized || pinRequired) return 'PIN required';
    if (isRunning) return 'Running';
    if (runner?.isFailed == true) return 'Failed';
    if (status != null && !status!.latest.available) return 'Unavailable';
    if (authorized) return 'Ready';
    return 'PIN required';
  }

  List<ScannerV2Row> get visibleRows {
    final rows = status?.rows ?? const <ScannerV2Row>[];
    return filterScannerRows(rows,
        symbolQuery: symbolQuery, category: category);
  }

  ScannerV2ViewState copyWith({
    bool? settingsReady,
    bool? connecting,
    bool? authorized,
    bool? pinRequired,
    bool? offline,
    ScannerV2StatusResponse? status,
    String? error,
    String? symbolQuery,
    String? category,
    bool? startingScan,
    bool? savingGrok,
    bool clearError = false,
    bool clearStatus = false,
  }) =>
      ScannerV2ViewState(
        settingsReady: settingsReady ?? this.settingsReady,
        connecting: connecting ?? this.connecting,
        authorized: authorized ?? this.authorized,
        pinRequired: pinRequired ?? this.pinRequired,
        offline: offline ?? this.offline,
        status: clearStatus ? null : (status ?? this.status),
        error: clearError ? null : (error ?? this.error),
        symbolQuery: symbolQuery ?? this.symbolQuery,
        category: category ?? this.category,
        startingScan: startingScan ?? this.startingScan,
        savingGrok: savingGrok ?? this.savingGrok,
      );
}

class ScannerV2Controller extends Notifier<ScannerV2ViewState> {
  ScannerV2Client? _api;
  String? _apiBase;
  String? _apiCookie;
  Timer? _poll;
  bool _busy = false;
  bool _refreshing = false;

  @override
  ScannerV2ViewState build() {
    ref.onDispose(() {
      _poll?.cancel();
      _poll = null;
    });
    ref.listen<ScannerUiSettingsState>(scannerUiSettingsProvider, (prev, next) {
      if (!next.ready) return;
      if (prev == null || !prev.ready || prev.baseUrl != next.baseUrl) {
        Future.microtask(() => _connect());
        return;
      }
      if (prev.sessionCookie == next.sessionCookie) return;
      // A refreshed Set-Cookie is not a new session: only update the client.
      // Reconnect when the cookie is cleared (expired session / sign-out).
      if (next.sessionCookie == null || next.sessionCookie!.isEmpty) {
        Future.microtask(() => _connect());
      } else {
        _apiCookie = next.sessionCookie;
        final api = _api;
        if (api is ScannerV2Api) {
          api.updateSessionCookie(next.sessionCookie);
        }
      }
    });
    final settings = ref.read(scannerUiSettingsProvider);
    if (settings.ready) {
      Future.microtask(() => _connect());
    }
    return ScannerV2ViewState(settingsReady: settings.ready);
  }

  ScannerV2Client _client() {
    final settings = ref.read(scannerUiSettingsProvider);
    if (_api == null ||
        _apiBase != settings.baseUrl ||
        _apiCookie != settings.sessionCookie) {
      _apiBase = settings.baseUrl;
      _apiCookie = settings.sessionCookie;
      _api = ref.read(scannerV2ClientFactoryProvider)(
        baseUrl: settings.baseUrl,
        sessionCookie: settings.sessionCookie,
        onCookie: (cookie) {
          _apiCookie = cookie;
          ref
              .read(scannerUiSettingsProvider.notifier)
              .saveSessionCookie(cookie);
        },
        onUnauthorized: () {},
      );
    }
    return _api!;
  }

  Future<void> _connect() async {
    final settings = ref.read(scannerUiSettingsProvider);
    if (!settings.ready || _busy) {
      if (settings.ready) {
        state = state.copyWith(settingsReady: true);
      }
      return;
    }
    _busy = true;
    final keepData = state.status != null;
    // Don't flash a loader or drop results on a background reconnect.
    if (keepData && state.authorized) {
      state = state.copyWith(
        settingsReady: true,
        offline: false,
        clearError: true,
      );
    } else {
      state = state.copyWith(
        settingsReady: true,
        connecting: true,
        offline: false,
        clearError: true,
      );
    }
    try {
      final api = _client();
      var ok = await api.checkSession();
      if (!ok && settings.hasSavedPin) {
        ok = await api.login(settings.pin!);
      }
      if (!ok) {
        _stopPoll();
        state = state.copyWith(
          connecting: false,
          authorized: false,
          pinRequired: true,
          offline: false,
        );
        return;
      }
      state = state.copyWith(
        connecting: false,
        authorized: true,
        pinRequired: false,
        offline: false,
      );
      await refresh();
    } on ScannerV2AuthException {
      _stopPoll();
      state = state.copyWith(
        connecting: false,
        authorized: false,
        pinRequired: true,
        offline: false,
      );
    } on ScannerV2ApiException catch (e) {
      _stopPoll();
      state = state.copyWith(
        connecting: false,
        authorized: keepData ? state.authorized : false,
        pinRequired: false,
        offline: !keepData,
        error: e.message,
      );
    } catch (e) {
      _stopPoll();
      state = state.copyWith(
        connecting: false,
        authorized: keepData ? state.authorized : false,
        offline: !keepData,
        error: e.toString(),
      );
    } finally {
      _busy = false;
    }
  }

  Future<void> submitPin(String pin) async {
    final trimmed = pin.trim();
    if (trimmed.isEmpty) {
      state = state.copyWith(error: 'Enter the PIN');
      return;
    }
    state = state.copyWith(connecting: true, clearError: true, offline: false);
    try {
      await ref.read(scannerUiSettingsProvider.notifier).savePin(trimmed);
      final ok = await _client().login(trimmed);
      if (!ok) {
        state = state.copyWith(
          connecting: false,
          authorized: false,
          pinRequired: true,
          error: 'Wrong PIN',
        );
        return;
      }
      state = state.copyWith(
        connecting: false,
        authorized: true,
        pinRequired: false,
        offline: false,
        clearError: true,
      );
      await refresh();
    } on ScannerV2ApiException catch (e) {
      state = state.copyWith(
        connecting: false,
        offline: true,
        error: e.message,
      );
    } catch (e) {
      state = state.copyWith(
        connecting: false,
        offline: true,
        error: e.toString(),
      );
    }
  }

  Future<void> reconnect() async {
    await _connect();
  }

  Future<void> refresh() async {
    if (!state.authorized && !state.connecting) return;
    if (_refreshing) return;
    _refreshing = true;
    try {
      final data = await _client().status();
      final prev = state.status;
      final ScannerV2StatusResponse next;
      if (prev != null &&
          scannerStatusSameResults(prev, data) &&
          scannerStatusSameProgress(prev, data)) {
        // Clock-only changes (market.now_et, grok age): keep current widgets.
        next = prev;
      } else if (prev != null && scannerStatusSameResults(prev, data)) {
        // Runner elapsed / label changed; reuse the row list so the table
        // does not rebuild from scratch.
        next = data.copyWith(rows: prev.rows);
      } else {
        next = data;
      }
      if (!identical(next, prev) || state.connecting || state.offline) {
        state = state.copyWith(
          status: identical(next, prev) ? prev : next,
          authorized: true,
          pinRequired: false,
          offline: false,
          connecting: false,
          clearError: data.runner.isFailed ? false : true,
          error:
              data.runner.isFailed ? (data.runner.error ?? state.error) : null,
        );
      }
      if (data.runner.isRunning) {
        _startPoll();
      } else {
        _stopPoll();
      }
    } on ScannerV2AuthException {
      _stopPoll();
      state = state.copyWith(
        authorized: false,
        pinRequired: true,
        connecting: false,
        offline: false,
      );
      await ref.read(scannerUiSettingsProvider.notifier).clearSessionCookie();
    } on ScannerV2ApiException catch (e) {
      // Keep prior results; don't replace them with a full-screen error.
      state = state.copyWith(
        error: e.message,
        offline: state.status == null,
        connecting: false,
      );
    } catch (e) {
      state = state.copyWith(
        error: e.toString(),
        offline: state.status == null,
        connecting: false,
      );
    } finally {
      _refreshing = false;
    }
  }

  Future<void> startScan() async {
    if (!state.scanButtonEnabled) return;
    state = state.copyWith(startingScan: true, clearError: true);
    try {
      await _client().startScan();
    } on ScannerV2BusyException catch (e) {
      state = state.copyWith(error: e.message, startingScan: false);
    } on ScannerV2AuthException {
      await ref.read(scannerUiSettingsProvider.notifier).clearSessionCookie();
      state = state.copyWith(
        authorized: false,
        pinRequired: true,
        startingScan: false,
      );
      return;
    } on ScannerV2ApiException catch (e) {
      state = state.copyWith(error: e.message, startingScan: false);
      return;
    } catch (e) {
      state = state.copyWith(error: e.toString(), startingScan: false);
      return;
    }
    state = state.copyWith(startingScan: false);
    await refresh();
  }

  Future<void> setGrokNewsCheck(bool enabled) async {
    if (!state.authorized || state.savingGrok) return;
    state = state.copyWith(savingGrok: true, clearError: true);
    try {
      await _client().setGrokNewsCheck(enabled);
      state = state.copyWith(savingGrok: false);
      await refresh();
    } on ScannerV2AuthException {
      await ref.read(scannerUiSettingsProvider.notifier).clearSessionCookie();
      state = state.copyWith(
        authorized: false,
        pinRequired: true,
        savingGrok: false,
      );
    } on ScannerV2ApiException catch (e) {
      state = state.copyWith(error: e.message, savingGrok: false);
    } catch (e) {
      state = state.copyWith(error: e.toString(), savingGrok: false);
    }
  }

  void setSymbolQuery(String value) {
    state = state.copyWith(symbolQuery: value);
  }

  void setCategory(String value) {
    state = state.copyWith(category: value);
  }

  void _startPoll() {
    if (_poll != null) return;
    _poll = Timer.periodic(ScannerUiConfig.pollInterval, (_) {
      refresh();
    });
  }

  void _stopPoll() {
    _poll?.cancel();
    _poll = null;
  }
}

final scannerV2ControllerProvider =
    NotifierProvider<ScannerV2Controller, ScannerV2ViewState>(
  ScannerV2Controller.new,
);
