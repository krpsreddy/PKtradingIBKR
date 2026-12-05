import 'dart:convert';

import 'package:dio/dio.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:shared_preferences/shared_preferences.dart';

import 'package:pk_live_trader_mobile/core/config/scanner_ui_config.dart';
import 'package:pk_live_trader_mobile/core/config/scanner_ui_settings.dart';
import 'package:pk_live_trader_mobile/features/scanner/scanner_v2_controller.dart';
import 'package:pk_live_trader_mobile/models/quote.dart';
import 'package:pk_live_trader_mobile/models/scanner_v2_models.dart';
import 'package:pk_live_trader_mobile/services/api/quotes_api.dart';
import 'package:pk_live_trader_mobile/services/api/scanner_v2_api.dart';

ScannerV2StatusResponse _status({
  String state = 'completed',
  num? elapsed = 10,
  String nowEt = 'now-1',
  String runName = 'run-a',
}) {
  return ScannerV2StatusResponse(
    runner: ScannerRunnerStatus(
      state: state,
      statusLabel: state == 'running' ? 'Running' : 'Completed',
      elapsedS: elapsed,
    ),
    market: ScannerMarketInfo(nowEt: nowEt, phase: 'after_close'),
    latest: ScannerLatest(
      exists: true,
      available: true,
      meta: {'run_name': runName, 'scan_time_et': 't'},
      counts: const ScannerCounts(qualified: 1),
    ),
    rows: const [ScannerV2Row({'symbol': 'FISV', 'score': 73.7})],
    pastRuns: const [],
    scorePartLabels: const {},
  );
}

class _FakeSettings extends ScannerUiSettingsNotifier {
  _FakeSettings(this._initial);
  final ScannerUiSettingsState _initial;
  @override
  ScannerUiSettingsState build() => _initial;
}

class _FakeClient implements ScannerV2Client {
  _FakeClient({
    this.sessionOk = true,
    this.statusError,
    this.responses,
    this.morningBodies = const {},
  });

  bool sessionOk;
  Object? statusError;
  List<ScannerV2StatusResponse>? responses;
  int checkSessionCalls = 0;
  int statusCalls = 0;
  Map<String, String> morningBodies;
  final List<String> morningRequests = [];

  @override
  Future<bool> checkSession() async {
    checkSessionCalls++;
    return sessionOk;
  }

  @override
  Future<bool> login(String pin) async => sessionOk;

  @override
  Future<ScannerV2StatusResponse> status() async {
    statusCalls++;
    final err = statusError;
    if (err != null) throw err;
    final list = responses;
    if (list == null || list.isEmpty) return _status();
    return list[(statusCalls - 1).clamp(0, list.length - 1)];
  }

  @override
  Future<void> startScan() async {}

  @override
  Future<ScannerUiApiSettings> setGrokNewsCheck(bool enabled) async {
    return const ScannerUiApiSettings();
  }

  @override
  Future<String?> morningRunJson(String runName) async {
    morningRequests.add(runName);
    return morningBodies[runName];
  }
}

class _FakeQuotes extends QuotesApi {
  _FakeQuotes(this.quotes) : super(Dio());

  final Map<String, Map<String, dynamic>> quotes;
  int calls = 0;

  @override
  Future<QuoteBatch> fetch(List<String> symbols) async {
    calls++;
    return {
      for (final s in symbols)
        if (quotes[s] != null) s: SymbolQuote.fromJson(quotes[s]!),
    };
  }
}

void main() {
  TestWidgetsFlutterBinding.ensureInitialized();

  late _FakeClient client;
  late ProviderContainer container;

  Future<void> flush() async {
    await Future<void>.delayed(Duration.zero);
    await Future<void>.delayed(Duration.zero);
  }

  Future<void> settle() async {
    for (var i = 0; i < 40; i++) {
      await Future<void>.delayed(Duration.zero);
    }
  }

  ProviderContainer makeContainer(
    _FakeClient fake, {
    String? cookie,
    Map<String, Object> prefs = const {},
    QuotesApi? quotes,
  }) {
    SharedPreferences.setMockInitialValues(prefs);
    client = fake;
    return ProviderContainer(
      overrides: [
        scannerUiSettingsProvider.overrideWith(
          () => _FakeSettings(
            ScannerUiSettingsState(
              baseUrl: ScannerUiConfig.defaultBaseUrl,
              sessionCookie: cookie ?? 'web_ui_session=abc',
              ready: true,
            ),
          ),
        ),
        scannerV2ClientFactoryProvider.overrideWithValue(
          ({
            required String baseUrl,
            String? sessionCookie,
            void Function(String cookie)? onCookie,
            void Function()? onUnauthorized,
          }) =>
              client,
        ),
        if (quotes != null) quotesApiProvider.overrideWithValue(quotes),
      ],
    );
  }

  tearDown(() {
    container.dispose();
  });

  test('expired session (401) prompts for PIN, not cannot-reach', () async {
    container = makeContainer(
      _FakeClient(sessionOk: true, statusError: ScannerV2AuthException()),
    );
    container.read(scannerV2ControllerProvider);
    await flush();
    // First connect may use checkSession ok then status 401.
    final view = container.read(scannerV2ControllerProvider);
    expect(view.pinRequired, isTrue);
    expect(view.authorized, isFalse);
    expect(view.offline, isFalse);
    expect(view.error, isNot(contains('Cannot reach')));
  });

  test('checkSession false without a reachable error asks for PIN', () async {
    container = makeContainer(_FakeClient(sessionOk: false));
    container.read(scannerV2ControllerProvider);
    await flush();
    final view = container.read(scannerV2ControllerProvider);
    expect(view.pinRequired, isTrue);
    expect(view.offline, isFalse);
    expect(view.authorized, isFalse);
  });

  test('background polls reuse rows when only elapsed and clock change', () async {
    final first = _status(state: 'running', elapsed: 5, nowEt: 't1');
    final second = _status(state: 'running', elapsed: 8, nowEt: 't2');
    container = makeContainer(
      _FakeClient(responses: [first, second]),
    );
    container.read(scannerV2ControllerProvider);
    await flush();
    final rows1 = container.read(scannerV2ControllerProvider).status!.rows;
    expect(container.read(scannerV2ControllerProvider).status!.runner.elapsedS, 5);
    await container.read(scannerV2ControllerProvider.notifier).refresh();
    final after = container.read(scannerV2ControllerProvider);
    expect(after.status!.runner.elapsedS, 8);
    expect(identical(after.status!.rows, rows1), isTrue);
    expect(after.connecting, isFalse);
    expect(after.authorized, isTrue);
  });

  test('a new Set-Cookie does not trigger another session check', () async {
    container = makeContainer(_FakeClient(), cookie: 'web_ui_session=abc');
    container.read(scannerV2ControllerProvider);
    await flush();
    final checks = client.checkSessionCalls;
    await container
        .read(scannerUiSettingsProvider.notifier)
        .saveSessionCookie('web_ui_session=new-value');
    await flush();
    expect(client.checkSessionCalls, checks);
  });

  group('READY overlay in the controller', () {
    const today = '2026-12-03';

    Map<String, dynamic> morningRow(String symbol) => {
          'symbol': symbol,
          'section': 'QUALIFIED',
          'score': 61,
          'price_close': 120,
          'entry': 126,
          'stop': 122,
          't1': 140,
          'rr1': 3,
          'price_status': 'PREVIOUS CLOSE',
          'chasing': false,
          'crosses_hold': false,
          'earnings_status': 'KNOWN',
        };

    String morningJson(String run, String scan) => jsonEncode({
          'run_name': run,
          'scan_time_et': scan,
          'intraday': false,
          'success': true,
          'watchlist': {
            'qualified': [morningRow('WMT')],
          },
          'by_symbol': {'WMT': morningRow('WMT')},
        });

    ScannerV2StatusResponse intradayStatus({
      ScannerMarketInfo market = const ScannerMarketInfo(
        nowEt: '$today 15:30:00 ET',
        phase: 'regular',
        intradayWillBeUsed: true,
      ),
    }) {
      return ScannerV2StatusResponse(
        runner: const ScannerRunnerStatus(
          state: 'completed',
          statusLabel: 'Completed',
        ),
        market: market,
        latest: const ScannerLatest(
          exists: true,
          available: true,
          meta: {
            'run_name': '20261203_1527_intraday',
            'scan_time_et': '$today 15:27 ET',
            'intraday': true,
            'regime': 'sideways',
          },
          counts: ScannerCounts(qualified: 0),
        ),
        rows: const [
          ScannerV2Row({'symbol': 'MSFT', 'section': 'WATCH', 'score': 57}),
        ],
        pastRuns: const [
          ScannerPastRun(
            runName: '20261203_1527_intraday',
            scanTimeEt: '$today 15:27 ET',
            runStatus: 'OK',
            hasMorning: true,
            intraday: true,
          ),
          ScannerPastRun(
            runName: '20261203_1130',
            scanTimeEt: '$today 11:30 ET',
            runStatus: 'OK',
            hasMorning: true,
            intraday: false,
          ),
          ScannerPastRun(
            runName: '20261203_0754',
            scanTimeEt: '$today 07:54 ET',
            runStatus: 'OK',
            hasMorning: true,
            intraday: false,
          ),
        ],
        scorePartLabels: const {},
      );
    }

    test('regular hours after an intraday run: pre-open plan, live quote, READY',
        () async {
      final quotes = _FakeQuotes({
        'WMT': {'price': 125.0, 'stale': false},
      });
      container = makeContainer(
        _FakeClient(
          responses: [intradayStatus()],
          morningBodies: {
            '20261203_0754': morningJson('20261203_0754', '$today 07:54 ET'),
            '20261203_1130': morningJson('20261203_1130', '$today 11:30 ET'),
          },
        ),
        quotes: quotes,
      );
      container.read(scannerV2ControllerProvider);
      await settle();
      final view = container.read(scannerV2ControllerProvider);
      expect(client.morningRequests, ['20261203_0754']);
      expect(view.usingMorningQualified, isTrue);
      final wmt = view.status!.rows.first;
      expect(wmt.symbol, 'WMT');
      expect(wmt.field('price_status'), 'LIVE');
      expect(
        scannerBuyBadge(wmt, regime: 'sideways'),
        ScannerBuyBadge.readyToBuy,
      );
      expect(view.status!.latest.counts.qualified, 1);
    });

    test('after the close nothing is overlaid, even with an intraday latest run',
        () async {
      final quotes = _FakeQuotes({
        'WMT': {'price': 125.0, 'stale': false},
      });
      container = makeContainer(
        _FakeClient(
          responses: [
            intradayStatus(
              market: const ScannerMarketInfo(
                nowEt: '$today 16:05:00 ET',
                phase: 'after_close',
                intradayWillBeUsed: false,
              ),
            ),
          ],
          morningBodies: {
            '20261203_0754': morningJson('20261203_0754', '$today 07:54 ET'),
          },
        ),
        quotes: quotes,
      );
      container.read(scannerV2ControllerProvider);
      await settle();
      final view = container.read(scannerV2ControllerProvider);
      expect(client.morningRequests, isEmpty);
      expect(quotes.calls, 0);
      expect(view.usingMorningQualified, isFalse);
      expect(view.status!.rows.any((r) => r.section == 'QUALIFIED'), isFalse);
    });

    test('no market phase and no clock fails closed', () async {
      final quotes = _FakeQuotes({
        'WMT': {'price': 125.0, 'stale': false},
      });
      container = makeContainer(
        _FakeClient(
          responses: [
            intradayStatus(
              market: const ScannerMarketInfo(intradayWillBeUsed: true),
            ),
          ],
          morningBodies: {
            '20261203_0754': morningJson('20261203_0754', '$today 07:54 ET'),
          },
        ),
        quotes: quotes,
      );
      container.read(scannerV2ControllerProvider);
      await settle();
      expect(client.morningRequests, isEmpty);
      expect(quotes.calls, 0);
      expect(
        container.read(scannerV2ControllerProvider).usingMorningQualified,
        isFalse,
      );
    });

    test('a plan saved yesterday and a morning file from yesterday are rejected',
        () async {
      final quotes = _FakeQuotes({
        'WMT': {'price': 125.0, 'stale': false},
      });
      container = makeContainer(
        _FakeClient(
          responses: [intradayStatus()],
          morningBodies: {
            // Served under today's run name but stamped yesterday.
            '20261203_0754': morningJson('20261203_0754', '2026-12-02 07:53 ET'),
          },
        ),
        quotes: quotes,
        prefs: {
          ScannerUiConfig.prefMorningQualified: jsonEncode({
            'day': '2026-12-02',
            'run': '20261203_0754',
            'rows': [morningRow('WMT')],
          }),
        },
      );
      container.read(scannerV2ControllerProvider);
      await settle();
      final view = container.read(scannerV2ControllerProvider);
      expect(client.morningRequests, ['20261203_0754']);
      expect(view.usingMorningQualified, isFalse);
      expect(view.status!.rows.any((r) => r.section == 'QUALIFIED'), isFalse);
    });

    test('a quote without the stale flag keeps the plan PRICE NOT LIVE',
        () async {
      final quotes = _FakeQuotes({
        'WMT': {'price': 125.0},
      });
      container = makeContainer(
        _FakeClient(
          responses: [intradayStatus()],
          morningBodies: {
            '20261203_0754': morningJson('20261203_0754', '$today 07:54 ET'),
          },
        ),
        quotes: quotes,
      );
      container.read(scannerV2ControllerProvider);
      await settle();
      final wmt = container.read(scannerV2ControllerProvider).status!.rows.first;
      expect(wmt.symbol, 'WMT');
      expect(
        scannerBuyBadge(wmt, regime: 'sideways'),
        ScannerBuyBadge.priceNotLive,
      );
    });
  });
}
