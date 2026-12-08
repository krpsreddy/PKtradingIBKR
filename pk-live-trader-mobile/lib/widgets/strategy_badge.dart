import 'package:flutter/material.dart';

import '../core/theme/pk_theme.dart';
import '../models/portfolio.dart';

/// Small chip naming the strategy that owns a row.
class StrategyBadge extends StatelessWidget {
  const StrategyBadge({super.key, required this.strategyId, this.timeframe});
  final String strategyId;
  final String? timeframe;

  @override
  Widget build(BuildContext context) {
    final color = strategyId == kIntradayStrategyId ? PkTheme.blue : PkTheme.green;
    final tf = (timeframe == null || timeframe!.isEmpty) ? '' : ' · $timeframe';
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 6, vertical: 2),
      decoration: BoxDecoration(
        border: Border.all(color: color),
        borderRadius: BorderRadius.circular(4),
      ),
      child: Text('${strategyShortLabel(strategyId)}$tf',
          style: TextStyle(fontSize: 10, fontWeight: FontWeight.w700, color: color)),
    );
  }
}
