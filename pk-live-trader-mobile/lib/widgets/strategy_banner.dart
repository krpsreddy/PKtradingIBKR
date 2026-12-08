import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../core/strategy/strategy_providers.dart';
import '../core/theme/pk_theme.dart';
import '../models/portfolio.dart';

/// Shown on the Intraday tab when another strategy is active.
/// Intraday scanning keeps running; only new auto-paper entries are paused (backend hook).
class IntradayStrategyBanner extends ConsumerWidget {
  const IntradayStrategyBanner({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final active = ref.watch(activeStrategyIdProvider);
    if (active == null || active == kIntradayStrategyId) {
      return const SizedBox.shrink();
    }
    return Container(
      width: double.infinity,
      margin: const EdgeInsets.only(top: 6, bottom: 2),
      padding: const EdgeInsets.all(8),
      decoration: BoxDecoration(
        color: PkTheme.yellow.withValues(alpha: 0.12),
        border: Border.all(color: PkTheme.yellow),
        borderRadius: BorderRadius.circular(PkTheme.radius),
      ),
      child: Text(
        '$active is the active strategy. Intraday scanning continues, but new '
        'intraday auto-paper entries are paused. Its daily workspace is on the '
        'Swing tab; switch strategies on the Strategy tab.',
        style: const TextStyle(fontSize: 12, height: 1.3, color: PkTheme.yellow),
      ),
    );
  }
}
