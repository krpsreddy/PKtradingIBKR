import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../core/strategy/strategy_providers.dart';
import '../core/theme/pk_theme.dart';

/// Scanner overlay: what a strategy is doing with this symbol (signal, pending order, open, exiting).
class StrategyAttributionChips extends ConsumerWidget {
  const StrategyAttributionChips({super.key, required this.symbol});
  final String symbol;

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final labels = ref.watch(scannerAttributionProvider)[symbol.toUpperCase()];
    if (labels == null || labels.isEmpty) return const SizedBox.shrink();
    return Padding(
      padding: const EdgeInsets.only(top: 4),
      child: Wrap(spacing: 4, runSpacing: 4, children: [
        for (final l in labels)
          Container(
            padding: const EdgeInsets.symmetric(horizontal: 6, vertical: 2),
            decoration: BoxDecoration(
              color: PkTheme.green.withValues(alpha: 0.12),
              border: Border.all(color: PkTheme.green),
              borderRadius: BorderRadius.circular(4),
            ),
            child: Text(l,
                style: const TextStyle(
                    fontSize: 10, fontWeight: FontWeight.w700, color: PkTheme.green)),
          ),
      ]),
    );
  }
}
