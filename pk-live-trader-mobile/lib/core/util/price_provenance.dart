import '../../models/opportunity_facts.dart';

/// How long a LIVE_TICK bar open may be before the row is STALE.
///
/// The app previously had no numeric price-age threshold. Quote ticks use a
/// separate 8-second `stale` flag. The scanner only emits LIVE_TICK when the
/// bar opened within 10 minutes, so this display uses that same bound.
const Duration livePriceMaxAge = Duration(minutes: 10);

/// Live trader treats the scanner cache as due for refresh after 12 seconds.
const Duration scannerSnapshotMaxAge = Duration(seconds: 12);

enum ProvenanceTone { live, bar, historical, stale, missing, unknown }

enum ScoreTrust { reliable, unavailable }

class ProvenanceView {
  const ProvenanceView({
    required this.badge,
    required this.subtitle,
    required this.tone,
    required this.priceTimeLabel,
    required this.issues,
    required this.reasons,
    required this.scoreTrust,
    required this.marketClosed,
    required this.scannerResponseStale,
    this.quoteTickLabel,
  });

  final String badge;
  final String subtitle;
  final ProvenanceTone tone;
  final String priceTimeLabel;
  final String? quoteTickLabel;
  final List<String> issues;
  final List<String> reasons;
  final ScoreTrust scoreTrust;
  final bool marketClosed;
  final bool scannerResponseStale;

  bool get scoreReliable => scoreTrust == ScoreTrust.reliable;
}

class EasternClock {
  const EasternClock._();

  static const zoneId = 'America/New_York';
  static const zoneLabel = 'ET';

  static bool isDstUtc(DateTime utc) {
    final u = utc.toUtc();
    final start = _nthSunday(u.year, 3, 2);
    final end = _nthSunday(u.year, 11, 1);
    final startUtc = DateTime.utc(u.year, 3, start, 7);
    final endUtc = DateTime.utc(u.year, 11, end, 6);
    return !u.isBefore(startUtc) && u.isBefore(endUtc);
  }

  static DateTime wallFromInstant(DateTime instant) {
    final utc = instant.toUtc();
    final shift = isDstUtc(utc) ? const Duration(hours: -4) : const Duration(hours: -5);
    return utc.add(shift);
  }

  static DateTime? instantFromIso(String? raw) {
    if (raw == null) return null;
    final s = raw.trim();
    if (s.isEmpty) return null;
    final hasZone = s.endsWith('Z') ||
        RegExp(r'[+-]\d{2}:\d{2}$').hasMatch(s) ||
        RegExp(r'[+-]\d{4}$').hasMatch(s);
    if (hasZone) return DateTime.tryParse(s);
    final naive = DateTime.tryParse(s);
    if (naive == null) return null;
    return _easternWallToUtc(naive);
  }

  static String formatInstant(DateTime instant) {
    final w = wallFromInstant(instant);
    return '${_d(w.year, 4)}-${_d(w.month, 2)}-${_d(w.day, 2)} '
        '${_d(w.hour, 2)}:${_d(w.minute, 2)}:${_d(w.second, 2)} '
        '$zoneLabel ($zoneId)';
  }

  static String formatIso(String? raw) {
    final instant = instantFromIso(raw);
    if (instant == null) return 'Price time missing';
    return formatInstant(instant);
  }
}

ProvenanceView resolveOpportunityProvenance({
  required OpportunityFacts facts,
  int? quoteTimestampSeconds,
  bool quoteStale = false,
  bool quotePriceMissing = false,
  bool scannerReceived = false,
  int? scannerGeneratedAtMs,
  bool scannerHasGeneratedAt = false,
  DateTime? now,
}) {
  final clock = now ?? DateTime.now();
  final source = (facts.priceSource ?? '').trim().toUpperCase();
  final asOf = EasternClock.instantFromIso(facts.priceAsOf);
  final age = asOf == null ? null : clock.toUtc().difference(asOf.toUtc());
  final tooOld = age != null && age > livePriceMaxAge;
  final historical = facts.historical;
  final scannerStale = scannerResponseIsStale(
    received: scannerReceived,
    generatedAtMs: scannerGeneratedAtMs,
    hasGeneratedAt: scannerHasGeneratedAt,
    now: clock,
  );

  late final String badge;
  late final String subtitle;
  late final ProvenanceTone tone;

  if (historical) {
    badge = 'HISTORICAL';
    subtitle = 'Historical as-of';
    tone = ProvenanceTone.historical;
  } else if (source == 'LIVE_TICK') {
    if (asOf == null) {
      badge = 'TIME MISSING';
      subtitle = 'Scanner said LIVE_TICK but sent no price time';
      tone = ProvenanceTone.missing;
    } else if (tooOld || _freshnessSaysStale(facts)) {
      badge = 'STALE';
      subtitle = 'Too old to be a current opportunity';
      tone = ProvenanceTone.stale;
    } else {
      badge = 'LIVE';
      subtitle = 'Fresh tick';
      tone = ProvenanceTone.live;
    }
  } else if (source == 'LAST_COMPLETED_BAR') {
    if (asOf == null) {
      badge = 'TIME MISSING';
      subtitle = 'Last completed candle, but the bar time is missing';
      tone = ProvenanceTone.missing;
    } else if (tooOld || _freshnessSaysStale(facts)) {
      badge = 'STALE';
      subtitle = 'Last completed candle is too old';
      tone = ProvenanceTone.stale;
    } else {
      badge = 'LAST COMPLETED BAR';
      subtitle = 'Last completed candle';
      tone = ProvenanceTone.bar;
    }
  } else if (source == 'NONE') {
    badge = 'NO PRICE';
    subtitle = 'Scanner has no price';
    tone = ProvenanceTone.missing;
  } else if (_freshnessSaysStale(facts)) {
    badge = 'STALE';
    subtitle = 'Scanner freshness is ${_freshnessWord(facts)}';
    tone = ProvenanceTone.stale;
  } else if (source.isEmpty && facts.hasPriceSource) {
    badge = 'NO PRICE';
    subtitle = 'Scanner sent no price source';
    tone = ProvenanceTone.missing;
  } else if (source.isEmpty) {
    badge = 'SOURCE UNKNOWN';
    subtitle = 'Price source not in this response';
    tone = ProvenanceTone.unknown;
  } else {
    badge = readableCode(source);
    subtitle = 'Unrecognized price source';
    tone = tooOld ? ProvenanceTone.stale : ProvenanceTone.unknown;
    if (tooOld) {
      badge = 'STALE';
      subtitle = 'Too old to be a current opportunity';
    }
  }

  final issues = <String>[];
  if (source == 'NONE' ||
      (facts.hasPriceSource && source.isEmpty) ||
      _explicitPriceMissing(facts) ||
      _hasCode(facts, const ['NO_PRICE', 'MISSING_PRICE'])) {
    issues.add('Price missing');
  }
  if (quotePriceMissing) issues.add('Quote price missing');
  if (asOf == null) issues.add('Price time missing');
  if (quoteStale) issues.add('Quote delayed');

  final rvolState = _rvolState(facts);
  if (rvolState == _FieldState.missing) issues.add('RVOL missing');
  if (rvolState == _FieldState.absent) issues.add('RVOL not in this response');

  final vwapState = _vwapState(facts);
  if (vwapState == _FieldState.missing) issues.add('VWAP missing');
  if (vwapState == _FieldState.absent) issues.add('VWAP not in this response');

  if (facts.insufficientHistory == true ||
      (facts.historyBars != null && facts.historyBars! < 50) ||
      _hasCode(facts, const ['INSUFFICIENT_HISTORY', 'NOT_ENOUGH_BARS', 'INSUFFICIENT_BARS'])) {
    issues.add('Not enough price history');
  }
  if (facts.incompleteSession == true ||
      _statusIs(facts.sessionStatus, const ['INCOMPLETE', 'PARTIAL']) ||
      _hasCode(facts, const ['INCOMPLETE_SESSION'])) {
    issues.add('Session incomplete');
  }
  final marketClosed = facts.marketClosed ||
      _upper(facts.windowLabel) == 'CLOSED' ||
      _statusIs(facts.sessionStatus, const ['CLOSED']) ||
      _hasCode(facts, const ['MARKET_CLOSED']);
  if (marketClosed) issues.add('Market closed');
  if (scannerStale) issues.add('Scanner response stale');

  final reasons = _reasons(facts);
  final reliable = badge == 'LIVE' || badge == 'LAST COMPLETED BAR';
  final blocked = !reliable ||
      historical ||
      marketClosed ||
      scannerStale ||
      rvolState != _FieldState.present ||
      vwapState != _FieldState.present ||
      issues.contains('Price missing') ||
      issues.contains('Not enough price history') ||
      issues.contains('Session incomplete');

  return ProvenanceView(
    badge: badge,
    subtitle: subtitle,
    tone: tone,
    priceTimeLabel: asOf == null ? 'Price time missing' : EasternClock.formatInstant(asOf),
    quoteTickLabel: _quoteTickLabel(quoteTimestampSeconds),
    issues: issues,
    reasons: reasons,
    scoreTrust: blocked ? ScoreTrust.unavailable : ScoreTrust.reliable,
    marketClosed: marketClosed,
    scannerResponseStale: scannerStale,
  );
}

bool scannerResponseIsStale({
  required bool received,
  required int? generatedAtMs,
  required bool hasGeneratedAt,
  DateTime? now,
}) {
  if (!received) return false;
  if (!hasGeneratedAt || generatedAtMs == null || generatedAtMs <= 0) return true;
  final at = DateTime.fromMillisecondsSinceEpoch(generatedAtMs, isUtc: true);
  final clock = now ?? DateTime.now();
  return clock.toUtc().difference(at.toUtc()) > scannerSnapshotMaxAge;
}

String readableCode(String raw) {
  final key = raw.trim().toUpperCase().replaceAll('-', '_');
  if (key.isEmpty) return raw.trim();
  const known = {
    'WARNING': 'Warning',
    'DOWNGRADE': 'Downgraded',
    'BLOCK': 'Blocked',
    'DETERIORATING': 'Deteriorating',
    'COLLAPSING': 'Collapsing',
    'INSUFFICIENT_HISTORY': 'Not enough price history',
    'NOT_ENOUGH_BARS': 'Not enough price history',
    'INSUFFICIENT_BARS': 'Not enough price history',
    'INCOMPLETE_SESSION': 'Session incomplete',
    'INCOMPLETE': 'Session incomplete',
    'NO_VWAP': 'VWAP missing',
    'MISSING_VWAP': 'VWAP missing',
    'VWAP_MISSING': 'VWAP missing',
    'NO_RVOL': 'RVOL missing',
    'MISSING_RVOL': 'RVOL missing',
    'RVOL_MISSING': 'RVOL missing',
    'NO_PRICE': 'Price missing',
    'MISSING_PRICE': 'Price missing',
    'NO_TIMESTAMP': 'Price time missing',
    'MISSING_TIMESTAMP': 'Price time missing',
    'MARKET_CLOSED': 'Market closed',
    'CLOSED': 'Market closed',
    'LAST_COMPLETED_BAR': 'Last completed bar',
    'LIVE_TICK': 'Live tick',
    'HISTORICAL': 'Historical',
    'HISTORICAL_AS_OF': 'Historical as-of',
    'AS_OF': 'Historical as-of',
  };
  final mapped = known[key];
  if (mapped != null) return mapped;
  if (RegExp(r'^[A-Z0-9_]+$').hasMatch(key)) {
    return key.split('_').where((w) => w.isNotEmpty).map(_cap).join(' ');
  }
  return raw.trim();
}

enum _FieldState { present, missing, absent }

bool _freshnessSaysStale(OpportunityFacts facts) {
  if (!facts.hasDataFreshness) return false;
  final f = _upper(facts.dataFreshness);
  return f == 'STALE' || f == 'DELAYED';
}

String _freshnessWord(OpportunityFacts facts) => _upper(facts.dataFreshness);

bool _explicitPriceMissing(OpportunityFacts facts) {
  if (!facts.hasExplicitPrice) return false;
  final p = facts.explicitPrice;
  return p == null || p.isNaN || p <= 0;
}

_FieldState _rvolState(OpportunityFacts facts) {
  if (facts.hasRvolLabel) {
    final label = (facts.rvolLabel ?? '').trim();
    if (_missingRvolLabel(label)) return _FieldState.missing;
    final n = _parseRvol(label);
    if (n != null) return n > 0 ? _FieldState.present : _FieldState.missing;
    return _FieldState.present;
  }
  if (_hasCode(facts, const ['NO_RVOL', 'MISSING_RVOL', 'RVOL_MISSING'])) {
    return _FieldState.missing;
  }
  if (facts.hasRvol) {
    final n = facts.rvol;
    return (n != null && n > 0) ? _FieldState.present : _FieldState.missing;
  }
  return _FieldState.absent;
}

bool _missingRvolLabel(String label) {
  final t = label.trim().toLowerCase();
  return t.isEmpty ||
      t == '—' ||
      t == '-' ||
      t == 'n/a' ||
      t == 'na' ||
      t == 'none' ||
      t == 'missing' ||
      t == '0' ||
      t == '0.0' ||
      t == '0x' ||
      t == '0.0x';
}

double? _parseRvol(String label) {
  final n = label.replaceAll(RegExp(r'[^0-9.]'), '');
  if (n.isEmpty) return null;
  return double.tryParse(n);
}

_FieldState _vwapState(OpportunityFacts facts) {
  if (_hasCode(facts, const ['NO_VWAP', 'MISSING_VWAP', 'VWAP_MISSING'])) {
    return _FieldState.missing;
  }
  if (!facts.hasVwap) return _FieldState.absent;
  final v = facts.vwap;
  if (v == null || v.isNaN || v <= 0) return _FieldState.missing;
  return _FieldState.present;
}

bool _hasCode(OpportunityFacts facts, List<String> codes) {
  final have = <String>{
    if (facts.exclusionReason != null) _upper(facts.exclusionReason),
    if (facts.unscoredReason != null) _upper(facts.unscoredReason),
    ...facts.extraReasons.map(_upper),
    ...facts.whyNow.map(_upper),
  };
  return codes.any(have.contains);
}

bool _statusIs(String? status, List<String> names) {
  final s = _upper(status);
  return names.contains(s);
}

List<String> _reasons(OpportunityFacts facts) {
  final out = <String>[];
  void add(String label) {
    if (label.isEmpty || out.contains(label)) return;
    out.add(label);
  }

  if (facts.hasSuppressionLevel && !_silent(facts.suppressionLevel)) {
    add('Long suppression: ${readableCode(facts.suppressionLevel!)}');
  }
  if (facts.hasDeteriorationLevel && !_silent(facts.deteriorationLevel)) {
    add('Deterioration: ${readableCode(facts.deteriorationLevel!)}');
  }
  if (facts.hasExclusionReason && facts.exclusionReason != null && !_silent(facts.exclusionReason)) {
    add('Excluded: ${readableCode(facts.exclusionReason!)}');
  }
  if (facts.hasUnscoredReason && facts.unscoredReason != null && !_silent(facts.unscoredReason)) {
    add('Not scored: ${readableCode(facts.unscoredReason!)}');
  }
  for (final code in facts.extraReasons) {
    if (_silent(code) || _isPriceSourceToken(code)) continue;
    add(readableCode(code));
  }
  for (final line in facts.whyNow) {
    if (_looksLikeCode(line) && !_silent(line) && !_isPriceSourceToken(line)) {
      add(readableCode(line));
    }
  }
  return out;
}

bool _silent(String? raw) {
  final k = _upper(raw);
  return k.isEmpty || k == 'NONE' || k == 'HEALTHY' || k == 'NEUTRAL' || k == 'OK' || k == 'FALSE';
}

bool _isPriceSourceToken(String raw) {
  final k = _upper(raw);
  return k == 'LIVE_TICK' || k == 'LAST_COMPLETED_BAR' || k == 'LIVE' || k == 'HISTORICAL';
}

bool _looksLikeCode(String raw) => RegExp(r'^[A-Z][A-Z0-9_]+$').hasMatch(raw.trim());

String? _quoteTickLabel(int? seconds) {
  if (seconds == null || seconds <= 0) return null;
  final instant = DateTime.fromMillisecondsSinceEpoch(seconds * 1000, isUtc: true);
  return 'Quote tick ${EasternClock.formatInstant(instant)}';
}

String _upper(String? v) => (v ?? '').trim().toUpperCase();

String _cap(String w) => w.isEmpty ? w : '${w[0]}${w.substring(1).toLowerCase()}';

String _d(int n, int width) => n.toString().padLeft(width, '0');

int _nthSunday(int year, int month, int n) {
  final first = DateTime.utc(year, month, 1);
  final add = (DateTime.sunday - first.weekday) % 7;
  return 1 + add + (n - 1) * 7;
}

DateTime _easternWallToUtc(DateTime wall) {
  final asUtcFields = DateTime.utc(
    wall.year,
    wall.month,
    wall.day,
    wall.hour,
    wall.minute,
    wall.second,
    wall.millisecond,
  );
  final asEdt = asUtcFields.add(const Duration(hours: 4));
  final asEst = asUtcFields.add(const Duration(hours: 5));
  if (EasternClock.isDstUtc(asEdt)) return asEdt;
  return asEst;
}
