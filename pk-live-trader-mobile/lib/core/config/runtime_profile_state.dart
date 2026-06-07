import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:shared_preferences/shared_preferences.dart';

import '../../models/runtime_profile.dart';
import '../../services/api/dio_client.dart';
import '../../services/api/runtime_api.dart';

const _prefRuntime = 'pk_trading_runtime';

class RuntimeProfileState {
  const RuntimeProfileState({
    this.remote,
    this.loading = false,
    this.error,
  });

  final RuntimeProfile? remote;
  final bool loading;
  final String? error;

  static const String bannerTitle = 'PAPER RUNTIME — EVOLUTION :8180';

  RuntimeProfileState copyWith({
    RuntimeProfile? remote,
    bool? loading,
    String? error,
    bool clearError = false,
  }) =>
      RuntimeProfileState(
        remote: remote ?? this.remote,
        loading: loading ?? this.loading,
        error: clearError ? null : (error ?? this.error),
      );
}

class RuntimeProfileNotifier extends Notifier<RuntimeProfileState> {
  @override
  RuntimeProfileState build() {
    Future.microtask(_init);
    return const RuntimeProfileState();
  }

  Future<void> _init() async {
    final prefs = await SharedPreferences.getInstance();
    await prefs.setString(_prefRuntime, 'paper');
    await refreshRemote();
  }

  Future<void> refreshRemote() async {
    state = state.copyWith(loading: true, clearError: true);
    try {
      final profile = await ref.read(runtimeApiProvider).fetchProfile();
      state = state.copyWith(remote: profile, loading: false, clearError: true);
    } catch (e) {
      state = state.copyWith(loading: false, error: e.toString());
    }
  }
}

final runtimeApiProvider = Provider<RuntimeApi>((ref) {
  return RuntimeApi(ref.watch(dioProvider));
});

final runtimeProfileProvider =
    NotifierProvider<RuntimeProfileNotifier, RuntimeProfileState>(
  RuntimeProfileNotifier.new,
);
