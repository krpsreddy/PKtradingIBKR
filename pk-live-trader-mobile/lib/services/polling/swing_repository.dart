import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../models/swing_opportunity.dart';
import '../api/swing_api.dart';

class SwingState {
  const SwingState({
    this.longs = const [],
    this.shorts = const [],
    this.longsLoading = false,
    this.shortsLoading = false,
    this.shortsFetched = false,
    this.longsError,
    this.shortsError,
    this.refreshedAt,
    this.symbolsAnalyzed,
  });

  final List<SwingOpportunity> longs;
  final List<SwingOpportunity> shorts;
  final bool longsLoading;
  final bool shortsLoading;
  final bool shortsFetched;
  final String? longsError;
  final String? shortsError;
  final String? refreshedAt;
  final int? symbolsAnalyzed;

  bool get anyLoading => longsLoading || shortsLoading;

  double? get historyCoveragePct {
    final all = [...longs, ...shorts];
    if (all.isEmpty) return null;
    final ready = all.where((o) {
      final r = o.dailyRegime.toUpperCase();
      return r.isNotEmpty && r != 'FAILED_TREND' && r != '—';
    }).length;
    return ready / all.length * 100;
  }
}

final swingStateProvider =
    NotifierProvider<SwingRepository, SwingState>(SwingRepository.new);

class SwingRepository extends Notifier<SwingState> {
  @override
  SwingState build() => const SwingState();

  /// BEST tab — fetch only sides that are not cached yet.
  Future<void> loadForBestTab() async {
    final pending = <Future<void>>[];
    if (state.longs.isEmpty && !state.longsLoading) {
      pending.add(loadLongs());
    }
    if (!state.shortsFetched && !state.shortsLoading) {
      pending.add(loadShortsIfNeeded(force: true));
    }
    if (pending.isNotEmpty) {
      await Future.wait(pending);
    }
  }

  Future<void> loadLongsIfNeeded({bool force = false}) async {
    if (!force && state.longs.isNotEmpty) return;
    await loadLongs();
  }

  Future<void> loadLongs() async {
    state = SwingState(
      longs: state.longs,
      shorts: state.shorts,
      longsLoading: true,
      shortsLoading: state.shortsLoading,
      shortsFetched: state.shortsFetched,
      shortsError: state.shortsError,
      refreshedAt: state.refreshedAt,
      symbolsAnalyzed: state.symbolsAnalyzed,
    );
    try {
      final res = await ref.read(swingApiProvider).longs();
      state = SwingState(
        longs: res.opportunities,
        shorts: state.shorts,
        shortsFetched: state.shortsFetched,
        refreshedAt: res.generatedAt ?? state.refreshedAt,
        symbolsAnalyzed: state.symbolsAnalyzed,
      );
    } catch (e) {
      state = SwingState(
        longs: state.longs,
        shorts: state.shorts,
        shortsFetched: state.shortsFetched,
        longsError: e.toString(),
        shortsError: state.shortsError,
        refreshedAt: state.refreshedAt,
        symbolsAnalyzed: state.symbolsAnalyzed,
      );
    }
  }

  Future<void> loadShortsIfNeeded({bool force = false}) async {
    if (state.shortsFetched && !force) return;
    state = SwingState(
      longs: state.longs,
      shorts: state.shorts,
      longsLoading: state.longsLoading,
      shortsLoading: true,
      shortsFetched: state.shortsFetched,
      longsError: state.longsError,
      shortsError: null,
      refreshedAt: state.refreshedAt,
      symbolsAnalyzed: state.symbolsAnalyzed,
    );
    try {
      final res = await ref.read(swingApiProvider).shorts();
      state = SwingState(
        longs: state.longs,
        shorts: res.opportunities,
        shortsFetched: true,
        refreshedAt: res.generatedAt ?? state.refreshedAt,
        symbolsAnalyzed: state.symbolsAnalyzed,
      );
    } catch (e) {
      state = SwingState(
        longs: state.longs,
        shorts: state.shorts,
        shortsFetched: state.shortsFetched,
        longsError: state.longsError,
        shortsError: e.toString(),
        refreshedAt: state.refreshedAt,
        symbolsAnalyzed: state.symbolsAnalyzed,
      );
    }
  }

  Future<void> refreshOpportunities() async {
    state = SwingState(
      longs: state.longs,
      shorts: state.shorts,
      longsLoading: true,
      shortsLoading: true,
      shortsFetched: state.shortsFetched,
      longsError: null,
      shortsError: null,
      refreshedAt: state.refreshedAt,
      symbolsAnalyzed: state.symbolsAnalyzed,
    );
    try {
      final snap = await ref.read(swingApiProvider).refreshServer();
      state = SwingState(
        longs: snap.longs,
        shorts: snap.shorts,
        shortsFetched: true,
        refreshedAt: snap.refreshedAt ?? state.refreshedAt,
        symbolsAnalyzed: snap.symbolCount ?? snap.longs.length + snap.shorts.length,
      );
    } catch (e) {
      state = SwingState(
        longs: state.longs,
        shorts: state.shorts,
        shortsFetched: state.shortsFetched,
        longsError: e.toString(),
        shortsError: e.toString(),
        refreshedAt: state.refreshedAt,
        symbolsAnalyzed: state.symbolsAnalyzed,
      );
    }
  }

  Future<void> refreshLongs() async {
    await refreshOpportunities();
  }

  Future<void> refreshShorts() async {
    await refreshOpportunities();
  }
}
