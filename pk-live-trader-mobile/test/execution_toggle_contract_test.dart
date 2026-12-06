import 'dart:async';
import 'dart:convert';
import 'dart:typed_data';

import 'package:dio/dio.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:pk_live_trader_mobile/core/config/backend_config.dart';
import 'package:pk_live_trader_mobile/core/config/backend_link_mode.dart';
import 'package:pk_live_trader_mobile/models/live_trader_snapshot.dart';
import 'package:pk_live_trader_mobile/models/operational_monitor.dart';
import 'package:pk_live_trader_mobile/models/paper_position.dart';
import 'package:pk_live_trader_mobile/models/quote.dart';
import 'package:pk_live_trader_mobile/models/runtime_controls.dart';
import 'package:pk_live_trader_mobile/models/tier1_snapshot.dart';
import 'package:pk_live_trader_mobile/services/api/live_trader_api.dart';
import 'package:pk_live_trader_mobile/services/api/mobile_dashboard_api.dart';
import 'package:pk_live_trader_mobile/services/api/paper_execution_api.dart';
import 'package:pk_live_trader_mobile/services/api/quotes_api.dart';
import 'package:pk_live_trader_mobile/services/polling/live_trader_repository.dart';

class ReadyBackend extends BackendConfigNotifier {
  @override
  BackendConfigState build() {
    return const BackendConfigState(
      linkMode: BackendLinkMode.localMac,
      apiBase: 'http://127.0.0.1:9',
      ready: true,
    );
  }
}

class _Dashboard extends MobileDashboardApi {
  _Dashboard() : super(Dio());

  @override
  Future<MobileDashboardPayload> dashboard() async {
    final runtime = _off();
    return MobileDashboardPayload(
      generatedAt: 1,
      runtime: runtime,
      tier1: Tier1Snapshot.fromJson(const {}),
      liveScan: Tier1Snapshot.fromJson(const {}),
      snapshot: _snap(runtime),
      integrity: OperationalMonitor.fromJson(const {}),
    );
  }
}

class _Quotes extends QuotesApi {
  _Quotes() : super(Dio());

  @override
  Future<QuoteBatch> fetch(List<String> symbols) async => {};
}

class QuietBackend extends BackendConfigNotifier {
  @override
  BackendConfigState build() {
    return const BackendConfigState(
      linkMode: BackendLinkMode.localMac,
      apiBase: 'http://127.0.0.1:9',
      ready: false,
    );
  }
}

class RecordingApi extends LiveTraderApi {
  RecordingApi() : super(Dio());

  final calls = <String>[];
  Future<Map<String, dynamic>> Function(bool enabled)? execution;
  RuntimeControls refreshed = _off();

  @override
  Future<Map<String, dynamic>> putExecutionEnabled(bool enabled) {
    calls.add('execution:$enabled');
    final next = execution;
    if (next == null) return Future<Map<String, dynamic>>.value({});
    return next(enabled);
  }

  @override
  Future<RuntimeControls> putRuntime(RuntimeControls patch) async {
    calls.add('runtime');
    return patch;
  }

  @override
  Future<Map<String, dynamic>> putScanningEnabled(bool enabled) async {
    calls.add('scanning:$enabled');
    return {'scanningEnabled': enabled};
  }

  @override
  Future<RuntimeControls> runtime() async {
    calls.add('get-runtime');
    return refreshed;
  }
}

class RecordingPaper extends PaperExecutionApi {
  RecordingPaper() : super(Dio());

  final calls = <String>[];
  PaperStatus statusBody = const PaperStatus(mode: 'OFF', ibkrConnected: false);

  @override
  Future<void> setMode(String mode) async {
    calls.add('mode:$mode');
  }

  @override
  Future<PaperStatus> status() async {
    calls.add('status');
    return statusBody;
  }
}

class _CaptureAdapter implements HttpClientAdapter {
  _CaptureAdapter(this._reply);

  final Future<ResponseBody> Function(RequestOptions options) _reply;
  final requests = <RequestOptions>[];

  @override
  Future<ResponseBody> fetch(
    RequestOptions options,
    Stream<Uint8List>? requestStream,
    Future<void>? cancelFuture,
  ) {
    requests.add(options);
    return _reply(options);
  }

  @override
  void close({bool force = false}) {}
}

RuntimeControls _off() => const RuntimeControls(
      scanningEnabled: false,
      telegramEnabled: true,
      autoExecutionEnabled: false,
      executionMode: 'OFF',
      backgroundHydrationEnabled: false,
      backgroundHydrationPending: 0,
      bearishAssistMode: 'LONG_ONLY',
    );

RuntimeControls _on() => _off().copyWith(
      autoExecutionEnabled: true,
      executionMode: 'PAPER_RESEARCH',
    );

LiveTraderSnapshot _snap(RuntimeControls runtime) => LiveTraderSnapshot(
      tier1: Tier1Snapshot.fromJson(const {}),
      market: const MarketHeartbeat(),
      paperStatus: const PaperStatus(mode: 'OFF', ibkrConnected: false),
      activePositions: const [],
      pnl: PnlSummary.fromJson(const {}),
      advisories: const [],
      runtime: runtime,
    );

void main() {
  test('enable sends one execution request and no other runtime call', () async {
    final dio = Dio();
    final adapter = _CaptureAdapter((options) async {
      return ResponseBody.fromString(
        jsonEncode({
          'autoExecutionEnabled': true,
          'executionMode': 'PAPER_RESEARCH',
          'scanningEnabled': false,
          'telegramEnabled': true,
        }),
        200,
        headers: {Headers.contentTypeHeader: [Headers.jsonContentType]},
      );
    });
    dio.httpClientAdapter = adapter;
    final body = await LiveTraderApi(dio).putExecutionEnabled(true);
    expect(adapter.requests, hasLength(1));
    expect(adapter.requests.single.method, 'PUT');
    expect(adapter.requests.single.path, '/api/live-trader/runtime/execution');
    expect(adapter.requests.single.data, {'enabled': true});
    expect(body['autoExecutionEnabled'], isTrue);
    expect(body.containsKey('scanningEnabled'), isTrue);
  });

  test('disable sends exactly one execution request', () async {
    final dio = Dio();
    final adapter = _CaptureAdapter((_) async {
      return ResponseBody.fromString(
        jsonEncode({'autoExecutionEnabled': false, 'executionMode': 'OFF'}),
        200,
        headers: {Headers.contentTypeHeader: [Headers.jsonContentType]},
      );
    });
    dio.httpClientAdapter = adapter;
    await LiveTraderApi(dio).putExecutionEnabled(false);
    expect(adapter.requests, hasLength(1));
    expect(adapter.requests.single.data, {'enabled': false});
  });

  test('HTTP 409 exposes the guard reason', () async {
    final dio = Dio();
    dio.httpClientAdapter = _CaptureAdapter((_) async {
      return ResponseBody.fromString(
        jsonEncode({'status': 409, 'error': 'Conflict', 'message': 'IBKR gateway not connected'}),
        409,
        headers: {Headers.contentTypeHeader: [Headers.jsonContentType]},
      );
    });
    expect(
      () => LiveTraderApi(dio).putExecutionEnabled(true),
      throwsA(isA<ExecutionUpdateException>().having((e) => e.message, 'message', 'IBKR gateway not connected')),
    );
  });

  group('repository execution toggle', () {
    late RecordingApi api;
    late RecordingPaper paper;
    late ProviderContainer container;

    setUp(() {
      api = RecordingApi();
      paper = RecordingPaper();
      container = ProviderContainer(overrides: [
        backendConfigProvider.overrideWith(QuietBackend.new),
        liveTraderApiProvider.overrideWithValue(api),
        paperExecutionApiProvider.overrideWithValue(paper),
      ]);
    });

    tearDown(() => container.dispose());

    LiveTraderRepository repoWith(RuntimeControls runtime) {
      final repo = container.read(liveTerminalProvider.notifier);
      repo.seedForExecutionTest(runtime: runtime, snapshot: _snap(runtime));
      return repo;
    }

    test('success applies the returned state and does not call paper mode', () async {
      api.execution = (_) async => {
            'autoExecutionEnabled': true,
            'executionMode': 'PAPER_RESEARCH',
            'telegramEnabled': true,
          };
      await repoWith(_off()).toggleAutoExec();
      final next = container.read(liveTerminalProvider);
      expect(api.calls, ['execution:true']);
      expect(paper.calls, isEmpty);
      expect(next.runtime!.autoExecutionEnabled, isTrue);
      expect(next.runtime!.executionMode, 'PAPER_RESEARCH');
      expect(next.runtime!.telegramEnabled, isTrue);
      expect(next.runtime!.scanningEnabled, isFalse);
      expect(next.executionUpdatePending, isFalse);
      expect(next.runtime!.autoExecutionLabel, 'AUTO ON');
    });

    test('disable uses the same endpoint once', () async {
      api.execution = (_) async => {
            'autoExecutionEnabled': false,
            'executionMode': 'OFF',
          };
      await repoWith(_on()).toggleAutoExec();
      final next = container.read(liveTerminalProvider).runtime!;
      expect(api.calls, ['execution:false']);
      expect(paper.calls, isEmpty);
      expect(next.autoExecutionEnabled, isFalse);
      expect(next.executionMode, 'OFF');
      expect(next.autoExecutionLabel, 'AUTO OFF');
    });

    test('HTTP 409 leaves execution OFF and shows the guard reason', () async {
      api.execution = (_) async => throw ExecutionUpdateException('IBKR gateway not connected');
      await repoWith(_off()).toggleAutoExec();
      final state = container.read(liveTerminalProvider);
      expect(state.runtime!.autoExecutionEnabled, isFalse);
      expect(state.runtime!.executionMode, 'OFF');
      expect(state.executionRejection, 'IBKR gateway not connected');
      expect(state.error, isNull);
      expect(api.calls, ['execution:true']);
      expect(paper.calls, isEmpty);
    });

    test('a dashboard refresh keeps the rejection until dismiss or success', () async {
      final ready = ProviderContainer(overrides: [
        backendConfigProvider.overrideWith(ReadyBackend.new),
        liveTraderApiProvider.overrideWithValue(api),
        paperExecutionApiProvider.overrideWithValue(paper),
        mobileDashboardApiProvider.overrideWithValue(_Dashboard()),
        quotesApiProvider.overrideWithValue(_Quotes()),
      ]);
      addTearDown(ready.dispose);
      await Future<void>.delayed(Duration.zero);
      await ready.read(liveTerminalProvider.notifier).refreshDashboard();
      ready.read(liveTerminalProvider.notifier).seedForExecutionTest(runtime: _off(), snapshot: _snap(_off()));
      api.execution = (_) async => throw ExecutionUpdateException('IBKR gateway not connected');
      await ready.read(liveTerminalProvider.notifier).toggleAutoExec();
      expect(ready.read(liveTerminalProvider).executionRejection, 'IBKR gateway not connected');
      await ready.read(liveTerminalProvider.notifier).refreshDashboard();
      final kept = ready.read(liveTerminalProvider);
      expect(kept.executionRejection, 'IBKR gateway not connected');
      expect(kept.runtime!.executionMode, 'OFF');
      expect(kept.runtime!.autoExecutionLabel, 'AUTO OFF');
      ready.read(liveTerminalProvider.notifier).dismissExecutionRejection();
      expect(ready.read(liveTerminalProvider).executionRejection, isNull);

      api.execution = (_) async => {
            'autoExecutionEnabled': true,
            'executionMode': 'PAPER_RESEARCH',
          };
      api.calls.clear();
      await ready.read(liveTerminalProvider.notifier).toggleAutoExec();
      expect(ready.read(liveTerminalProvider).executionRejection, isNull);
      expect(ready.read(liveTerminalProvider).runtime!.autoExecutionEnabled, isTrue);

      api.execution = (_) async => throw ExecutionUpdateException('still blocked');
      await ready.read(liveTerminalProvider.notifier).toggleAutoExec();
      expect(ready.read(liveTerminalProvider).executionRejection, 'still blocked');
      ready.read(liveTerminalProvider.notifier).seedForExecutionTest(
            runtime: _on(),
            snapshot: _snap(_on()),
          );
      expect(ready.read(liveTerminalProvider).executionRejection, 'still blocked');
      api.execution = (_) async => {
            'autoExecutionEnabled': false,
            'executionMode': 'OFF',
          };
      await ready.read(liveTerminalProvider.notifier).toggleAutoExec();
      expect(ready.read(liveTerminalProvider).executionRejection, isNull);
      expect(ready.read(liveTerminalProvider).runtime!.autoExecutionEnabled, isFalse);
    });

    test('timeout refreshes runtime and paper status instead of assuming ON', () async {
      api.execution = (_) async => throw TimeoutException('timed out');
      api.refreshed = _off();
      paper.statusBody = const PaperStatus(
        mode: 'OFF',
        ibkrConnected: false,
        safetyReason: 'IBKR gateway not connected',
      );
      await repoWith(_off()).toggleAutoExec();
      final state = container.read(liveTerminalProvider);
      expect(api.calls, ['execution:true', 'get-runtime']);
      expect(paper.calls, ['status']);
      expect(state.runtime!.autoExecutionEnabled, isFalse);
      expect(state.runtime!.executionMode, 'OFF');
      expect(state.snapshot!.paperStatus.safetyReason, 'IBKR gateway not connected');
      expect(state.executionUpdatePending, isFalse);
    });

    test('a second tap does not start another activation', () async {
      final gate = Completer<Map<String, dynamic>>();
      api.execution = (_) => gate.future;
      final repo = repoWith(_off());
      final first = repo.toggleAutoExec();
      final second = repo.toggleAutoExec();
      await Future<void>.delayed(Duration.zero);
      expect(api.calls, ['execution:true']);
      expect(container.read(liveTerminalProvider).runtime!.autoExecutionEnabled, isFalse);
      expect(container.read(liveTerminalProvider).executionUpdatePending, isTrue);
      gate.complete({'autoExecutionEnabled': true, 'executionMode': 'PAPER_RESEARCH'});
      await Future.wait([first, second]);
      expect(api.calls, ['execution:true']);
      expect(paper.calls, isEmpty);
    });

    test('scanning and telegram do not use the execution endpoint', () async {
      final repo = repoWith(_off());
      await repo.toggleScanning();
      await repo.toggleTelegram();
      expect(api.calls.first, 'scanning:true');
      expect(api.calls, contains('runtime'));
      expect(api.calls.any((call) => call.startsWith('execution')), isFalse);
      expect(container.read(liveTerminalProvider).runtime!.scanningEnabled, isTrue);
      expect(container.read(liveTerminalProvider).runtime!.telegramEnabled, isFalse);
    });
  });
}
