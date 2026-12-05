import 'dart:convert';

import 'quote.dart';

/// Models for the Scanner v2 web UI API. Values are copied from the JSON;
/// missing fields stay absent and are never invented.
class ScannerV2StatusResponse {
  const ScannerV2StatusResponse({
    required this.runner,
    required this.market,
    required this.latest,
    required this.rows,
    required this.pastRuns,
    required this.scorePartLabels,
    this.settings = const ScannerUiApiSettings(),
    this.grokNews = const GrokNewsStatus(),
  });

  final ScannerRunnerStatus runner;
  final ScannerMarketInfo market;
  final ScannerLatest latest;
  final List<ScannerV2Row> rows;
  final List<ScannerPastRun> pastRuns;
  final Map<String, String> scorePartLabels;
  final ScannerUiApiSettings settings;
  final GrokNewsStatus grokNews;

  factory ScannerV2StatusResponse.fromJson(Map<String, dynamic> json) {
    final labelsRaw = json['score_part_labels'];
    final labels = <String, String>{};
    if (labelsRaw is Map) {
      labelsRaw.forEach((k, v) {
        if (v != null) labels[k.toString()] = v.toString();
      });
    }
    return ScannerV2StatusResponse(
      runner: ScannerRunnerStatus.fromJson(
        json['runner'] is Map<String, dynamic>
            ? json['runner'] as Map<String, dynamic>
            : const {},
      ),
      market: ScannerMarketInfo.fromJson(
        json['market'] is Map<String, dynamic>
            ? json['market'] as Map<String, dynamic>
            : const {},
      ),
      latest: ScannerLatest.fromJson(
        json['latest'] is Map<String, dynamic>
            ? json['latest'] as Map<String, dynamic>
            : const {},
      ),
      rows: [
        for (final item
            in (json['rows'] is List ? json['rows'] as List : const []))
          if (item is Map<String, dynamic>) ScannerV2Row(item),
      ],
      pastRuns: [
        for (final item in (json['past_runs'] is List
            ? json['past_runs'] as List
            : const []))
          if (item is Map<String, dynamic>) ScannerPastRun.fromJson(item),
      ],
      scorePartLabels: labels,
      settings: ScannerUiApiSettings.fromJson(
        json['settings'] is Map<String, dynamic>
            ? json['settings'] as Map<String, dynamic>
            : const {},
      ),
      grokNews: GrokNewsStatus.fromJson(
        json['grok_news'] is Map<String, dynamic>
            ? json['grok_news'] as Map<String, dynamic>
            : const {},
      ),
    );
  }

  ScannerV2StatusResponse copyWith({
    ScannerRunnerStatus? runner,
    ScannerMarketInfo? market,
    ScannerLatest? latest,
    List<ScannerV2Row>? rows,
    List<ScannerPastRun>? pastRuns,
    Map<String, String>? scorePartLabels,
    ScannerUiApiSettings? settings,
    GrokNewsStatus? grokNews,
  }) {
    return ScannerV2StatusResponse(
      runner: runner ?? this.runner,
      market: market ?? this.market,
      latest: latest ?? this.latest,
      rows: rows ?? this.rows,
      pastRuns: pastRuns ?? this.pastRuns,
      scorePartLabels: scorePartLabels ?? this.scorePartLabels,
      settings: settings ?? this.settings,
      grokNews: grokNews ?? this.grokNews,
    );
  }
}

/// Result identity for display updates: ignores clocks that change every poll
/// (market.now_et, runner.elapsed_s, log tail, grok age hours).
String scannerResultsFingerprint(ScannerV2StatusResponse s) {
  final c = s.latest.counts;
  final meta = s.latest.meta;
  final grok = s.grokNews;
  final first =
      s.rows.isEmpty ? '' : '${s.rows.first.symbol}:${s.rows.first.score}';
  final last =
      s.rows.length < 2 ? '' : '${s.rows.last.symbol}:${s.rows.last.score}';
  return [
    s.runner.state,
    s.runner.startedEt,
    s.runner.finishedEt,
    s.runner.exitCode,
    s.runner.error,
    s.latest.available,
    s.latest.exists,
    meta['run_name'],
    meta['scan_time_et'],
    c.qualified,
    c.watch,
    c.demotedFiltered,
    c.waitForPullback,
    c.breakoutExtended,
    c.watchlistNames,
    s.settings.grokNewsCheck,
    grok.enabled,
    grok.runId,
    grok.nResults,
    grok.ageWarning,
    s.market.phase,
    s.rows.length,
    first,
    last,
  ].join('|');
}

bool scannerStatusSameResults(
    ScannerV2StatusResponse a, ScannerV2StatusResponse b) {
  return scannerResultsFingerprint(a) == scannerResultsFingerprint(b);
}

bool scannerStatusSameProgress(
    ScannerV2StatusResponse a, ScannerV2StatusResponse b) {
  return a.runner.state == b.runner.state &&
      a.runner.statusLabel == b.runner.statusLabel &&
      a.runner.elapsedS == b.runner.elapsedS &&
      a.runner.finishedEt == b.runner.finishedEt;
}

/// Mirrors GET/POST /api/settings. Default is off.
class ScannerUiApiSettings {
  const ScannerUiApiSettings({this.grokNewsCheck = false});

  final bool grokNewsCheck;

  factory ScannerUiApiSettings.fromJson(Map<String, dynamic> json) {
    return ScannerUiApiSettings(
      grokNewsCheck: json['grok_news_check'] == true,
    );
  }
}

/// Catalyst join payload from GET /api/status. Display only; no Grok calls.
class GrokNewsStatus {
  const GrokNewsStatus({
    this.enabled = false,
    this.available = false,
    this.message,
    this.runId,
    this.signalTsEt,
    this.signalTsUtc,
    this.nResults,
    this.ageHours,
    this.ageWarning = false,
    this.ageWarningReasons = const [],
    this.sessionPhase,
  });

  final bool enabled;
  final bool available;
  final String? message;
  final String? runId;
  final String? signalTsEt;
  final String? signalTsUtc;
  final int? nResults;
  final num? ageHours;
  final bool ageWarning;
  final List<String> ageWarningReasons;
  final String? sessionPhase;

  factory GrokNewsStatus.fromJson(Map<String, dynamic> json) {
    return GrokNewsStatus(
      enabled: json['enabled'] == true,
      available: json['available'] == true,
      message: _str(json['message']),
      runId: _str(json['run_id']),
      signalTsEt: _str(json['signal_ts_et']),
      signalTsUtc: _str(json['signal_ts_utc']),
      nResults: _int(json['n_results']),
      ageHours: json['age_hours'] is num ? json['age_hours'] as num : null,
      ageWarning: json['age_warning'] == true,
      ageWarningReasons: [
        for (final r in (json['age_warning_reasons'] is List
            ? json['age_warning_reasons'] as List
            : const []))
          r.toString(),
      ],
      sessionPhase: _str(json['session_phase']),
    );
  }

  /// Banner copy matching the web UI.
  String? get bannerText {
    if (!enabled) return null;
    if (!available) return message ?? 'No Grok news data';
    final bits = <String>[];
    if (runId != null) bits.add('Catalyst run $runId');
    if (signalTsEt != null) {
      bits.add(signalTsEt!);
    } else if (signalTsUtc != null) {
      bits.add(signalTsUtc!);
    }
    if (nResults != null) bits.add('$nResults name(s)');
    if (ageHours != null) bits.add('age ${ageHours}h');
    var text = bits.join('  ·  ');
    if (ageWarning) {
      final reasons = ageWarningReasons.join('; ');
      text +=
          '  —  Warning: ${reasons.isNotEmpty ? reasons : 'catalyst run may be stale'}';
    }
    return text.isEmpty ? null : text;
  }
}

class ScannerRunnerStatus {
  const ScannerRunnerStatus({
    required this.state,
    required this.statusLabel,
    this.startedEt,
    this.finishedEt,
    this.exitCode,
    this.error,
    this.intraday,
    this.elapsedS,
    this.logTail = const [],
  });

  final String state;
  final String statusLabel;
  final String? startedEt;
  final String? finishedEt;
  final int? exitCode;
  final String? error;
  final bool? intraday;
  final num? elapsedS;
  final List<String> logTail;

  bool get isRunning => state == 'running';
  bool get isFailed => state == 'failed';
  bool get isCompleted => state == 'completed';

  factory ScannerRunnerStatus.fromJson(Map<String, dynamic> json) {
    final state = (json['state'] ?? 'idle').toString();
    final label = json['status_label']?.toString();
    return ScannerRunnerStatus(
      state: state,
      statusLabel: (label != null && label.isNotEmpty)
          ? label
          : (state == 'idle' ? 'Ready' : state),
      startedEt: _str(json['started_et']),
      finishedEt: _str(json['finished_et']),
      exitCode: _int(json['exit_code']),
      error: _str(json['error']),
      intraday: json['intraday'] is bool ? json['intraday'] as bool : null,
      elapsedS: json['elapsed_s'] is num ? json['elapsed_s'] as num : null,
      logTail: [
        for (final line
            in (json['log_tail'] is List ? json['log_tail'] as List : const []))
          line.toString(),
      ],
    );
  }
}

class ScannerMarketInfo {
  const ScannerMarketInfo({
    this.nowEt,
    this.phase,
    this.intradayWillBeUsed,
  });

  final String? nowEt;
  final String? phase;
  final bool? intradayWillBeUsed;

  factory ScannerMarketInfo.fromJson(Map<String, dynamic> json) {
    return ScannerMarketInfo(
      nowEt: _str(json['now_et']),
      phase: _str(json['phase']),
      intradayWillBeUsed: json['intraday_will_be_used'] is bool
          ? json['intraday_will_be_used'] as bool
          : null,
    );
  }
}

class ScannerLatest {
  const ScannerLatest({
    required this.exists,
    required this.available,
    this.banner,
    this.reason,
    this.meta = const {},
    this.counts = const ScannerCounts(),
  });

  final bool exists;
  final bool available;
  final String? banner;
  final String? reason;
  final Map<String, dynamic> meta;
  final ScannerCounts counts;

  String? get scanTimeEt => _str(meta['scan_time_et']);

  factory ScannerLatest.fromJson(Map<String, dynamic> json) {
    return ScannerLatest(
      exists: json['exists'] == true,
      available: json['available'] == true,
      banner: _str(json['banner']),
      reason: _str(json['reason']),
      meta: json['meta'] is Map<String, dynamic>
          ? Map<String, dynamic>.from(json['meta'] as Map<String, dynamic>)
          : const {},
      counts: ScannerCounts.fromJson(
        json['counts'] is Map<String, dynamic>
            ? json['counts'] as Map<String, dynamic>
            : const {},
      ),
    );
  }

  ScannerLatest copyWith({
    Map<String, dynamic>? meta,
    ScannerCounts? counts,
  }) {
    return ScannerLatest(
      exists: exists,
      available: available,
      banner: banner,
      reason: reason,
      meta: meta ?? this.meta,
      counts: counts ?? this.counts,
    );
  }
}

class ScannerCounts {
  const ScannerCounts({
    this.qualified,
    this.watch,
    this.demotedFiltered,
    this.waitForPullback,
    this.breakoutExtended,
    this.watchlistNames,
  });

  final int? qualified;
  final int? watch;
  final int? demotedFiltered;
  final int? waitForPullback;
  final int? breakoutExtended;
  final int? watchlistNames;

  factory ScannerCounts.fromJson(Map<String, dynamic> json) {
    return ScannerCounts(
      qualified: _int(json['qualified']),
      watch: _int(json['watch']),
      demotedFiltered: _int(json['demoted_filtered']),
      waitForPullback: _int(json['wait_for_pullback']),
      breakoutExtended: _int(json['breakout_extended']),
      watchlistNames: _int(json['watchlist_names']),
    );
  }

  ScannerCounts copyWith({int? qualified}) {
    return ScannerCounts(
      qualified: qualified ?? this.qualified,
      watch: watch,
      demotedFiltered: demotedFiltered,
      waitForPullback: waitForPullback,
      breakoutExtended: breakoutExtended,
      watchlistNames: watchlistNames,
    );
  }
}

class ScannerPastRun {
  const ScannerPastRun({
    required this.runName,
    this.scanTimeEt,
    this.mtimeEt,
    this.runStatus,
    this.hasMorning = false,
    this.intraday,
  });

  final String runName;
  final String? scanTimeEt;
  final String? mtimeEt;
  final String? runStatus;
  final bool hasMorning;
  final bool? intraday;

  factory ScannerPastRun.fromJson(Map<String, dynamic> json) {
    return ScannerPastRun(
      runName: (json['run_name'] ?? '').toString(),
      scanTimeEt: _str(json['scan_time_et']),
      mtimeEt: _str(json['mtime_et']),
      runStatus: _str(json['run_status']),
      hasMorning: json['has_morning'] == true,
      intraday: json['intraday'] is bool ? json['intraday'] as bool : null,
    );
  }
}

/// One result row. [raw] is the API object; only present keys are shown.
class ScannerV2Row {
  const ScannerV2Row(this.raw);

  final Map<String, dynamic> raw;

  String get symbol => (raw['symbol'] ?? '').toString();
  String? get pattern => _str(field('pattern'));
  dynamic get score => field('score');
  dynamic get entry => field('entry');
  dynamic get stop => field('stop');
  dynamic get target => field('t1');
  String? get section => _str(raw['section']);
  bool get inWatchlist => raw['in_watchlist'] == true;

  /// Hand-kept deal-capped / cash-takeover flag from the scanner (`deal_capped`).
  /// Missing means false. The web UI may also send the note as
  /// `deal_capped_note`.
  bool get dealCapped => raw['deal_capped'] == true;
  String? get dealNote => _str(raw['deal_note']) ?? _str(raw['deal_capped_note']);
  String? get company => _str(raw['company']);

  /// Present only when the Grok news check is on and this symbol was joined.
  Map<String, dynamic>? get grokNews {
    final v = raw['grok_news'];
    if (v is Map<String, dynamic>) return v;
    if (v is Map) return Map<String, dynamic>.from(v);
    return null;
  }

  String? get grokNewsLabel {
    final g = grokNews;
    if (g == null) return null;
    return _str(g['decision']) ?? _str(g['catalyst_label']);
  }

  bool? get grokNewsVerified {
    final g = grokNews;
    if (g == null) return null;
    final v = g['catalyst_verified'];
    if (v is bool) return v;
    return null;
  }

  /// Look up an existing field on the morning row, then `from_matches`.
  dynamic field(String name) {
    final v = raw[name];
    if (v != null && v != '') return v;
    final extra = raw['from_matches'];
    if (extra is Map && extra[name] != null && extra[name] != '') {
      return extra[name];
    }
    return null;
  }
}

List<ScannerV2Row> filterScannerRows(
  List<ScannerV2Row> rows, {
  String symbolQuery = '',
  String category = '',
}) {
  final q = symbolQuery.trim().toUpperCase();
  return [
    for (final row in rows)
      if ((q.isEmpty || row.symbol.toUpperCase().contains(q)) &&
          (category.isEmpty ||
              (category == '__watchlist__' && row.inWatchlist) ||
              (category != '__watchlist__' && (row.section ?? '') == category)))
        row,
  ];
}

List<String> uniqueSections(List<ScannerV2Row> rows) {
  final seen = <String>{};
  final out = <String>[];
  for (final row in rows) {
    final sec = row.section ?? '';
    if (sec.isNotEmpty && seen.add(sec)) out.add(sec);
  }
  out.sort();
  return out;
}

/// Official result groups, shown in this order. Other sections follow in
/// first-seen order. Sorting here is display-only and does not change ranks.
const kScannerPrimarySections = [
  'QUALIFIED',
  'WATCH',
  'WAIT FOR PULLBACK',
  'BREAKOUT / EXTENDED',
  'DEMOTED / FILTERED',
];

const kScannerGroupTopN = 10;

/// Numeric score for display sorting; non-numeric values are treated as missing.
double? scannerScoreValue(dynamic v) {
  if (v is num && v.isFinite) return v.toDouble();
  if (v is String) return double.tryParse(v);
  return null;
}

String scannerSectionTitle(String section) {
  return switch (section) {
    'QUALIFIED' => 'Qualified',
    'WATCH' => 'Watch',
    'WAIT FOR PULLBACK' => 'Wait for pullback',
    'BREAKOUT / EXTENDED' => 'Breakout / extended',
    'DEMOTED / FILTERED' => 'Demoted',
    '' => 'Ungrouped',
    _ => section,
  };
}

/// One section's rows, already sorted by score descending (best first).
class ScannerSectionGroup {
  const ScannerSectionGroup({required this.section, required this.rows});

  final String section;
  final List<ScannerV2Row> rows;

  /// Full group size; use this in headers even when the list is truncated.
  int get total => rows.length;

  List<ScannerV2Row> visibleRows({
    required bool showAll,
    int topN = kScannerGroupTopN,
  }) {
    if (showAll || rows.length <= topN) return rows;
    return rows.sublist(0, topN);
  }
}

/// Groups [rows] by section and sorts each group by score descending.
/// In Qualified, READY TO BUY is first, then WAIT FOR ENTRY, then the rest
/// (PRICE NOT LIVE and unbadged; each bucket still score-desc). [regime]
/// is required for those badges.
/// Ties and missing scores keep their original relative order (nulls last).
List<ScannerSectionGroup> groupScannerRowsBySection(
  List<ScannerV2Row> rows, {
  String? regime,
}) {
  final buckets = <String, List<(int, ScannerV2Row)>>{};
  final extraOrder = <String>[];
  for (var i = 0; i < rows.length; i++) {
    final row = rows[i];
    final sec = row.section ?? '';
    if (!buckets.containsKey(sec)) {
      buckets[sec] = [];
      if (!kScannerPrimarySections.contains(sec) && sec.isNotEmpty) {
        extraOrder.add(sec);
      } else if (sec.isEmpty) {
        extraOrder.add(sec);
      }
    }
    buckets[sec]!.add((i, row));
  }

  final order = <String>[
    for (final sec in kScannerPrimarySections)
      if (buckets.containsKey(sec)) sec,
    ...extraOrder,
  ];

  return [
    for (final sec in order)
      ScannerSectionGroup(
        section: sec,
        rows: sec == 'QUALIFIED'
            ? _sortQualified(buckets[sec]!, regime: regime)
            : _sortByScoreDesc(buckets[sec]!),
      ),
  ];
}

int _compareScoreDesc((int, ScannerV2Row) a, (int, ScannerV2Row) b) {
  final sa = scannerScoreValue(a.$2.score);
  final sb = scannerScoreValue(b.$2.score);
  if (sa == null && sb == null) return a.$1.compareTo(b.$1);
  if (sa == null) return 1;
  if (sb == null) return -1;
  final cmp = sb.compareTo(sa);
  if (cmp != 0) return cmp;
  return a.$1.compareTo(b.$1);
}

List<ScannerV2Row> _sortByScoreDesc(List<(int, ScannerV2Row)> indexed) {
  final copy = [...indexed];
  copy.sort(_compareScoreDesc);
  return [for (final item in copy) item.$2];
}

List<ScannerV2Row> _sortQualified(
  List<(int, ScannerV2Row)> indexed, {
  String? regime,
}) {
  int rank(ScannerV2Row row) {
    return switch (scannerBuyBadge(row, regime: regime)) {
      ScannerBuyBadge.readyToBuy => 0,
      ScannerBuyBadge.waitForEntry => 1,
      // PRICE NOT LIVE and unbadged names stay in the "rest" bucket.
      ScannerBuyBadge.priceNotLive || null => 2,
    };
  }

  final copy = [...indexed];
  copy.sort((a, b) {
    final cr = rank(a.$2).compareTo(rank(b.$2));
    if (cr != 0) return cr;
    return _compareScoreDesc(a, b);
  });
  return [for (final item in copy) item.$2];
}

/// Display-only buy hint. Never shown unless every required field is present.
enum ScannerBuyBadge { readyToBuy, waitForEntry, priceNotLive }

extension ScannerBuyBadgeLabel on ScannerBuyBadge {
  String get label => switch (this) {
        ScannerBuyBadge.readyToBuy => 'READY TO BUY',
        ScannerBuyBadge.waitForEntry => 'WAIT FOR ENTRY',
        ScannerBuyBadge.priceNotLive => 'PRICE NOT LIVE',
      };
}

/// Prefer a live quote when present; otherwise fall back to price_close.
double? scannerLivePrice(ScannerV2Row row) {
  return scannerScoreValue(row.field('live')) ??
      scannerScoreValue(row.field('price_close'));
}

/// True only for the scanner's LIVE regular-session status. DELAYED,
/// PREVIOUS CLOSE, NOT VERIFIED, and a missing status all fail closed.
bool scannerPriceIsLiveRegularSession(ScannerV2Row row) {
  final s = _str(row.field('price_status'));
  if (s == null) return false;
  return s.trim().toUpperCase() == 'LIVE';
}

/// Compact row subtitle: PROMISING-UNCONFIRMED / price_status when present.
String? scannerRowStatusLine(ScannerV2Row row) {
  final label = _str(row.field('label')) ??
      _str(row.field('status')) ??
      _str(row.field('label_text'));
  final priceStatus = _str(row.field('price_status'));
  if (label == null && priceStatus == null) return null;
  if (label == null) return priceStatus;
  if (priceStatus == null) return label;
  if (label == priceStatus) return label;
  return '$label · $priceStatus';
}

/// True only for explicit bear / bearish regime labels.
bool scannerRegimeIsBearish(String? regime) {
  if (regime == null) return false;
  final r = regime.trim().toLowerCase();
  return r == 'bear' || r == 'bearish' || r.startsWith('bear');
}

bool _earningsHoldOk(ScannerV2Row row) {
  // crosses_hold must be explicitly false; a missing flag fails closed.
  if (row.field('crosses_hold') != false) return false;
  // earnings_status must be present to treat the earnings check as complete.
  return _str(row.field('earnings_status')) != null;
}

/// rr1 to T1 must be present and at least 2.
bool scannerRewardToT1Ok(ScannerV2Row row) {
  final rr1 = scannerScoreValue(row.field('rr1'));
  return rr1 != null && rr1 >= 2;
}

/// Stop at least 1% below entry, and T1 at least 2% above entry.
bool scannerStopAndTargetOk(ScannerV2Row row) {
  final entry = scannerScoreValue(row.entry);
  final stop = scannerScoreValue(row.stop);
  final t1 = scannerScoreValue(row.target);
  if (entry == null || stop == null || t1 == null || entry == 0) return false;
  final span = entry.abs();
  if ((entry - stop) / span < 0.01) return false;
  if ((t1 - entry) / span < 0.02) return false;
  return true;
}

/// Qualified-only badge from existing row fields and the scan's market regime.
/// READY TO BUY requires a LIVE regular-session quote at or under entry,
/// rr1 >= 2, stop at least 1% below entry, and T1 at least 2% above entry.
/// A live quote above entry (with the other gates) is WAIT FOR ENTRY.
/// If those plan gates pass but the quote is not LIVE, the badge is
/// PRICE NOT LIVE. Missing fields or a bearish/unknown regime return null.
ScannerBuyBadge? scannerBuyBadge(ScannerV2Row row, {String? regime}) {
  if ((row.section ?? '') != 'QUALIFIED') return null;
  // Deal-capped / takeover names have capped upside: never READY or WAIT.
  if (row.dealCapped) return null;
  if (regime == null || regime.trim().isEmpty) return null;
  if (scannerRegimeIsBearish(regime)) return null;
  if (row.field('chasing') != false) return null;
  if (!_earningsHoldOk(row)) return null;
  if (!scannerRewardToT1Ok(row)) return null;
  if (!scannerStopAndTargetOk(row)) return null;
  final price = scannerLivePrice(row);
  final entry = scannerScoreValue(row.entry);
  if (price == null || entry == null) return null;
  if (!scannerPriceIsLiveRegularSession(row)) {
    return ScannerBuyBadge.priceNotLive;
  }
  // A live price at or under the stop has broken the plan: never READY.
  // A missing stop fails closed.
  final stop = scannerScoreValue(row.stop);
  if (stop == null || price <= stop) return null;
  if (price <= entry) return ScannerBuyBadge.readyToBuy;
  return ScannerBuyBadge.waitForEntry;
}

/// Regular session from the scanner UI's live clock (/api/status `market`).
/// Uses `market.phase`; falls back to `intraday_will_be_used` only when the
/// phase is missing. Missing data is not regular (fail closed). The latest
/// run's `meta.intraday` is ignored on purpose: it stays true after the close.
bool scannerRegularSession(ScannerMarketInfo market) {
  final phase = market.phase?.trim().toLowerCase();
  if (phase != null && phase.isNotEmpty) return phase == 'regular';
  return market.intradayWillBeUsed == true;
}

bool scannerLatestIsIntraday(Map<String, dynamic> meta) =>
    meta['intraday'] == true;

final RegExp _etStamp =
    RegExp(r'^\s*(\d{4})-(\d{2})-(\d{2})(?:[ T](\d{2}):(\d{2}))?');

/// `YYYY-MM-DD` from an ET stamp such as "2026-12-03 15:57:00 ET".
/// Null when the text does not start with a date.
String? scannerEtDate(String? stamp) {
  if (stamp == null) return null;
  final m = _etStamp.firstMatch(stamp);
  if (m == null) return null;
  return '${m.group(1)}-${m.group(2)}-${m.group(3)}';
}

/// Minutes after midnight ET from the same kind of stamp; null without a time.
int? scannerEtMinutes(String? stamp) {
  if (stamp == null) return null;
  final m = _etStamp.firstMatch(stamp);
  if (m == null || m.group(4) == null || m.group(5) == null) return null;
  final h = int.parse(m.group(4)!);
  final min = int.parse(m.group(5)!);
  if (h > 23 || min > 59) return null;
  return h * 60 + min;
}

const int scannerRegularOpenMinutesEt = 9 * 60 + 30;
const int scannerRegularCloseMinutesEt = 16 * 60;

/// Regular session, re-checked against the clock since the status was read:
/// [market] must say regular, its `now_et` must parse, and `now_et` plus
/// [sinceFetch] must still be inside 09:30-16:00 ET. So a quote timer cannot
/// keep marking prices LIVE past the close on an old status. Fail closed.
bool scannerStillRegular(ScannerMarketInfo market, Duration sinceFetch) {
  if (!scannerRegularSession(market)) return false;
  if (sinceFetch.isNegative) return false;
  final start = scannerEtMinutes(market.nowEt);
  if (start == null) return false;
  final nowMinutes = start + sinceFetch.inSeconds ~/ 60;
  return nowMinutes >= scannerRegularOpenMinutesEt &&
      nowMinutes < scannerRegularCloseMinutesEt;
}

/// Usable prices from /api/quotes for the READY overlay. A quote counts only
/// when the backend reported `stale: false` and a positive, finite price.
/// A quote without the stale flag counts as stale.
Map<String, double> scannerFreshQuotePrices(QuoteBatch batch) {
  final out = <String, double>{};
  batch.forEach((symbol, quote) {
    if (!quote.staleReported || quote.stale) return;
    final price = quote.price;
    if (!price.isFinite || price <= 0) return;
    final key = symbol.trim().toUpperCase();
    if (key.isEmpty) return;
    out[key] = price;
  });
  return out;
}

/// Copy a Qualified row with a fresh regular-session price. A missing or
/// non-positive price leaves the row unchanged, so the badge stays fail-closed.
ScannerV2Row rowWithFreshLivePrice(
  ScannerV2Row row, {
  required double? price,
}) {
  if ((row.section ?? '') != 'QUALIFIED') return row;
  if (price == null || price <= 0 || !price.isFinite) return row;
  final raw = Map<String, dynamic>.from(row.raw);
  raw['live'] = price;
  raw['price_status'] = 'LIVE';
  return ScannerV2Row(raw);
}

/// During the regular session, keep the morning Qualified rows and lay fresh
/// prices on them. An intraday status has no Qualified rows, so those morning
/// rows are inserted and the Qualified count follows them. Other sections stay
/// on the latest run. No price is invented.
ScannerV2StatusResponse applyMorningQualifiedOverlay(
  ScannerV2StatusResponse status, {
  required List<ScannerV2Row> morningQualified,
  required bool regularSession,
  required Map<String, double> livePrices,
}) {
  if (!regularSession || morningQualified.isEmpty) return status;
  // The morning file may predate the deal_capped field. Keep any flag the
  // server already put on the same symbol in the latest status rows.
  final flagged = <String, ScannerV2Row>{
    for (final row in status.rows)
      if (row.dealCapped) row.symbol.trim().toUpperCase(): row,
  };
  final overlaid = [
    for (final row in morningQualified)
      rowWithFreshLivePrice(
        _withDealFlag(row, flagged[row.symbol.trim().toUpperCase()]),
        price: livePrices[row.symbol.trim().toUpperCase()],
      ),
  ];
  if (!scannerLatestIsIntraday(status.latest.meta)) {
    final bySymbol = {
      for (final row in overlaid) row.symbol.trim().toUpperCase(): row,
    };
    return status.copyWith(
      rows: [
        for (final row in status.rows)
          bySymbol[row.symbol.trim().toUpperCase()] ?? row,
      ],
    );
  }
  final rest = [
    for (final row in status.rows)
      if ((row.section ?? '') != 'QUALIFIED') row,
  ];
  return status.copyWith(
    rows: [...overlaid, ...rest],
    latest: status.latest.copyWith(
      counts: status.latest.counts.copyWith(qualified: overlaid.length),
    ),
  );
}

ScannerV2Row _withDealFlag(ScannerV2Row row, ScannerV2Row? flagged) {
  if (flagged == null || row.dealCapped) return row;
  final raw = Map<String, dynamic>.from(row.raw);
  raw['deal_capped'] = true;
  final note = flagged.dealNote;
  if (note != null) raw['deal_note'] = note;
  return ScannerV2Row(raw);
}

/// Today's morning (non-intraday) run to read the Qualified plan from.
/// Only runs dated [todayEt] (from `scan_time_et`), with a morning.json,
/// `run_status` OK, `intraday` explicitly false and no "intraday" in the name.
/// Prefers the latest run scanned before 09:30 ET; otherwise the latest
/// non-intraday run of the day. Null when none qualifies.
ScannerPastRun? selectMorningRun(List<ScannerPastRun> runs, String todayEt) {
  final candidates = [
    for (final run in runs)
      if (run.runName.trim().isNotEmpty &&
          !run.runName.toLowerCase().contains('intraday') &&
          run.hasMorning &&
          run.intraday == false &&
          (run.runStatus ?? '').trim().toUpperCase() == 'OK' &&
          scannerEtDate(run.scanTimeEt) == todayEt &&
          scannerEtMinutes(run.scanTimeEt) != null)
        run,
  ];
  if (candidates.isEmpty) return null;
  int minutes(ScannerPastRun r) => scannerEtMinutes(r.scanTimeEt)!;
  candidates.sort((a, b) => minutes(b).compareTo(minutes(a)));
  for (final run in candidates) {
    if (minutes(run) < scannerRegularOpenMinutesEt) return run;
  }
  return candidates.first;
}

/// Qualified rows from a run's morning.json (GET `/raw/run/RUN/morning.json`).
/// The file must be a successful, non-intraday run dated [todayEt] (and named
/// [expectedRun] when given). Rows come from `watchlist.qualified` and from
/// `by_symbol` entries, and each must say `section` QUALIFIED. Anything else,
/// or any parse error, returns an empty list (fail closed).
List<ScannerV2Row> parseMorningRunQualifiedRows(
  String body, {
  required String todayEt,
  String? expectedRun,
}) {
  try {
    final trimmed = body.trim();
    if (trimmed.isEmpty || trimmed[0] != '{') return const [];
    final decoded = jsonDecode(trimmed);
    if (decoded is! Map) return const [];
    final map = Map<String, dynamic>.from(decoded);
    if (map['intraday'] != false) return const [];
    if (map['success'] == false) return const [];
    if (scannerEtDate(_str(map['scan_time_et'])) != todayEt) return const [];
    final runName = _str(map['run_name']);
    if (expectedRun != null && runName != null && runName != expectedRun) {
      return const [];
    }
    final out = <ScannerV2Row>[];
    final seen = <String>{};
    void add(dynamic raw, {String? symbolKey}) {
      if (raw is! Map) return;
      final row = Map<String, dynamic>.from(raw);
      if (symbolKey != null) row.putIfAbsent('symbol', () => symbolKey);
      if (_canonicalSection(_str(row['section'])) != 'QUALIFIED') return;
      final symbol = (row['symbol'] ?? '').toString().trim().toUpperCase();
      if (symbol.isEmpty || !seen.add(symbol)) return;
      row['section'] = 'QUALIFIED';
      out.add(ScannerV2Row(row));
    }

    final watchlist = map['watchlist'];
    if (watchlist is Map) {
      final qualified = watchlist['qualified'];
      if (qualified is List) {
        for (final item in qualified) {
          add(item);
        }
      }
    }
    final bySymbol = map['by_symbol'];
    if (bySymbol is Map) {
      bySymbol.forEach((key, value) => add(value, symbolKey: key.toString()));
    }
    return out;
  } catch (_) {
    return const [];
  }
}

/// JSON kept on the phone: the morning plan for one ET day and run.
String encodeSavedMorningPlan(
  List<ScannerV2Row> rows, {
  required String dayEt,
  required String? runName,
}) {
  return jsonEncode({
    'day': dayEt,
    'run': runName,
    'rows': [for (final row in rows) row.raw],
  });
}

/// Rows saved on the phone, only when saved for [todayEt] (and for
/// [expectedRun] when given) and each row is QUALIFIED. Otherwise empty.
List<ScannerV2Row> decodeSavedMorningPlan(
  String? raw, {
  required String todayEt,
  String? expectedRun,
}) {
  if (raw == null || raw.isEmpty) return const [];
  try {
    final decoded = jsonDecode(raw);
    if (decoded is! Map) return const [];
    if (decoded['day'] != todayEt) return const [];
    if (expectedRun != null && decoded['run'] != expectedRun) return const [];
    final rows = decoded['rows'];
    if (rows is! List) return const [];
    final out = <ScannerV2Row>[];
    for (final item in rows) {
      if (item is! Map) continue;
      final row = Map<String, dynamic>.from(item);
      if (_canonicalSection(_str(row['section'])) != 'QUALIFIED') continue;
      if ((row['symbol'] ?? '').toString().trim().isEmpty) continue;
      out.add(ScannerV2Row(row));
    }
    return out;
  } catch (_) {
    return const [];
  }
}

String? _canonicalSection(String? raw) {
  if (raw == null) return null;
  final s = raw.trim().toUpperCase().replaceAll('_', ' ');
  return switch (s) {
    'QUALIFIED' => 'QUALIFIED',
    'WATCH' => 'WATCH',
    'WAIT FOR PULLBACK' => 'WAIT FOR PULLBACK',
    'BREAKOUT / EXTENDED' || 'BREAKOUT EXTENDED' => 'BREAKOUT / EXTENDED',
    'DEMOTED / FILTERED' || 'DEMOTED' || 'DEMOTED FILTERED' =>
      'DEMOTED / FILTERED',
    _ => null,
  };
}

/// Display helper matching the web UI: integers as-is, otherwise 2 decimals.
String formatScannerValue(dynamic v) {
  if (v == null || v == '') return '—';
  if (v is num && v.isFinite) {
    if (v is int || v == v.roundToDouble()) return v.round().toString();
    return ((v * 100).round() / 100).toString();
  }
  return v.toString();
}

String? _str(dynamic v) {
  if (v == null) return null;
  final s = v.toString();
  return s.isEmpty ? null : s;
}

int? _int(dynamic v) {
  if (v is int) return v;
  if (v is num) return v.toInt();
  return null;
}
