// Strategy selector + PKJ-025 dashboard models (backend: /api/strategies).

double _d(Object? v) =>
    v is num ? v.toDouble() : double.tryParse('${v ?? ''}') ?? 0;
double? _dn(Object? v) => v == null ? null : _d(v);
int _i(Object? v) => v is num ? v.toInt() : int.tryParse('${v ?? ''}') ?? 0;
String _s(Object? v) => v?.toString() ?? '';
List<Map<String, dynamic>> _list(Object? v) => v is List
    ? v.whereType<Map>().map((e) => Map<String, dynamic>.from(e)).toList()
    : const [];

class StrategyDescriptor {
  const StrategyDescriptor({
    required this.id,
    required this.name,
    required this.category,
    required this.timeframe,
    required this.executionSemantics,
  });

  final String id;
  final String name;
  final String category;
  final String timeframe;
  final String executionSemantics;

  factory StrategyDescriptor.fromJson(Map<String, dynamic> j) =>
      StrategyDescriptor(
        id: _s(j['id']),
        name: _s(j['name']),
        category: _s(j['category']),
        timeframe: _s(j['timeframe']),
        executionSemantics: _s(j['executionSemantics']),
      );
}

class StrategyCatalog {
  const StrategyCatalog(
      {required this.activeStrategyId, required this.strategies});

  final String activeStrategyId;
  final List<StrategyDescriptor> strategies;

  StrategyDescriptor? get active {
    for (final s in strategies) {
      if (s.id == activeStrategyId) return s;
    }
    return null;
  }

  factory StrategyCatalog.fromJson(Map<String, dynamic> j) => StrategyCatalog(
        activeStrategyId: _s(j['activeStrategyId']),
        strategies:
            _list(j['strategies']).map(StrategyDescriptor.fromJson).toList(),
      );
}

class StrategySignalRow {
  const StrategySignalRow(this.symbol, this.date, this.type, this.status,
      this.reason, this.close, this.rsi);
  final String symbol, date, type, status, reason;
  final double? close, rsi;

  factory StrategySignalRow.fromJson(Map<String, dynamic> j) =>
      StrategySignalRow(
          _s(j['symbol']),
          _s(j['signalDate']),
          _s(j['signalType']),
          _s(j['status']),
          _s(j['reason']),
          _dn(j['closePrice']),
          _dn(j['rsi']));
}

class StrategyOrderRow {
  const StrategyOrderRow(this.id, this.symbol, this.side, this.status,
      this.executeOn, this.quantity, this.fillPrice, this.routeDecision);
  final int id;
  final String symbol, side, status, executeOn, routeDecision;
  final int? quantity;
  final double? fillPrice;

  factory StrategyOrderRow.fromJson(Map<String, dynamic> j) => StrategyOrderRow(
      _i(j['id']),
      _s(j['symbol']),
      _s(j['side']),
      _s(j['status']),
      _s(j['executeOn']),
      j['quantity'] == null ? null : _i(j['quantity']),
      _dn(j['fillPrice']),
      _s(j['routeDecision']));
}

class StrategyPositionRow {
  const StrategyPositionRow(
      this.symbol,
      this.entryDate,
      this.entryPrice,
      this.quantity,
      this.lastClose,
      this.unrealizedPnl,
      this.unrealizedPct,
      this.sessionsHeld,
      this.exitCandidate,
      this.exitReason,
      this.exitOn);
  final String symbol, entryDate, exitReason, exitOn;
  final double entryPrice, unrealizedPnl, unrealizedPct;
  final double? lastClose;
  final int quantity, sessionsHeld;
  final bool exitCandidate;

  factory StrategyPositionRow.fromJson(Map<String, dynamic> j) =>
      StrategyPositionRow(
          _s(j['symbol']),
          _s(j['entryDate']),
          _d(j['entryPrice']),
          _i(j['quantity']),
          _dn(j['lastClose']),
          _d(j['unrealizedPnl']),
          _d(j['unrealizedPct']),
          _i(j['sessionsHeld']),
          j['exitCandidate'] == true,
          _s(j['exitReason']),
          _s(j['exitOn']));
}

class StrategyTradeRow {
  const StrategyTradeRow(this.symbol, this.entryDate, this.exitDate,
      this.exitReason, this.realizedPnl, this.returnPct);
  final String symbol, entryDate, exitDate, exitReason;
  final double realizedPnl, returnPct;

  factory StrategyTradeRow.fromJson(Map<String, dynamic> j) => StrategyTradeRow(
      _s(j['symbol']),
      _s(j['entryDate']),
      _s(j['exitDate']),
      _s(j['exitReason']),
      _d(j['realizedPnl']),
      _d(j['returnPct']));
}

class StrategyDashboard {
  const StrategyDashboard({
    required this.strategyId,
    required this.name,
    required this.active,
    required this.timeframe,
    required this.executionMode,
    required this.lastSignalSession,
    required this.runStatus,
    required this.runMessage,
    required this.benchmarkStatus,
    required this.signals,
    required this.pendingOrders,
    required this.openPositions,
    required this.exitCandidates,
    required this.closedTrades,
    required this.closedCount,
    required this.winRatePct,
    required this.profitFactor,
    required this.realizedPnl,
    required this.unrealizedPnl,
    required this.equity,
    required this.returnPct,
    required this.exposurePct,
    required this.grossMarketValue,
    required this.cash,
    required this.maxPositions,
    this.note,
  });

  final String strategyId, name, timeframe, executionMode, lastSignalSession;
  final String runStatus, runMessage, benchmarkStatus;
  final bool active;
  final List<StrategySignalRow> signals;
  final List<StrategyOrderRow> pendingOrders;
  final List<StrategyPositionRow> openPositions, exitCandidates;
  final List<StrategyTradeRow> closedTrades;
  final int closedCount, maxPositions;
  final double winRatePct,
      realizedPnl,
      unrealizedPnl,
      equity,
      returnPct,
      exposurePct,
      grossMarketValue,
      cash;
  final double? profitFactor;
  final String? note;

  factory StrategyDashboard.fromJson(Map<String, dynamic> j) {
    final s = Map<String, dynamic>.from((j['strategy'] as Map?) ?? const {});
    final run = Map<String, dynamic>.from((j['runState'] as Map?) ?? const {});
    final perf =
        Map<String, dynamic>.from((j['performance'] as Map?) ?? const {});
    final exp = Map<String, dynamic>.from((j['exposure'] as Map?) ?? const {});
    return StrategyDashboard(
      strategyId: _s(s['id']),
      name: _s(s['name']),
      active: j['active'] == true,
      timeframe: _s(j['timeframe'] ?? s['timeframe']),
      executionMode: _s(j['executionMode']),
      lastSignalSession: _s(j['lastSignalSession']),
      runStatus: _s(run['lastStatus']),
      runMessage: _s(run['lastMessage']),
      benchmarkStatus: _s(run['benchmarkStatus']),
      signals:
          _list(j['currentSignals']).map(StrategySignalRow.fromJson).toList(),
      pendingOrders:
          _list(j['pendingOrders']).map(StrategyOrderRow.fromJson).toList(),
      openPositions:
          _list(j['openPositions']).map(StrategyPositionRow.fromJson).toList(),
      exitCandidates:
          _list(j['exitCandidates']).map(StrategyPositionRow.fromJson).toList(),
      closedTrades:
          _list(j['closedTrades']).map(StrategyTradeRow.fromJson).toList(),
      closedCount: _i(perf['closedTrades']),
      winRatePct: _d(perf['winRatePct']),
      profitFactor: _dn(perf['profitFactor']),
      realizedPnl: _d(perf['realizedPnl']),
      unrealizedPnl: _d(perf['unrealizedPnl']),
      equity: _d(perf['equity']),
      returnPct: _d(perf['returnPct']),
      exposurePct: _d(exp['exposurePct']),
      grossMarketValue: _d(exp['grossMarketValue']),
      cash: _d(exp['cash']),
      maxPositions: _i(exp['maxPositions']),
      note: j['note'] as String?,
    );
  }
}
