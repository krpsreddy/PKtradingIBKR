import 'dart:convert';

import 'package:dio/dio.dart';
import 'package:flutter_test/flutter_test.dart';

import 'package:pk_live_trader_mobile/core/config/scanner_ui_config.dart';
import 'package:pk_live_trader_mobile/models/quote.dart';
import 'package:pk_live_trader_mobile/models/scanner_v2_models.dart';
import 'package:pk_live_trader_mobile/services/api/scanner_v2_api.dart';

void main() {
  group('ScannerUiConfig', () {
    test('default URL is the laptop Tailscale web UI', () {
      expect(ScannerUiConfig.defaultBaseUrl, 'http://100.82.103.68:8765');
    });

    test('normalizes host or URL to port 8765 by default', () {
      expect(
        ScannerUiConfig.normalizeBase('100.82.103.68'),
        'http://100.82.103.68:8765',
      );
      expect(
        ScannerUiConfig.normalizeBase('http://100.82.103.68:8765/'),
        'http://100.82.103.68:8765',
      );
      expect(ScannerUiConfig.normalizeBase(''), isNull);
      expect(ScannerUiConfig.normalizeBase('   '), isNull);
    });
  });

  group('ScannerV2StatusResponse', () {
    test(
        'parses official counts, rows, and runner labels without inventing fields',
        () {
      final parsed = ScannerV2StatusResponse.fromJson({
        'runner': {
          'state': 'completed',
          'status_label': 'Completed',
          'error': null,
          'elapsed_s': 12.4,
          'intraday': false,
          'log_tail': ['done'],
        },
        'market': {'phase': 'closed', 'intraday_will_be_used': false},
        'latest': {
          'exists': true,
          'available': true,
          'banner': null,
          'reason': null,
          'meta': {
            'scan_time_et': '2026-12-02 13:00:00 ET',
            'regime': 'trending'
          },
          'counts': {
            'qualified': 3,
            'watch': 5,
            'demoted_filtered': 9,
            'wait_for_pullback': 1,
            'breakout_extended': 2,
            'watchlist_names': 20,
          },
        },
        'rows': [
          {
            'symbol': 'AAA',
            'pattern': 'Pullback',
            'score': 81.25,
            'entry': 10,
            'stop': 9.5,
            't1': 12,
            'section': 'QUALIFIED',
            'in_watchlist': true,
          },
          {
            'symbol': 'BBB',
            'section': 'WATCH',
            'in_watchlist': false,
            'from_matches': {'pattern': 'Breakout', 'score': 55},
          },
        ],
        'past_runs': [
          {
            'run_name': '20261202_0753',
            'has_morning': true,
            'run_status': 'OK'
          },
        ],
        'score_part_labels': {'s_hist': 'historical quality'},
      });

      expect(parsed.runner.statusLabel, 'Completed');
      expect(parsed.runner.isCompleted, isTrue);
      expect(parsed.latest.available, isTrue);
      expect(parsed.latest.scanTimeEt, '2026-12-02 13:00:00 ET');
      expect(parsed.latest.counts.qualified, 3);
      expect(parsed.latest.counts.watch, 5);
      expect(parsed.latest.counts.demotedFiltered, 9);
      expect(parsed.rows, hasLength(2));
      expect(parsed.rows[0].symbol, 'AAA');
      expect(parsed.rows[0].pattern, 'Pullback');
      expect(parsed.rows[0].score, 81.25);
      expect(parsed.rows[0].target, 12);
      expect(parsed.rows[1].pattern, 'Breakout');
      expect(parsed.rows[1].field('missing'), isNull);
      expect(parsed.scorePartLabels['s_hist'], 'historical quality');
      expect(parsed.pastRuns.single.runName, '20261202_0753');
    });

    test('idle runner without a label is Ready', () {
      final parsed = ScannerRunnerStatus.fromJson({'state': 'idle'});
      expect(parsed.statusLabel, 'Ready');
      expect(parsed.isRunning, isFalse);
    });
  });

  group('filterScannerRows', () {
    final rows = [
      const ScannerV2Row({
        'symbol': 'AAPL',
        'section': 'QUALIFIED',
        'in_watchlist': true,
        'score': 90,
      }),
      const ScannerV2Row({
        'symbol': 'MSFT',
        'section': 'WATCH',
        'in_watchlist': false,
        'score': 70,
      }),
      const ScannerV2Row({
        'symbol': 'NVDA',
        'section': 'DEMOTED / FILTERED',
        'in_watchlist': true,
        'score': 40,
      }),
    ];

    test('filters by symbol substring', () {
      final out = filterScannerRows(rows, symbolQuery: 'aa');
      expect(out.map((r) => r.symbol).toList(), ['AAPL']);
    });

    test('filters by section and watchlist without changing rank order', () {
      expect(
        filterScannerRows(rows, category: 'WATCH')
            .map((r) => r.symbol)
            .toList(),
        ['MSFT'],
      );
      expect(
        filterScannerRows(rows, category: '__watchlist__')
            .map((r) => r.symbol)
            .toList(),
        ['AAPL', 'NVDA'],
      );
      expect(
        filterScannerRows(rows).map((r) => r.symbol).toList(),
        ['AAPL', 'MSFT', 'NVDA'],
      );
    });
  });

  group('groupScannerRowsBySection', () {
    ScannerV2Row row(String symbol, String section, dynamic score) =>
        ScannerV2Row({
          'symbol': symbol,
          'section': section,
          'score': score,
        });

    test('sorts each group by score descending, nulls last, ties stable', () {
      final rows = [
        row('LOW', 'QUALIFIED', 10),
        row('TIE_A', 'QUALIFIED', 50),
        row('TIE_B', 'QUALIFIED', 50),
        row('BEST', 'QUALIFIED', 90),
        row('NONE', 'QUALIFIED', null),
        row('WATCH1', 'WATCH', 5),
        row('WATCH2', 'WATCH', 40),
      ];
      final groups = groupScannerRowsBySection(rows);
      expect(groups.map((g) => g.section).toList(), ['QUALIFIED', 'WATCH']);
      expect(
        groups[0].rows.map((r) => r.symbol).toList(),
        ['BEST', 'TIE_A', 'TIE_B', 'LOW', 'NONE'],
      );
      expect(
        groups[1].rows.map((r) => r.symbol).toList(),
        ['WATCH2', 'WATCH1'],
      );
    });

    test('uses official group order and keeps full totals when truncating', () {
      final rows = [
        row('D1', 'DEMOTED / FILTERED', 1),
        row('Q2', 'QUALIFIED', 20),
        row('W1', 'WATCH', 11),
        row('B1', 'BREAKOUT / EXTENDED', 8),
        row('P1', 'WAIT FOR PULLBACK', 9),
        row('OTHER', 'NO SETUP', 3),
        for (var i = 0; i < 12; i++) row('Q$i', 'QUALIFIED', 10 + i),
      ];
      final groups = groupScannerRowsBySection(rows);
      expect(groups.map((g) => g.section).toList(), [
        'QUALIFIED',
        'WATCH',
        'WAIT FOR PULLBACK',
        'BREAKOUT / EXTENDED',
        'DEMOTED / FILTERED',
        'NO SETUP',
      ]);
      final qualified = groups.first;
      expect(qualified.total, 13);
      expect(qualified.visibleRows(showAll: false), hasLength(10));
      expect(
        qualified.visibleRows(showAll: false).map((r) => r.symbol).toList(),
        ['Q11', 'Q2', 'Q10', 'Q9', 'Q8', 'Q7', 'Q6', 'Q5', 'Q4', 'Q3'],
      );
      expect(qualified.visibleRows(showAll: true), hasLength(13));
      expect(qualified.visibleRows(showAll: true).last.symbol, 'Q0');
    });
  });

  group('scannerBuyBadge', () {
    ScannerV2Row row({
      String section = 'QUALIFIED',
      dynamic live,
      dynamic priceClose = 50,
      dynamic entry = 50,
      dynamic stop = 48,
      dynamic t1 = 60,
      dynamic rr1 = 3,
      String? priceStatus = 'LIVE',
      String? label = 'PROMISING-UNCONFIRMED',
      dynamic chasing = false,
      dynamic crossesHold = false,
      String? earningsStatus = 'ESTIMATED',
      dynamic score = 80,
      String symbol = 'AAA',
    }) {
      return ScannerV2Row({
        'symbol': symbol,
        'section': section,
        'score': score,
        if (live != null) 'live': live,
        'price_close': priceClose,
        'entry': entry,
        'stop': stop,
        't1': t1,
        'rr1': rr1,
        if (priceStatus != null) 'price_status': priceStatus,
        if (label != null) 'label': label,
        'chasing': chasing,
        'crosses_hold': crossesHold,
        if (earningsStatus != null) 'earnings_status': earningsStatus,
      });
    }

    const regime = 'sideways';

    test('READY TO BUY when every Qualified gate passes', () {
      expect(
        scannerBuyBadge(row(priceClose: 49, entry: 50), regime: regime),
        ScannerBuyBadge.readyToBuy,
      );
      expect(
        scannerBuyBadge(row(priceClose: 50, entry: 50), regime: regime),
        ScannerBuyBadge.readyToBuy,
      );
    });

    test('prefers live price over price_close', () {
      expect(
        scannerBuyBadge(
          row(live: 60, priceClose: 40, entry: 50),
          regime: regime,
        ),
        ScannerBuyBadge.waitForEntry,
      );
      expect(
        scannerBuyBadge(
          row(live: 49, priceClose: 60, entry: 50),
          regime: regime,
        ),
        ScannerBuyBadge.readyToBuy,
      );
    });

    test('WAIT FOR ENTRY when only live price is above entry', () {
      expect(
        scannerBuyBadge(row(priceClose: 51, entry: 50), regime: regime),
        ScannerBuyBadge.waitForEntry,
      );
    });

    test('PRICE NOT LIVE when the quote is not a LIVE regular-session print',
        () {
      expect(
        scannerBuyBadge(row(priceStatus: 'PREVIOUS CLOSE'), regime: regime),
        ScannerBuyBadge.priceNotLive,
      );
      expect(
        scannerBuyBadge(row(priceStatus: 'DELAYED'), regime: regime),
        ScannerBuyBadge.priceNotLive,
      );
      expect(
        scannerBuyBadge(row(priceStatus: 'NOT VERIFIED'), regime: regime),
        ScannerBuyBadge.priceNotLive,
      );
      expect(
        scannerBuyBadge(row(priceStatus: null), regime: regime),
        ScannerBuyBadge.priceNotLive,
      );
      // A non-live quote above entry is still PRICE NOT LIVE, not WAIT.
      expect(
        scannerBuyBadge(
          row(priceClose: 51, entry: 50, priceStatus: 'PREVIOUS CLOSE'),
          regime: regime,
        ),
        ScannerBuyBadge.priceNotLive,
      );
    });

    test('requires rr1 of at least 2 to T1', () {
      expect(
        scannerBuyBadge(row(rr1: 1.84), regime: regime),
        isNull,
      );
      expect(
        scannerBuyBadge(row(rr1: null), regime: regime),
        isNull,
      );
      expect(
        scannerBuyBadge(row(rr1: 2), regime: regime),
        ScannerBuyBadge.readyToBuy,
      );
    });

    test('withholds READY when the stop is under 1% or T1 is under 2%', () {
      // stop 0.54% below entry, T1 otherwise fine
      expect(
        scannerBuyBadge(row(entry: 31.54, stop: 31.37, t1: 40, rr1: 3),
            regime: regime),
        isNull,
      );
      // T1 only 1.01% above entry, stop otherwise fine
      expect(
        scannerBuyBadge(row(entry: 31.54, stop: 30, t1: 31.86, rr1: 3),
            regime: regime),
        isNull,
      );
      // missing geometry fails closed
      expect(
        scannerBuyBadge(row(stop: null), regime: regime),
        isNull,
      );
      expect(
        scannerBuyBadge(row(t1: null), regime: regime),
        isNull,
      );
      // exact floors still pass
      expect(
        scannerBuyBadge(row(entry: 50, stop: 49.5, t1: 51, rr1: 2),
            regime: regime),
        ScannerBuyBadge.readyToBuy,
      );
    });

    test('scannerRowStatusLine shows label and price_status compactly', () {
      expect(
        scannerRowStatusLine(row()),
        'PROMISING-UNCONFIRMED · LIVE',
      );
      expect(
        scannerRowStatusLine(row(label: null, priceStatus: 'PREVIOUS CLOSE')),
        'PREVIOUS CLOSE',
      );
      expect(
        scannerRowStatusLine(
            row(label: 'PROMISING-UNCONFIRMED', priceStatus: null)),
        'PROMISING-UNCONFIRMED',
      );
    });

    test(
        'fails closed when a required field is missing or the row is not Qualified',
        () {
      expect(scannerBuyBadge(row(), regime: null), isNull);
      expect(scannerBuyBadge(row(), regime: ''), isNull);
      expect(scannerBuyBadge(row(), regime: 'bearish'), isNull);
      expect(scannerBuyBadge(row(), regime: 'bear'), isNull);
      expect(
        scannerBuyBadge(row(section: 'WATCH'), regime: regime),
        isNull,
      );
      expect(scannerBuyBadge(row(chasing: true), regime: regime), isNull);
      expect(scannerBuyBadge(row(chasing: null), regime: regime), isNull);
      expect(scannerBuyBadge(row(crossesHold: true), regime: regime), isNull);
      expect(scannerBuyBadge(row(crossesHold: null), regime: regime), isNull);
      expect(
        scannerBuyBadge(row(earningsStatus: null), regime: regime),
        isNull,
      );
      expect(
        scannerBuyBadge(row(priceClose: null, entry: 50), regime: regime),
        isNull,
      );
      expect(
        scannerBuyBadge(row(priceClose: 50, entry: null), regime: regime),
        isNull,
      );
    });

    test('orders Qualified as READY, then WAIT, then the rest, each by score',
        () {
      final rows = [
        row(symbol: 'REST_HI', score: 90, crossesHold: true),
        row(symbol: 'WAIT_LO', score: 40, priceClose: 60, entry: 50),
        row(symbol: 'READY_LO', score: 50, priceClose: 49, entry: 50),
        row(symbol: 'WAIT_HI', score: 70, priceClose: 60, entry: 50),
        row(symbol: 'READY_HI', score: 80, priceClose: 49.5, entry: 50),
        row(
          symbol: 'NOLIVE_HI',
          score: 85,
          priceStatus: 'PREVIOUS CLOSE',
        ),
        row(symbol: 'REST_LO', score: 30, chasing: true),
        const ScannerV2Row({
          'symbol': 'WATCH1',
          'section': 'WATCH',
          'score': 99,
        }),
      ];
      final groups = groupScannerRowsBySection(rows, regime: regime);
      expect(groups.map((g) => g.section).toList(), ['QUALIFIED', 'WATCH']);
      expect(
        groups.first.rows.map((r) => r.symbol).toList(),
        [
          'READY_HI',
          'READY_LO',
          'WAIT_HI',
          'WAIT_LO',
          'REST_HI',
          'NOLIVE_HI',
          'REST_LO',
        ],
      );
      expect(groups.first.total, 7);
      expect(groups.last.rows.single.symbol, 'WATCH1');
    });
  });

  group('formatScannerValue', () {
    test('matches the web UI number formatting and omits empty values', () {
      expect(formatScannerValue(null), '—');
      expect(formatScannerValue(''), '—');
      expect(formatScannerValue(12), '12');
      expect(formatScannerValue(12.0), '12');
      expect(formatScannerValue(81.256), '81.26');
    });
  });

  group('extractSessionCookie', () {
    test('reads web_ui_session and does not split on Expires commas', () {
      final headers = Headers();
      headers.add(
        'set-cookie',
        'web_ui_session=abc123; HttpOnly; Path=/; Max-Age=2592000; Expires=Thu, 01 Jan 2026 00:00:00 GMT; SameSite=Lax',
      );
      expect(
          ScannerV2Api.extractSessionCookie(headers), 'web_ui_session=abc123');
    });
  });

  group('Grok news check', () {
    test('defaults to off and omits row catalyst fields', () {
      final parsed = ScannerV2StatusResponse.fromJson({
        'settings': {'grok_news_check': false},
        'grok_news': {'enabled': false},
        'rows': [
          {'symbol': 'AAA', 'score': 10},
        ],
      });
      expect(parsed.settings.grokNewsCheck, isFalse);
      expect(parsed.grokNews.enabled, isFalse);
      expect(parsed.grokNews.bannerText, isNull);
      expect(parsed.rows.single.grokNews, isNull);
    });

    test('shows no-data message and stale warning from existing API fields',
        () {
      expect(
        const GrokNewsStatus(
          enabled: true,
          available: false,
          message: 'No Grok news data',
        ).bannerText,
        'No Grok news data',
      );
      final stale = GrokNewsStatus.fromJson({
        'enabled': true,
        'available': true,
        'run_id': '20261202_1307',
        'signal_ts_et': '2026-12-02 13:07 ET',
        'n_results': 4,
        'age_hours': 30,
        'age_warning': true,
        'age_warning_reasons': ['Catalyst run is more than 24 hours old'],
      });
      expect(stale.bannerText, contains('Catalyst run 20261202_1307'));
      expect(stale.bannerText,
          contains('Warning: Catalyst run is more than 24 hours old'));
      final row = const ScannerV2Row({
        'symbol': 'AAA',
        'grok_news': {
          'decision': 'WATCH',
          'catalyst_label': 'WATCH',
          'catalyst_verified': true,
        },
      });
      expect(row.grokNewsLabel, 'WATCH');
      expect(row.grokNewsVerified, isTrue);
    });
  });

  group('scannerStatusSameResults', () {
    ScannerV2StatusResponse status({
      String state = 'completed',
      num? elapsed = 200,
      String nowEt = '2026-12-02 23:00 ET',
      String runName = '20261202_2247',
      int qualified = 96,
      List<ScannerV2Row>? rows,
    }) {
      return ScannerV2StatusResponse(
        runner: ScannerRunnerStatus(
          state: state,
          statusLabel: state == 'running' ? 'Running' : 'Completed',
          elapsedS: elapsed,
          startedEt: '2026-12-02 22:47:43 ET',
          finishedEt: state == 'running' ? null : '2026-12-02 22:51:04 ET',
        ),
        market: ScannerMarketInfo(nowEt: nowEt, phase: 'after_close'),
        latest: ScannerLatest(
          exists: true,
          available: true,
          meta: {'run_name': runName, 'scan_time_et': '2026-12-02 22:47 ET'},
          counts: ScannerCounts(qualified: qualified, watch: 9),
        ),
        rows: rows ??
            [
              const ScannerV2Row({'symbol': 'FISV', 'score': 73.7}),
            ],
        pastRuns: const [],
        scorePartLabels: const {},
      );
    }

    test(
        'ignores market clock and runner elapsed so polls do not rebuild results',
        () {
      final a = status(elapsed: 10, nowEt: '23:00 ET');
      final b = status(elapsed: 20, nowEt: '23:00:08 ET');
      expect(scannerStatusSameResults(a, b), isTrue);
      expect(scannerStatusSameProgress(a, b), isFalse);
    });

    test('detects a new run or count change', () {
      expect(
        scannerStatusSameResults(
          status(runName: '20261202_2247'),
          status(runName: '20261202_2322'),
        ),
        isFalse,
      );
      expect(
        scannerStatusSameResults(status(qualified: 96), status(qualified: 97)),
        isFalse,
      );
    });
  });

  group('ScannerV2Api.mapDioException', () {
    test('maps HTTP 401 to auth, not cannot-reach', () {
      final err = DioException(
        requestOptions: RequestOptions(path: '/api/status'),
        response: Response(
          requestOptions: RequestOptions(path: '/api/status'),
          statusCode: 401,
        ),
        type: DioExceptionType.badResponse,
      );
      final mapped =
          ScannerV2Api.mapDioException(err, 'Cannot reach scanner server');
      expect(mapped, isA<ScannerV2AuthException>());
      expect(mapped.toString(), isNot(contains('Cannot reach')));
    });

    test('maps connection failures to the cannot-reach fallback', () {
      final err = DioException(
        requestOptions: RequestOptions(path: '/api/status'),
        type: DioExceptionType.connectionTimeout,
      );
      final mapped =
          ScannerV2Api.mapDioException(err, 'Cannot reach scanner server');
      expect(mapped, isA<ScannerV2ApiException>());
      expect(mapped.toString(), 'Cannot reach scanner server');
    });
  });

  group('morning Qualified live overlay', () {
    ScannerV2Row qualified({
      String symbol = 'WMT',
      dynamic priceClose = 120,
      dynamic entry = 126,
      String priceStatus = 'PREVIOUS CLOSE',
    }) {
      return ScannerV2Row({
        'symbol': symbol,
        'section': 'QUALIFIED',
        'score': 61,
        'price_close': priceClose,
        'entry': entry,
        'stop': 122,
        't1': 140,
        'rr1': 3,
        'price_status': priceStatus,
        'chasing': false,
        'crosses_hold': false,
        'earnings_status': 'KNOWN',
      });
    }

    ScannerV2StatusResponse status({
      required bool intraday,
      required List<ScannerV2Row> rows,
      int qualifiedCount = 0,
    }) {
      return ScannerV2StatusResponse(
        runner: const ScannerRunnerStatus(
          state: 'completed',
          statusLabel: 'Completed',
        ),
        market: ScannerMarketInfo(
          phase: 'regular',
          intradayWillBeUsed: true,
        ),
        latest: ScannerLatest(
          exists: true,
          available: true,
          meta: {
            'regime': 'sideways',
            'intraday': intraday,
          },
          counts: ScannerCounts(qualified: qualifiedCount),
        ),
        rows: rows,
        pastRuns: const [],
        scorePartLabels: const {},
      );
    }

    test('a fresh quote at or under entry makes the morning plan READY', () {
      final overlaid = rowWithFreshLivePrice(
        qualified(),
        price: 125,
      );
      expect(
        scannerBuyBadge(overlaid, regime: 'sideways'),
        ScannerBuyBadge.readyToBuy,
      );
    });

    test('a fresh quote above entry is WAIT, and a missing quote stays not live',
        () {
      expect(
        scannerBuyBadge(
          rowWithFreshLivePrice(qualified(), price: 130),
          regime: 'sideways',
        ),
        ScannerBuyBadge.waitForEntry,
      );
      expect(
        scannerBuyBadge(
          rowWithFreshLivePrice(qualified(), price: null),
          regime: 'sideways',
        ),
        ScannerBuyBadge.priceNotLive,
      );
      expect(
        scannerBuyBadge(
          rowWithFreshLivePrice(qualified(), price: 0),
          regime: 'sideways',
        ),
        ScannerBuyBadge.priceNotLive,
      );
    });

    test('intraday status keeps the morning Qualified rows and the other sections',
        () {
      final shown = applyMorningQualifiedOverlay(
        status(
          intraday: true,
          qualifiedCount: 0,
          rows: const [
            ScannerV2Row({'symbol': 'MSFT', 'section': 'WATCH', 'score': 57}),
          ],
        ),
        morningQualified: [qualified()],
        regularSession: true,
        livePrices: const {'WMT': 125},
      );
      expect(shown.latest.counts.qualified, 1);
      expect(shown.rows.map((r) => r.symbol).toList(), ['WMT', 'MSFT']);
      expect(
        scannerBuyBadge(shown.rows.first, regime: 'sideways'),
        ScannerBuyBadge.readyToBuy,
      );
    });

    test('outside the regular session the overlay does not mark a quote LIVE',
        () {
      final closed = ScannerV2StatusResponse(
        runner: const ScannerRunnerStatus(
          state: 'completed',
          statusLabel: 'Completed',
        ),
        market: const ScannerMarketInfo(phase: 'closed'),
        latest: const ScannerLatest(
          exists: true,
          available: true,
          meta: {'regime': 'sideways'},
          counts: ScannerCounts(qualified: 1),
        ),
        rows: [qualified()],
        pastRuns: const [],
        scorePartLabels: const {},
      );
      expect(
        scannerRegularSession(closed.market),
        isFalse,
      );
      final shown = applyMorningQualifiedOverlay(
        closed,
        morningQualified: [qualified()],
        regularSession: false,
        livePrices: const {'WMT': 125},
      );
      expect(shown.rows.single.field('price_status'), 'PREVIOUS CLOSE');
    });

    test('regular hours come from market.phase only, not meta.intraday', () {
      expect(
        scannerRegularSession(const ScannerMarketInfo(phase: 'regular')),
        isTrue,
      );
      for (final phase in [
        'premarket',
        'after_close',
        'non_trading_day',
        'closed',
      ]) {
        expect(
          scannerRegularSession(
            ScannerMarketInfo(phase: phase, intradayWillBeUsed: true),
          ),
          isFalse,
          reason: phase,
        );
      }
      // Phase missing: fall back to intraday_will_be_used; nothing = closed.
      expect(
        scannerRegularSession(const ScannerMarketInfo(intradayWillBeUsed: true)),
        isTrue,
      );
      expect(
        scannerRegularSession(
          const ScannerMarketInfo(intradayWillBeUsed: false),
        ),
        isFalse,
      );
      expect(scannerRegularSession(const ScannerMarketInfo()), isFalse);
    });

    test('the quote timer stops at 16:00 ET and needs a readable clock', () {
      const market = ScannerMarketInfo(
        phase: 'regular',
        nowEt: '2026-12-03 15:57:00 ET',
      );
      expect(scannerStillRegular(market, Duration.zero), isTrue);
      expect(scannerStillRegular(market, const Duration(minutes: 2)), isTrue);
      expect(scannerStillRegular(market, const Duration(minutes: 3)), isFalse);
      expect(
        scannerStillRegular(
          const ScannerMarketInfo(phase: 'regular'),
          Duration.zero,
        ),
        isFalse,
      );
      expect(
        scannerStillRegular(
          const ScannerMarketInfo(
            phase: 'after_close',
            nowEt: '2026-12-03 12:00:00 ET',
          ),
          Duration.zero,
        ),
        isFalse,
      );
      expect(scannerEtDate('2026-12-03 15:57:00 ET'), '2026-12-03');
      expect(scannerEtMinutes('2026-12-03 07:54 ET'), 7 * 60 + 54);
      expect(scannerEtDate('n/a'), isNull);
    });

    test('a quote without the stale flag, or stale, is not a live price', () {
      final batch = {
        'WMT': SymbolQuote.fromJson({'price': 125.0, 'stale': false}),
        'MSFT': SymbolQuote.fromJson({'price': 400.0}),
        'NVDA': SymbolQuote.fromJson({'price': 180.0, 'stale': true}),
        'AMD': SymbolQuote.fromJson({'price': 0, 'stale': false}),
      };
      expect(batch['MSFT']!.staleReported, isFalse);
      expect(batch['WMT']!.staleReported, isTrue);
      expect(scannerFreshQuotePrices(batch), {'WMT': 125.0});
    });

    test('a live price at or under the stop is never READY', () {
      // qualified(): entry 126, stop 122.
      expect(
        scannerBuyBadge(
          rowWithFreshLivePrice(qualified(), price: 122),
          regime: 'sideways',
        ),
        isNull,
      );
      expect(
        scannerBuyBadge(
          rowWithFreshLivePrice(qualified(), price: 118),
          regime: 'sideways',
        ),
        isNull,
      );
      expect(
        scannerBuyBadge(
          rowWithFreshLivePrice(qualified(), price: 122.5),
          regime: 'sideways',
        ),
        ScannerBuyBadge.readyToBuy,
      );
      final noStop = Map<String, dynamic>.from(qualified().raw)..remove('stop');
      expect(
        scannerBuyBadge(
          rowWithFreshLivePrice(ScannerV2Row(noStop), price: 125),
          regime: 'sideways',
        ),
        isNull,
      );
    });

    test('morning run: today pre-open preferred; old and intraday runs rejected',
        () {
      ScannerPastRun run(
        String name,
        String scan, {
        bool? intraday = false,
        bool hasMorning = true,
        String status = 'OK',
      }) =>
          ScannerPastRun(
            runName: name,
            scanTimeEt: scan,
            runStatus: status,
            hasMorning: hasMorning,
            intraday: intraday,
          );
      final runs = [
        run('20261203_1557_intraday', '2026-12-03 15:57 ET', intraday: true),
        run('20261203_1130', '2026-12-03 11:30 ET'),
        run('20261203_0754', '2026-12-03 07:54 ET'),
        run('20261203_0746', '2026-12-03 07:46 ET'),
        run('20261202_0753', '2026-12-02 07:53 ET'),
      ];
      expect(selectMorningRun(runs, '2026-12-03')!.runName, '20261203_0754');
      // No pre-open run today: latest non-intraday run of the day.
      expect(
        selectMorningRun(runs.sublist(0, 2), '2026-12-03')!.runName,
        '20261203_1130',
      );
      expect(selectMorningRun([runs.last], '2026-12-03'), isNull);
      expect(selectMorningRun([runs.first], '2026-12-03'), isNull);
      expect(
        selectMorningRun(
          [run('20261203_0754', '2026-12-03 07:54 ET', intraday: null)],
          '2026-12-03',
        ),
        isNull,
      );
      expect(
        selectMorningRun(
          [run('20261203_0754', '2026-12-03 07:54 ET', hasMorning: false)],
          '2026-12-03',
        ),
        isNull,
      );
      expect(
        selectMorningRun(
          [run('20261203_0754', '2026-12-03 07:54 ET', status: 'FAILED')],
          '2026-12-03',
        ),
        isNull,
      );
    });

    test('morning.json rows: by_symbol QUALIFIED plus watchlist.qualified only',
        () {
      String body({
        String scan = '2026-12-03 07:54 ET',
        Object? intraday = false,
      }) =>
          jsonEncode({
            'run_name': '20261203_0754',
            'scan_time_et': scan,
            'intraday': intraday,
            'success': true,
            'watchlist': {
              'qualified': [
                {'symbol': 'WMT', 'section': 'QUALIFIED', 'entry': 126},
              ],
            },
            'full_market': {'top5': []},
            'by_symbol': {
              'WMT': {'symbol': 'WMT', 'section': 'QUALIFIED', 'entry': 126},
              'FISV': {'section': 'QUALIFIED', 'entry': 60},
              'MSFT': {'symbol': 'MSFT', 'section': 'WATCH', 'status': 'QUALIFIED'},
            },
          });
      final rows = parseMorningRunQualifiedRows(
        body(),
        todayEt: '2026-12-03',
        expectedRun: '20261203_0754',
      );
      expect(rows.map((r) => r.symbol).toList(), ['WMT', 'FISV']);
      expect(rows.every((r) => r.section == 'QUALIFIED'), isTrue);
      expect(
        parseMorningRunQualifiedRows(
          body(scan: '2026-12-02 07:53 ET'),
          todayEt: '2026-12-03',
        ),
        isEmpty,
      );
      expect(
        parseMorningRunQualifiedRows(body(intraday: true), todayEt: '2026-12-03'),
        isEmpty,
      );
      expect(
        parseMorningRunQualifiedRows(body(intraday: null), todayEt: '2026-12-03'),
        isEmpty,
      );
      expect(
        parseMorningRunQualifiedRows(
          body(),
          todayEt: '2026-12-03',
          expectedRun: '20261203_1130',
        ),
        isEmpty,
      );
      expect(
        parseMorningRunQualifiedRows('# morning report', todayEt: '2026-12-03'),
        isEmpty,
      );
      expect(
        parseMorningRunQualifiedRows('{"watchlist": ', todayEt: '2026-12-03'),
        isEmpty,
      );
    });

    test('a saved morning plan is used only for the same ET day and run', () {
      final saved = encodeSavedMorningPlan(
        [qualified()],
        dayEt: '2026-12-02',
        runName: '20261202_0753',
      );
      expect(decodeSavedMorningPlan(saved, todayEt: '2026-12-03'), isEmpty);
      expect(
        decodeSavedMorningPlan(
          saved,
          todayEt: '2026-12-02',
          expectedRun: '20261203_0754',
        ),
        isEmpty,
      );
      expect(
        decodeSavedMorningPlan(
          saved,
          todayEt: '2026-12-02',
          expectedRun: '20261202_0753',
        ).single.symbol,
        'WMT',
      );
      expect(decodeSavedMorningPlan('not json', todayEt: '2026-12-02'), isEmpty);
    });

    test('a deal_capped row never gets a buy badge; a missing flag is false', () {
      final base = rowWithFreshLivePrice(qualified(), price: 125);
      expect(base.dealCapped, isFalse);
      expect(
        scannerBuyBadge(base, regime: 'sideways'),
        ScannerBuyBadge.readyToBuy,
      );
      for (final price in [125.0, 130.0]) {
        final raw = Map<String, dynamic>.from(
          rowWithFreshLivePrice(qualified(), price: price).raw,
        )
          ..['deal_capped'] = true
          ..['deal_note'] = 'cash takeover, upside capped; hand-kept';
        final capped = ScannerV2Row(raw);
        expect(capped.dealCapped, isTrue);
        expect(capped.dealNote, 'cash takeover, upside capped; hand-kept');
        expect(scannerBuyBadge(capped, regime: 'sideways'), isNull);
      }
      // Explicit false, null and odd values: only a boolean true blocks.
      for (final v in [false, null]) {
        final raw = Map<String, dynamic>.from(base.raw)..['deal_capped'] = v;
        expect(ScannerV2Row(raw).dealCapped, isFalse);
      }
      // The web UI's own note key is read too.
      final web = ScannerV2Row({
        ...base.raw,
        'deal_capped': true,
        'deal_capped_note': 'deal-capped (hand-kept list)',
      });
      expect(web.dealNote, 'deal-capped (hand-kept list)');
    });

    test('the morning plan keeps a deal_capped flag seen on the status row', () {
      const flaggedWatch = ScannerV2Row({
        'symbol': 'WMT',
        'section': 'WATCH',
        'score': 57,
        'deal_capped': true,
        'deal_capped_note': 'deal-capped (hand-kept list)',
      });
      final shown = applyMorningQualifiedOverlay(
        status(intraday: true, rows: [flaggedWatch]),
        morningQualified: [qualified()],
        regularSession: true,
        livePrices: const {'WMT': 125},
      );
      final wmt = shown.rows.firstWhere((r) => r.section == 'QUALIFIED');
      expect(wmt.dealCapped, isTrue);
      expect(scannerBuyBadge(wmt, regime: 'sideways'), isNull);
      // Another symbol is untouched.
      final other = applyMorningQualifiedOverlay(
        status(intraday: true, rows: [flaggedWatch]),
        morningQualified: [qualified(symbol: 'MSFT')],
        regularSession: true,
        livePrices: const {'MSFT': 125},
      );
      expect(other.rows.first.dealCapped, isFalse);
      expect(
        scannerBuyBadge(other.rows.first, regime: 'sideways'),
        ScannerBuyBadge.readyToBuy,
      );
    });
  });
}
