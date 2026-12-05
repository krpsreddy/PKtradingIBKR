/// Optional scanner fields. A missing JSON key stays "not in this response"
/// and is never treated as a successful live tick.
class OpportunityFacts {
  const OpportunityFacts({
    this.evaluationPrice,
    this.hasEvaluationPrice = false,
    this.priceSource,
    this.hasPriceSource = false,
    this.priceAsOf,
    this.hasPriceAsOf = false,
    this.rvolLabel,
    this.hasRvolLabel = false,
    this.rvol,
    this.hasRvol = false,
    this.rvolStatus,
    this.hasRvolStatus = false,
    this.vwap,
    this.hasVwap = false,
    this.explicitPrice,
    this.hasExplicitPrice = false,
    this.windowLabel,
    this.hasWindowLabel = false,
    this.dataFreshness,
    this.hasDataFreshness = false,
    this.suppressionLevel,
    this.hasSuppressionLevel = false,
    this.deteriorationLevel,
    this.hasDeteriorationLevel = false,
    this.exclusionReason,
    this.hasExclusionReason = false,
    this.unscoredReason,
    this.hasUnscoredReason = false,
    this.sessionStatus,
    this.hasSessionStatus = false,
    this.insufficientHistory,
    this.incompleteSession,
    this.historical = false,
    this.marketClosed = false,
    this.historyBars,
    this.whyNow = const [],
    this.extraReasons = const [],
  });

  static const empty = OpportunityFacts();

  /// Price used to score the row. Separate from the quote feed.
  final double? evaluationPrice;
  final bool hasEvaluationPrice;
  final String? priceSource;
  final bool hasPriceSource;
  final String? priceAsOf;
  final bool hasPriceAsOf;
  final String? rvolLabel;
  final bool hasRvolLabel;
  final double? rvol;
  final bool hasRvol;
  final String? rvolStatus;
  final bool hasRvolStatus;
  final double? vwap;
  final bool hasVwap;
  final double? explicitPrice;
  final bool hasExplicitPrice;
  final String? windowLabel;
  final bool hasWindowLabel;
  final String? dataFreshness;
  final bool hasDataFreshness;
  final String? suppressionLevel;
  final bool hasSuppressionLevel;
  final String? deteriorationLevel;
  final bool hasDeteriorationLevel;
  final String? exclusionReason;
  final bool hasExclusionReason;
  final String? unscoredReason;
  final bool hasUnscoredReason;
  final String? sessionStatus;
  final bool hasSessionStatus;
  final bool? insufficientHistory;
  final bool? incompleteSession;
  final bool historical;
  final bool marketClosed;
  final int? historyBars;
  final List<String> whyNow;
  final List<String> extraReasons;

  factory OpportunityFacts.fromJson(Map<String, dynamic> j) {
    final vwap = _firstNum(j, const ['vwap', 'liveVwap']);
    final price = _firstNum(j, const ['price', 'lastPrice']);
    final history = _firstInt(j, const ['historyBars', 'completedBars', 'indicatorBars']);
    final historical = _explicitHistorical(j);
    final marketClosed = j['marketClosed'] == true ||
        _upper(j['sessionMode']) == 'CLOSED' ||
        _upper(j['marketStatus']) == 'CLOSED';
    bool? insufficient;
    if (j.containsKey('insufficientHistory')) {
      insufficient = j['insufficientHistory'] == true;
    } else if (_upper(j['historyStatus']) == 'INSUFFICIENT') {
      insufficient = true;
    }
    bool? incomplete;
    if (j.containsKey('incompleteSession')) {
      incomplete = j['incompleteSession'] == true;
    } else if (j.containsKey('sessionComplete')) {
      incomplete = j['sessionComplete'] != true;
    }

    final evaluation = _firstNum(j, const ['evaluationPrice']);
    return OpportunityFacts(
      evaluationPrice: evaluation.value,
      hasEvaluationPrice: evaluation.present,
      priceSource: _str(j['priceSource']),
      hasPriceSource: j.containsKey('priceSource'),
      priceAsOf: _str(j['priceAsOf']),
      hasPriceAsOf: j.containsKey('priceAsOf'),
      rvolLabel: _str(j['rvolLabel']),
      hasRvolLabel: j.containsKey('rvolLabel'),
      rvol: j.containsKey('rvol') ? (j['rvol'] as num?)?.toDouble() : null,
      hasRvol: j.containsKey('rvol'),
      rvolStatus: _str(j['rvolStatus']),
      hasRvolStatus: j.containsKey('rvolStatus'),
      vwap: vwap.value,
      hasVwap: vwap.present,
      explicitPrice: price.value,
      hasExplicitPrice: price.present,
      windowLabel: _str(j['windowLabel']),
      hasWindowLabel: j.containsKey('windowLabel'),
      dataFreshness: _str(j['dataFreshness']),
      hasDataFreshness: j.containsKey('dataFreshness'),
      suppressionLevel: _str(j['suppressionLevel']),
      hasSuppressionLevel: j.containsKey('suppressionLevel'),
      deteriorationLevel: _str(j['deteriorationLevel']),
      hasDeteriorationLevel: j.containsKey('deteriorationLevel'),
      exclusionReason: _str(j['exclusionReason'] ?? j['skipReason'] ?? j['rejectReason']),
      hasExclusionReason: j.containsKey('exclusionReason') ||
          j.containsKey('skipReason') ||
          j.containsKey('rejectReason'),
      unscoredReason: _str(j['unscoredReason'] ?? j['unscored']),
      hasUnscoredReason: j.containsKey('unscoredReason') || j.containsKey('unscored'),
      sessionStatus: _str(j['sessionStatus']),
      hasSessionStatus: j.containsKey('sessionStatus'),
      insufficientHistory: insufficient,
      incompleteSession: incomplete,
      historical: historical,
      marketClosed: marketClosed,
      historyBars: history,
      whyNow: _strings(j['whyNow']),
      extraReasons: [
        ..._strings(j['reasons']),
        ..._strings(j['exclusionReasons']),
        ..._strings(j['unscoredReasons']),
      ],
    );
  }

  /// Scanner-snapshot values win when that payload actually contains the key.
  OpportunityFacts overlay(OpportunityFacts? incoming) {
    if (incoming == null) return this;
    return OpportunityFacts(
      evaluationPrice: incoming.hasEvaluationPrice ? incoming.evaluationPrice : evaluationPrice,
      hasEvaluationPrice: incoming.hasEvaluationPrice || hasEvaluationPrice,
      priceSource: incoming.hasPriceSource ? incoming.priceSource : priceSource,
      hasPriceSource: incoming.hasPriceSource || hasPriceSource,
      priceAsOf: incoming.hasPriceAsOf ? incoming.priceAsOf : priceAsOf,
      hasPriceAsOf: incoming.hasPriceAsOf || hasPriceAsOf,
      rvolLabel: incoming.hasRvolLabel ? incoming.rvolLabel : rvolLabel,
      hasRvolLabel: incoming.hasRvolLabel || hasRvolLabel,
      rvol: incoming.hasRvol ? incoming.rvol : rvol,
      hasRvol: incoming.hasRvol || hasRvol,
      rvolStatus: incoming.hasRvolStatus ? incoming.rvolStatus : rvolStatus,
      hasRvolStatus: incoming.hasRvolStatus || hasRvolStatus,
      vwap: incoming.hasVwap ? incoming.vwap : vwap,
      hasVwap: incoming.hasVwap || hasVwap,
      explicitPrice: incoming.hasExplicitPrice ? incoming.explicitPrice : explicitPrice,
      hasExplicitPrice: incoming.hasExplicitPrice || hasExplicitPrice,
      windowLabel: incoming.hasWindowLabel ? incoming.windowLabel : windowLabel,
      hasWindowLabel: incoming.hasWindowLabel || hasWindowLabel,
      dataFreshness: incoming.hasDataFreshness ? incoming.dataFreshness : dataFreshness,
      hasDataFreshness: incoming.hasDataFreshness || hasDataFreshness,
      suppressionLevel: incoming.hasSuppressionLevel ? incoming.suppressionLevel : suppressionLevel,
      hasSuppressionLevel: incoming.hasSuppressionLevel || hasSuppressionLevel,
      deteriorationLevel:
          incoming.hasDeteriorationLevel ? incoming.deteriorationLevel : deteriorationLevel,
      hasDeteriorationLevel: incoming.hasDeteriorationLevel || hasDeteriorationLevel,
      exclusionReason: incoming.hasExclusionReason ? incoming.exclusionReason : exclusionReason,
      hasExclusionReason: incoming.hasExclusionReason || hasExclusionReason,
      unscoredReason: incoming.hasUnscoredReason ? incoming.unscoredReason : unscoredReason,
      hasUnscoredReason: incoming.hasUnscoredReason || hasUnscoredReason,
      sessionStatus: incoming.hasSessionStatus ? incoming.sessionStatus : sessionStatus,
      hasSessionStatus: incoming.hasSessionStatus || hasSessionStatus,
      insufficientHistory: incoming.insufficientHistory ?? insufficientHistory,
      incompleteSession: incoming.incompleteSession ?? incompleteSession,
      historical: historical || incoming.historical,
      marketClosed: marketClosed || incoming.marketClosed,
      historyBars: incoming.historyBars ?? historyBars,
      whyNow: _union(whyNow, incoming.whyNow),
      extraReasons: _union(extraReasons, incoming.extraReasons),
    );
  }

  OpportunityFacts markHistorical() {
    if (historical) return this;
    return OpportunityFacts(
      evaluationPrice: evaluationPrice,
      hasEvaluationPrice: hasEvaluationPrice,
      priceSource: priceSource,
      hasPriceSource: hasPriceSource,
      priceAsOf: priceAsOf,
      hasPriceAsOf: hasPriceAsOf,
      rvolLabel: rvolLabel,
      hasRvolLabel: hasRvolLabel,
      rvol: rvol,
      hasRvol: hasRvol,
      rvolStatus: rvolStatus,
      hasRvolStatus: hasRvolStatus,
      vwap: vwap,
      hasVwap: hasVwap,
      explicitPrice: explicitPrice,
      hasExplicitPrice: hasExplicitPrice,
      windowLabel: windowLabel,
      hasWindowLabel: hasWindowLabel,
      dataFreshness: dataFreshness,
      hasDataFreshness: hasDataFreshness,
      suppressionLevel: suppressionLevel,
      hasSuppressionLevel: hasSuppressionLevel,
      deteriorationLevel: deteriorationLevel,
      hasDeteriorationLevel: hasDeteriorationLevel,
      exclusionReason: exclusionReason,
      hasExclusionReason: hasExclusionReason,
      unscoredReason: unscoredReason,
      hasUnscoredReason: hasUnscoredReason,
      sessionStatus: sessionStatus,
      hasSessionStatus: hasSessionStatus,
      insufficientHistory: insufficientHistory,
      incompleteSession: incompleteSession,
      historical: true,
      marketClosed: marketClosed,
      historyBars: historyBars,
      whyNow: whyNow,
      extraReasons: extraReasons,
    );
  }
}

class _NumField {
  const _NumField(this.present, this.value);
  final bool present;
  final double? value;
}

_NumField _firstNum(Map<String, dynamic> j, List<String> keys) {
  for (final key in keys) {
    if (!j.containsKey(key)) continue;
    return _NumField(true, (j[key] as num?)?.toDouble());
  }
  return const _NumField(false, null);
}

int? _firstInt(Map<String, dynamic> j, List<String> keys) {
  for (final key in keys) {
    if (!j.containsKey(key)) continue;
    return (j[key] as num?)?.toInt();
  }
  return null;
}

String? _str(dynamic v) {
  if (v == null) return null;
  final s = v.toString().trim();
  return s.isEmpty ? null : s;
}

String _upper(dynamic v) => (v ?? '').toString().trim().toUpperCase();

List<String> _strings(dynamic raw) {
  if (raw is! List) return const [];
  return raw.map((e) => e.toString().trim()).where((s) => s.isNotEmpty).toList();
}

List<String> _union(List<String> a, List<String> b) {
  final out = <String>[];
  for (final s in [...a, ...b]) {
    if (!out.contains(s)) out.add(s);
  }
  return out;
}

bool _explicitHistorical(Map<String, dynamic> j) {
  if (j['historical'] == true || j['asOfResult'] == true || j['asOf'] == true) return true;
  const keys = ['mode', 'resultMode', 'scanMode', 'priceKind', 'dataMode', 'resultType', 'priceSource'];
  for (final key in keys) {
    if (_historicalToken(_upper(j[key]))) return true;
  }
  return false;
}

bool _historicalToken(String token) {
  return token == 'HISTORICAL' ||
      token == 'HISTORICAL_AS_OF' ||
      token == 'AS_OF' ||
      token == 'AS-OF' ||
      token == 'ASOF';
}
