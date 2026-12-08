import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../core/strategy/strategy_providers.dart';
import '../../core/theme/pk_theme.dart';
import '../../models/portfolio.dart';
import 'pkj025_workspace.dart';
import 'swing_screen.dart';

/// Swing tab: the active daily strategy's workspace when one is active,
/// otherwise the existing swing scanner (unchanged). A toggle keeps the
/// legacy swing scanner reachable while a daily strategy is active.
class SwingTabHost extends ConsumerStatefulWidget {
  const SwingTabHost({super.key});

  @override
  ConsumerState<SwingTabHost> createState() => _SwingTabHostState();
}

/// Strategies that own the Swing workspace (daily strategies with a dashboard).
const Set<String> kDailyWorkspaceStrategies = {kPkj025StrategyId};

class _SwingTabHostState extends ConsumerState<SwingTabHost> {
  bool _legacy = false;

  @override
  Widget build(BuildContext context) {
    final active = ref.watch(activeStrategyIdProvider);
    final hasWorkspace = active != null && kDailyWorkspaceStrategies.contains(active);
    if (!hasWorkspace) {
      return const SwingScreen();
    }
    return Column(
      crossAxisAlignment: CrossAxisAlignment.stretch,
      children: [
        Padding(
          padding: const EdgeInsets.fromLTRB(12, 8, 12, 0),
          child: SegmentedButton<bool>(
            segments: [
              ButtonSegment(value: false, label: Text('$active workspace')),
              const ButtonSegment(value: true, label: Text('Legacy swing scanner')),
            ],
            selected: {_legacy},
            showSelectedIcon: false,
            style: ButtonStyle(
              textStyle: WidgetStateProperty.all(const TextStyle(fontSize: 12)),
              foregroundColor: WidgetStateProperty.resolveWith(
                  (s) => s.contains(WidgetState.selected) ? PkTheme.text : PkTheme.muted),
            ),
            onSelectionChanged: (s) => setState(() => _legacy = s.first),
          ),
        ),
        Expanded(
          child: _legacy ? const SwingScreen() : Pkj025Workspace(strategyId: active),
        ),
      ],
    );
  }
}
