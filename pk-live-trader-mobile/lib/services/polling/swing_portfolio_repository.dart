import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../models/swing_portfolio.dart';
import '../api/swing_api.dart';

class SwingPortfolioState {
  const SwingPortfolioState({this.snapshot, this.loading = false, this.error});

  final SwingPortfolioSnapshot? snapshot;
  final bool loading;
  final String? error;
}

final swingPortfolioProvider =
    NotifierProvider<SwingPortfolioRepository, SwingPortfolioState>(
  SwingPortfolioRepository.new,
);

class SwingPortfolioRepository extends Notifier<SwingPortfolioState> {
  @override
  SwingPortfolioState build() => const SwingPortfolioState();

  Future<void> load() async {
    state = SwingPortfolioState(snapshot: state.snapshot, loading: true);
    try {
      final snap = await ref.read(swingApiProvider).portfolio();
      state = SwingPortfolioState(snapshot: snap);
    } catch (e) {
      state = SwingPortfolioState(snapshot: state.snapshot, error: e.toString());
    }
  }

  Future<void> rebuild() async {
    state = SwingPortfolioState(snapshot: state.snapshot, loading: true);
    try {
      final snap = await ref.read(swingApiProvider).rebuildPortfolio();
      state = SwingPortfolioState(snapshot: snap);
    } catch (e) {
      state = SwingPortfolioState(snapshot: state.snapshot, error: e.toString());
    }
  }
}
