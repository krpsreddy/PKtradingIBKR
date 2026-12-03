import 'package:flutter_test/flutter_test.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:shared_preferences/shared_preferences.dart';

import 'package:pk_live_trader_mobile/core/config/scanner_ui_config.dart';
import 'package:pk_live_trader_mobile/core/config/scanner_ui_settings.dart';
import 'package:pk_live_trader_mobile/features/scanner/scanner_v2_controller.dart';
import 'package:pk_live_trader_mobile/models/scanner_v2_models.dart';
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
  _FakeClient({this.sessionOk = true, this.statusError, this.responses});

  bool sessionOk;
  Object? statusError;
  List<ScannerV2StatusResponse>? responses;
  int checkSessionCalls = 0;
  int statusCalls = 0;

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
}

void main() {
  TestWidgetsFlutterBinding.ensureInitialized();

  late _FakeClient client;
  late ProviderContainer container;

  Future<void> flush() async {
    await Future<void>.delayed(Duration.zero);
    await Future<void>.delayed(Duration.zero);
  }

  ProviderContainer makeContainer(_FakeClient fake, {String? cookie}) {
    SharedPreferences.setMockInitialValues({});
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
}
