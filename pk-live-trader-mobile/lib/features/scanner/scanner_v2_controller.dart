import 'dart:async';

import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:shared_preferences/shared_preferences.dart';

import '../../core/config/app_config.dart';
import '../../core/config/scanner_ui_config.dart';
import '../../core/config/scanner_ui_settings.dart';
import '../../models/scanner_v2_models.dart';
import '../../services/api/quotes_api.dart';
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
    this.usingMorningQualified = false,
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

  /// True when the Qualified rows on screen are the morning plan, because
  /// the latest run is an intraday scan that cannot qualify.
  final bool usingMorningQualified;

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
    bool? usingMorningQualified,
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
        usingMorningQualified:
            usingMorningQualified ?? this.usingMorningQualified,
      );
}

class ScannerV2Controller extends Notifier<ScannerV2ViewState> {
  ScannerV2Client? _api;
  String? _apiBase;
  String? _apiCookie;
  Timer? _poll;
  Timer? _quotePoll;
  bool _busy = false;
  bool _refreshing = false;
  bool _disposed = false;
  ScannerV2StatusResponse? _serverStatus;
  List<ScannerV2Row>? _morningQualified;
  Map<String, double>? _livePrices;
  DateTime? _livePricesAt;
  DateTime? _serverStatusAt;
  String? _morningDay;
  String? _morningRun;
  String? _morningFetchKey;
  DateTime? _morningFetchAt;
  static const Duration _morningRetryAfter = Duration(minutes: 5);

  @override
  ScannerV2ViewState build() {
    ref.onDispose(() {
      _disposed = true;
      _poll?.cancel();
      _poll = null;
      _quotePoll?.cancel();
      _quotePoll = null;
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
      _serverStatus = data;
      _serverStatusAt = DateTime.now();
      final prev = state.status;
      final shown = await _overlayReady(data, Duration.zero);
      if (_disposed) return;
      // Same prices and rows: keep the existing list instance so a clock or
      // elapsed tick does not rebuild the table.
      final ScannerV2StatusResponse next = prev != null && _rowSig(prev) == _rowSig(shown)
          ? shown.copyWith(rows: prev.rows)
          : shown;
      final clockOnly = prev != null &&
          scannerStatusSameResults(prev, next) &&
          scannerStatusSameProgress(prev, next) &&
          !state.connecting &&
          !state.offline;
      if (clockOnly) {
        if (data.runner.isRunning) {
          _startPoll();
        } else {
          _stopPoll();
        }
        return;
      }
      if (!identical(next, prev) || state.connecting || state.offline) {
        state = state.copyWith(
          status: identical(next, prev) ? prev : next,
          authorized: true,
          pinRequired: false,
          offline: false,
          connecting: false,
          usingMorningQualified: _showingMorningPlan(data, next),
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
      _stopQuotePoll();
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

  String _rowSig(ScannerV2StatusResponse s) => s.rows
      .map((r) =>
          '${r.symbol}:${r.section}:${r.field('live')}:${r.field('price_status')}')
      .join('|');

  bool _sameReadyView(ScannerV2StatusResponse a, ScannerV2StatusResponse b) {
    if (!scannerStatusSameResults(a, b) || !scannerStatusSameProgress(a, b)) {
      return false;
    }
    return _rowSig(a) == _rowSig(b);
  }

  bool _showingMorningPlan(
    ScannerV2StatusResponse server,
    ScannerV2StatusResponse shown,
  ) {
    if (!scannerLatestIsIntraday(server.latest.meta)) return false;
    return shown.rows.any((row) => row.section == 'QUALIFIED');
  }

  /// Lay fresh quotes on the morning Qualified plan during the regular
  /// session. Outside that window (by the scanner UI's live market phase and
  /// clock) the server rows are left unchanged.
  Future<ScannerV2StatusResponse> _overlayReady(
    ScannerV2StatusResponse data,
    Duration sinceFetch,
  ) async {
    final todayEt = scannerEtDate(data.market.nowEt);
    if (!scannerStillRegular(data.market, sinceFetch) || todayEt == null) {
      _stopQuotePoll();
      return data;
    }
    _startQuotePoll();
    try {
      final morning = await _morningQualifiedRows(data, todayEt);
      if (_disposed) return data;
      if (morning.isEmpty) return data;
      final prices = await _freshLivePrices(morning);
      if (_disposed) return data;
      return applyMorningQualifiedOverlay(
        data,
        morningQualified: morning,
        regularSession: true,
        livePrices: prices,
      );
    } on ScannerV2AuthException {
      rethrow;
    } catch (_) {
      return data;
    }
  }

  /// The morning Qualified plan for [todayEt] (ET date from the scanner UI).
  /// A non-intraday latest run dated today is used as is. After an intraday
  /// run, the plan comes from today's morning run picked by
  /// [selectMorningRun] (pre-open preferred): memory, then phone storage,
  /// then GET `/raw/run/RUN/morning.json`. Every source is date-checked;
  /// anything stale or unreadable gives an empty plan (no READY).
  Future<List<ScannerV2Row>> _morningQualifiedRows(
    ScannerV2StatusResponse data,
    String todayEt,
  ) async {
    if (!scannerLatestIsIntraday(data.latest.meta)) {
      final latestDay = scannerEtDate(data.latest.meta['scan_time_et']?.toString());
      if (latestDay != todayEt) return const [];
      final rows = [
        for (final row in data.rows)
          if (row.section == 'QUALIFIED') row,
      ];
      if (rows.isNotEmpty) {
        final run = data.latest.meta['run_name']?.toString();
        _rememberMorning(rows, todayEt, run);
        unawaited(_saveMorning(rows, todayEt, run));
      }
      return rows;
    }
    final run = selectMorningRun(data.pastRuns, todayEt);
    if (run == null) return const [];
    final cached = _morningQualified;
    if (cached != null &&
        cached.isNotEmpty &&
        _morningDay == todayEt &&
        _morningRun == run.runName) {
      return cached;
    }
    final saved = await _loadMorning(todayEt, run.runName);
    if (saved.isNotEmpty) {
      _rememberMorning(saved, todayEt, run.runName);
      return saved;
    }
    final key = '$todayEt/${run.runName}';
    final lastTry = _morningFetchAt;
    if (_morningFetchKey == key &&
        lastTry != null &&
        DateTime.now().difference(lastTry) < _morningRetryAfter) {
      return const [];
    }
    _morningFetchKey = key;
    _morningFetchAt = DateTime.now();
    final body = await _client().morningRunJson(run.runName);
    if (body == null || body.trim().isEmpty) return const [];
    final parsed = parseMorningRunQualifiedRows(
      body,
      todayEt: todayEt,
      expectedRun: run.runName,
    );
    if (parsed.isEmpty) return const [];
    _rememberMorning(parsed, todayEt, run.runName);
    unawaited(_saveMorning(parsed, todayEt, run.runName));
    return parsed;
  }

  void _rememberMorning(List<ScannerV2Row> rows, String dayEt, String? run) {
    _morningQualified = rows;
    _morningDay = dayEt;
    _morningRun = run;
  }

  Future<Map<String, double>> _freshLivePrices(List<ScannerV2Row> rows) async {
    final now = DateTime.now();
    final cached = _livePrices;
    final at = _livePricesAt;
    if (cached != null &&
        at != null &&
        now.difference(at) < AppConfig.intradayRefreshInterval) {
      return cached;
    }
    final symbols = [
      for (final row in rows)
        if (row.symbol.trim().isNotEmpty) row.symbol.trim().toUpperCase(),
    ];
    final api = ref.read(quotesApiProvider);
    final out = <String, double>{};
    try {
      for (var i = 0; i < symbols.length; i += 32) {
        final end = i + 32 > symbols.length ? symbols.length : i + 32;
        final batch = await api.fetch(symbols.sublist(i, end));
        out.addAll(scannerFreshQuotePrices(batch));
      }
    } catch (_) {
      // No fresh quotes: nothing is marked LIVE (fail closed).
      return const {};
    }
    _livePrices = out;
    _livePricesAt = now;
    return out;
  }

  Future<void> _saveMorning(
    List<ScannerV2Row> rows,
    String dayEt,
    String? run,
  ) async {
    try {
      final prefs = await SharedPreferences.getInstance();
      await prefs.setString(
        ScannerUiConfig.prefMorningQualified,
        encodeSavedMorningPlan(rows, dayEt: dayEt, runName: run),
      );
    } catch (_) {}
  }

  Future<List<ScannerV2Row>> _loadMorning(String todayEt, String run) async {
    try {
      final prefs = await SharedPreferences.getInstance();
      return decodeSavedMorningPlan(
        prefs.getString(ScannerUiConfig.prefMorningQualified),
        todayEt: todayEt,
        expectedRun: run,
      );
    } catch (_) {
      return const [];
    }
  }

  void _startQuotePoll() {
    if (_quotePoll != null) return;
    _quotePoll = Timer.periodic(AppConfig.intradayRefreshInterval, (_) {
      unawaited(_refreshLiveQuotes());
    });
  }

  void _stopQuotePoll() {
    _quotePoll?.cancel();
    _quotePoll = null;
  }

  Future<void> _refreshLiveQuotes() async {
    if (_disposed || _refreshing) return;
    final server = _serverStatus;
    final fetchedAt = _serverStatusAt;
    if (server == null || fetchedAt == null) return;
    final since = DateTime.now().difference(fetchedAt);
    if (!scannerStillRegular(server.market, since)) {
      // The session ended since the last status read: drop the live overlay
      // and re-read the status so the phase is current.
      _stopQuotePoll();
      state = state.copyWith(status: server, usingMorningQualified: false);
      unawaited(refresh());
      return;
    }
    _livePricesAt = null;
    final shown = await _overlayReady(server, since);
    if (_disposed || _refreshing) return;
    final prev = state.status;
    if (prev != null && _sameReadyView(prev, shown)) return;
    state = state.copyWith(
      status: shown,
      usingMorningQualified: _showingMorningPlan(server, shown),
    );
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
