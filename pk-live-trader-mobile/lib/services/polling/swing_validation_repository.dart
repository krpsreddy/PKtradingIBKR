import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../models/swing_validation.dart';
import '../api/swing_api.dart';

class SwingValidationState {
  const SwingValidationState({this.dashboard, this.loading = false, this.error});

  final SwingValidationDashboard? dashboard;
  final bool loading;
  final String? error;
}

final swingValidationProvider =
    NotifierProvider<SwingValidationRepository, SwingValidationState>(
  SwingValidationRepository.new,
);

class SwingValidationRepository extends Notifier<SwingValidationState> {
  @override
  SwingValidationState build() => const SwingValidationState();

  Future<void> load() async {
    state = const SwingValidationState(loading: true);
    try {
      final dash = await ref.read(swingApiProvider).validationDashboard();
      state = SwingValidationState(dashboard: dash);
    } catch (e) {
      state = SwingValidationState(error: e.toString());
    }
  }
}
