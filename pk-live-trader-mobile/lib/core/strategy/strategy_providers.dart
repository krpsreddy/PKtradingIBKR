import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../models/portfolio.dart';
import '../../models/strategy_dashboard.dart';
import '../../services/api/portfolio_api.dart';
import '../../services/api/strategy_api.dart';
import '../config/backend_config.dart';

/// App-wide strategy state. Every strategy-aware tab watches these providers;
/// bump [strategyRefreshTickProvider] to refetch (tab change, pull-to-refresh,
/// after a strategy switch). The backend stays the single source of truth.
final strategyRefreshTickProvider = StateProvider<int>((ref) => 0);

DateTime? _lastAutoRefresh;

/// Throttled refresh used on tab changes; [force] for pull-to-refresh / switches.
void refreshStrategyData(StateController<int> tick, {bool force = false}) {
  final now = DateTime.now();
  if (!force &&
      _lastAutoRefresh != null &&
      now.difference(_lastAutoRefresh!) < const Duration(seconds: 15)) {
    return;
  }
  _lastAutoRefresh = now;
  tick.state++;
}

bool _ready(Ref ref) => ref.watch(backendConfigProvider).ready;

final strategyCatalogProvider = FutureProvider<StrategyCatalog?>((ref) async {
  ref.watch(strategyRefreshTickProvider);
  if (!_ready(ref)) return null;
  return ref.watch(strategyApiProvider).catalog();
});

/// Active strategy id, or null while unknown (callers then keep legacy screens).
final activeStrategyIdProvider = Provider<String?>((ref) {
  final id = ref.watch(strategyCatalogProvider).valueOrNull?.activeStrategyId;
  return (id == null || id.isEmpty) ? null : id;
});

final strategyDashboardProvider =
    FutureProvider.family<StrategyDashboard?, String>((ref, id) async {
  ref.watch(strategyRefreshTickProvider);
  if (!_ready(ref)) return null;
  return ref.watch(strategyApiProvider).dashboard(id);
});

final strategyTradesProvider =
    FutureProvider.family<StrategyTradePage?, String>((ref, id) async {
  ref.watch(strategyRefreshTickProvider);
  if (!_ready(ref)) return null;
  return ref.watch(portfolioApiProvider).trades(id);
});

final portfolioPositionsProvider =
    FutureProvider<PortfolioPositions?>((ref) async {
  ref.watch(strategyRefreshTickProvider);
  if (!_ready(ref)) return null;
  return ref.watch(portfolioApiProvider).positions();
});

final portfolioPnlProvider = FutureProvider<PortfolioPnl?>((ref) async {
  ref.watch(strategyRefreshTickProvider);
  if (!_ready(ref)) return null;
  return ref.watch(portfolioApiProvider).pnl();
});

final strategyHealthProvider = FutureProvider<StrategyHealth?>((ref) async {
  ref.watch(strategyRefreshTickProvider);
  if (!_ready(ref)) return null;
  return ref.watch(portfolioApiProvider).health();
});

/// Symbol -> strategy labels (signal / pending order / open / exiting) for the Scanner overlay.
final scannerAttributionProvider = Provider<Map<String, List<String>>>((ref) {
  final d = ref.watch(strategyDashboardProvider(kPkj025StrategyId)).valueOrNull;
  return attributionFromDashboard(d);
});

/// Positions-tab strategy filter: 'ALL' or a strategy id.
final positionsStrategyFilterProvider = StateProvider<String>((ref) => 'ALL');
