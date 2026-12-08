// Cross-strategy read models (backend: /api/portfolio/*, /api/strategies/health, /api/strategies/{id}/trades).
// Display only: all numbers come from the backend; nothing here evaluates strategy rules.

import 'strategy_dashboard.dart';

const String kIntradayStrategyId = 'INTRADAY_SIGNAL_ENGINE';
const String kPkj025StrategyId = 'PKJ-025';

double? _dn(Object? v) =>
    v == null ? null : (v is num ? v.toDouble() : double.tryParse('$v'));
double _d(Object? v) => _dn(v) ?? 0;
int _i(Object? v) => v is num ? v.toInt() : int.tryParse('${v ?? ''}') ?? 0;
String _s(Object? v) => v?.toString() ?? '';
Map<String, dynamic> _m(Object? v) =>
    v is Map ? Map<String, dynamic>.from(v) : <String, dynamic>{};
List<Map<String, dynamic>> _list(Object? v) => v is List
    ? v.whereType<Map>().map((e) => Map<String, dynamic>.from(e)).toList()
    : const [];
List<String> _strings(Object? v) =>
    v is List ? v.map((e) => '$e').toList() : const [];

/// Short label used on chips and badges.
String strategyShortLabel(String id) => switch (id) {
      kIntradayStrategyId => 'Intraday',
      _ => id,
    };

/// True when a benchmark status string says the SPY filter blocks entries.
bool benchmarkBlocksEntries(String? status) {
  final s = (status ?? '').toUpperCase();
  return s.contains('NOT RISING') || s.contains('ENTRIES BLOCKED');
}

extension StrategyDashboardX on StrategyDashboard {
  bool get entriesBlockedByBenchmark => benchmarkBlocksEntries(benchmarkStatus);
}

class PortfolioPositionRow {
  const PortfolioPositionRow({
    required this.key,
    required this.strategyId,
    required this.strategyName,
    required this.timeframe,
    required this.source,
    required this.sourceId,
    required this.symbol,
    required this.side,
    required this.quantity,
    this.entryPrice,
    this.mark,
    this.markAsOf = '',
    this.marketValue,
    this.unrealizedPnl,
    this.unrealizedPct,
    this.openedAt = '',
    this.heldFor,
    this.heldUnit = '',
    this.exitCandidate = false,
    this.exitOn = '',
    this.exitReason = '',
    this.status = '',
    this.actionsAllowed = false,
  });

  final String key, strategyId, strategyName, timeframe, source, symbol, side;
  final int sourceId, quantity;
  final double? entryPrice, mark, marketValue, unrealizedPnl, unrealizedPct;
  final String markAsOf, openedAt, heldUnit, exitOn, exitReason, status;
  final int? heldFor;
  final bool exitCandidate, actionsAllowed;

  factory PortfolioPositionRow.fromJson(Map<String, dynamic> j) =>
      PortfolioPositionRow(
        key: _s(j['key']),
        strategyId: _s(j['strategyId']),
        strategyName: _s(j['strategyName']),
        timeframe: _s(j['timeframe']),
        source: _s(j['source']),
        sourceId: _i(j['sourceId']),
        symbol: _s(j['symbol']),
        side: _s(j['side']),
        quantity: _i(j['quantity']),
        entryPrice: _dn(j['entryPrice']),
        mark: _dn(j['mark']),
        markAsOf: _s(j['markAsOf']),
        marketValue: _dn(j['marketValue']),
        unrealizedPnl: _dn(j['unrealizedPnl']),
        unrealizedPct: _dn(j['unrealizedPct']),
        openedAt: _s(j['openedAt']),
        heldFor: j['heldFor'] == null ? null : _i(j['heldFor']),
        heldUnit: _s(j['heldUnit']),
        exitCandidate: j['exitCandidate'] == true,
        exitOn: _s(j['exitOn']),
        exitReason: _s(j['exitReason']),
        status: _s(j['status']),
        actionsAllowed: j['actionsAllowed'] == true,
      );

  /// Same row shape from a PKJ-025 dashboard position (Swing workspace).
  factory PortfolioPositionRow.fromStrategyPosition(
          StrategyPositionRow p, String strategyId, String strategyName) =>
      PortfolioPositionRow(
        key: '$strategyId:${p.symbol}',
        strategyId: strategyId,
        strategyName: strategyName,
        timeframe: '1D',
        source: 'strategy_position',
        sourceId: 0,
        symbol: p.symbol,
        side: 'LONG',
        quantity: p.quantity,
        entryPrice: p.entryPrice,
        mark: p.lastClose,
        marketValue: p.lastClose == null ? null : p.lastClose! * p.quantity,
        unrealizedPnl: p.unrealizedPnl,
        unrealizedPct: p.unrealizedPct,
        openedAt: p.entryDate,
        heldFor: p.sessionsHeld,
        heldUnit: 'SESSIONS',
        exitCandidate: p.exitCandidate,
        exitOn: p.exitOn,
        exitReason: p.exitReason,
        status: 'OPEN',
      );
}

class StrategyPositionCount {
  const StrategyPositionCount(
      this.strategyId, this.name, this.timeframe, this.active, this.open);
  final String strategyId, name, timeframe;
  final bool active;
  final int open;

  factory StrategyPositionCount.fromJson(Map<String, dynamic> j) =>
      StrategyPositionCount(_s(j['strategyId']), _s(j['name']),
          _s(j['timeframe']), j['active'] == true, _i(j['openPositions']));
}

class PortfolioPositions {
  const PortfolioPositions(
      {required this.activeStrategyId,
      required this.filter,
      required this.strategies,
      required this.positions,
      required this.warnings});
  final String activeStrategyId, filter;
  final List<StrategyPositionCount> strategies;
  final List<PortfolioPositionRow> positions;
  final List<String> warnings;

  factory PortfolioPositions.fromJson(Map<String, dynamic> j) =>
      PortfolioPositions(
        activeStrategyId: _s(j['activeStrategyId']),
        filter: _s(j['filter']),
        strategies:
            _list(j['strategies']).map(StrategyPositionCount.fromJson).toList(),
        positions:
            _list(j['positions']).map(PortfolioPositionRow.fromJson).toList(),
        warnings: _strings(j['warnings']),
      );
}

class StrategyPnlRow {
  const StrategyPnlRow({
    required this.strategyId,
    required this.name,
    required this.timeframe,
    required this.active,
    required this.openPositions,
    required this.closedTrades,
    required this.wins,
    required this.losses,
    this.winRatePct,
    this.profitFactor,
    this.profitFactorUnit = '',
    this.realizedPnl,
    this.unrealizedPnl,
    this.totalPnl,
    this.realizedR,
    this.equity,
    this.initialEquity,
    this.returnPct,
    this.realizedDollarsAvailable = true,
    this.note = '',
  });

  final String strategyId, name, timeframe, profitFactorUnit, note;
  final bool active, realizedDollarsAvailable;
  final int openPositions, closedTrades, wins, losses;
  final double? winRatePct,
      profitFactor,
      realizedPnl,
      unrealizedPnl,
      totalPnl,
      realizedR,
      equity,
      initialEquity,
      returnPct;

  factory StrategyPnlRow.fromJson(Map<String, dynamic> j) => StrategyPnlRow(
        strategyId: _s(j['strategyId']),
        name: _s(j['name']),
        timeframe: _s(j['timeframe']),
        active: j['active'] == true,
        openPositions: _i(j['openPositions']),
        closedTrades: _i(j['closedTrades']),
        wins: _i(j['wins']),
        losses: _i(j['losses']),
        winRatePct: _dn(j['winRatePct']),
        profitFactor: _dn(j['profitFactor']),
        profitFactorUnit: _s(j['profitFactorUnit']),
        realizedPnl: _dn(j['realizedPnl']),
        unrealizedPnl: _dn(j['unrealizedPnl']),
        totalPnl: _dn(j['totalPnl']),
        realizedR: _dn(j['realizedR']),
        equity: _dn(j['equity']),
        initialEquity: _dn(j['initialEquity']),
        returnPct: _dn(j['returnPct']),
        realizedDollarsAvailable: j['realizedDollarsAvailable'] != false,
        note: _s(j['note']),
      );
}

class PortfolioPnl {
  const PortfolioPnl({
    required this.activeStrategyId,
    required this.openPositions,
    required this.closedTrades,
    required this.realizedPnl,
    required this.unrealizedPnl,
    required this.totalPnl,
    required this.realizedIncludes,
    required this.note,
    required this.byStrategy,
    required this.warnings,
  });

  final String activeStrategyId, note;
  final int openPositions, closedTrades;
  final double realizedPnl, unrealizedPnl, totalPnl;
  final List<String> realizedIncludes, warnings;
  final List<StrategyPnlRow> byStrategy;

  factory PortfolioPnl.fromJson(Map<String, dynamic> j) {
    final c = _m(j['combined']);
    return PortfolioPnl(
      activeStrategyId: _s(j['activeStrategyId']),
      openPositions: _i(c['openPositions']),
      closedTrades: _i(c['closedTrades']),
      realizedPnl: _d(c['realizedPnl']),
      unrealizedPnl: _d(c['unrealizedPnl']),
      totalPnl: _d(c['totalPnl']),
      realizedIncludes: _strings(c['realizedIncludes']),
      note: _s(c['note']),
      byStrategy: _list(j['byStrategy']).map(StrategyPnlRow.fromJson).toList(),
      warnings: _strings(j['warnings']),
    );
  }
}

class StrategyHealthEntry {
  const StrategyHealthEntry(this.raw);
  final Map<String, dynamic> raw;

  String get strategyId => _s(raw['strategyId']);
  String get name => _s(raw['name']);
  String get timeframe => _s(raw['timeframe']);
  bool get active => raw['active'] == true;
  String get status => _s(raw['status']);
  List<String> get issues => _strings(raw['issues']);

  Map<String, dynamic> get run => _m(raw['run']);
  Map<String, dynamic> get benchmark => _m(raw['benchmark']);
  Map<String, dynamic> get candles => _m(raw['candles']);
  Map<String, dynamic> get execution => _m(raw['execution']);
  Map<String, dynamic> get scheduler => _m(raw['scheduler']);
  Map<String, dynamic> get positions => _m(raw['positions']);

  bool get entriesBlocked => benchmark['entriesBlocked'] == true;
  bool get entriesPaused => raw['entriesPaused'] == true;
  int get staleCandles => _i(candles['stale']);
  int get universe => _i(candles['universe']);
  int get currentCandles => _i(candles['current']);
  String get expectedSession => _s(candles['expectedSession']);
  List<String> get staleSymbols => _strings(candles['staleSymbols']);
}

class StrategyHealth {
  const StrategyHealth(
      {required this.activeStrategyId,
      required this.strategies,
      required this.platform});
  final String activeStrategyId;
  final List<StrategyHealthEntry> strategies;
  final Map<String, dynamic> platform;

  StrategyHealthEntry? byId(String id) {
    for (final s in strategies) {
      if (s.strategyId == id) return s;
    }
    return null;
  }

  StrategyHealthEntry? get active => byId(activeStrategyId);
  Map<String, dynamic> get broker => _m(platform['broker']);
  bool get simulatedFillsOnly => platform['simulatedFillsOnly'] == true;

  factory StrategyHealth.fromJson(Map<String, dynamic> j) => StrategyHealth(
        activeStrategyId: _s(j['activeStrategyId']),
        strategies:
            _list(j['strategies']).map((m) => StrategyHealthEntry(m)).toList(),
        platform: _m(j['platform']),
      );
}

class StrategyTradePage {
  const StrategyTradePage(this.total, this.trades);
  final int total;
  final List<StrategyTradeRow> trades;

  factory StrategyTradePage.fromJson(Map<String, dynamic> j) =>
      StrategyTradePage(_i(j['total']),
          _list(j['trades']).map(StrategyTradeRow.fromJson).toList());
}

/// What PKJ-025 (or another daily strategy) is doing with a symbol right now.
/// Derived only from backend dashboard rows; no rule evaluation.
Map<String, List<String>> attributionFromDashboard(StrategyDashboard? d) {
  final out = <String, List<String>>{};
  if (d == null || (d.note != null && d.note!.isNotEmpty)) return out;
  void add(String sym, String label) {
    final list = out.putIfAbsent(sym.toUpperCase(), () => <String>[]);
    if (!list.contains(label)) list.add(label);
  }

  for (final s in d.signals) {
    add(s.symbol, '${d.strategyId} signal');
  }
  for (final o in d.pendingOrders) {
    add(o.symbol, '${d.strategyId} ${o.side.toLowerCase()} next open');
  }
  for (final p in d.openPositions) {
    add(p.symbol, p.exitCandidate ? '${d.strategyId} exiting' : '${d.strategyId} open');
  }
  return out;
}
