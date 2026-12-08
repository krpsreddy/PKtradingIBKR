import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../core/config/app_config.dart';
import '../../core/theme/pk_theme.dart';
import '../../core/util/list_padding.dart';
import '../../models/ranked_opportunity.dart';
import '../../services/polling/live_trader_repository.dart';
import '../../services/selection/selected_opportunity_state.dart';
import '../../widgets/bearish_opportunity_card.dart';
import '../../widgets/connection_banner.dart';
import '../../widgets/dominant_hero_card.dart';
import '../../widgets/execution_control_toggles.dart';
import '../../widgets/opportunity_row.dart';
import '../../widgets/status_bar.dart';
import '../../widgets/strategy_banner.dart';

/// 5m autonomous intraday intelligence — single source for rankings + hero runtime card.
class IntradayScreen extends ConsumerWidget {
  const IntradayScreen({super.key});

  static List<RankedOpportunity> _intradayRankings(dynamic terminal) {
    final t1 = terminal.liveScan ?? terminal.tier1;
    final all = <RankedOpportunity>[
      if (t1?.dominant != null) t1!.dominant!,
      ...?t1?.topRanked,
    ];
    final seen = <String>{};
    final rows = <RankedOpportunity>[];
    for (final o in all) {
      if (seen.add(o.symbol)) rows.add(o);
    }
    rows.sort((a, b) => b.dominanceScore.compareTo(a.dominanceScore));
    return rows.take(AppConfig.intradayRowLimit).toList();
  }

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final terminal = ref.watch(liveTerminalProvider);
    final focus = ref.watch(selectedOpportunityProvider);
    final ranked = _intradayRankings(terminal);
    final bearish = (terminal.snapshot?.topBearishOpportunities ?? [])
        .take(AppConfig.topBearishLimit)
        .toList();
    final degrading = terminal.tier1?.degrading ?? const [];

    return RefreshIndicator(
      onRefresh: () => ref.read(liveTerminalProvider.notifier).refreshNow(),
      child: ListView(
        padding: screenListPadding(context, top: 8),
        children: [
          const TerminalStatusBar(),
          const ConnectionBanner(),
          const IntradayStrategyBanner(),
          const ExecutionControlToggles(),
          const SizedBox(height: 8),
          DominantHeroCard(view: focus),
          const Padding(
            padding: EdgeInsets.only(top: 14, bottom: 8),
            child: Text(
              'PAPER INTRADAY OPPORTUNITIES',
              style: TextStyle(
                fontSize: 11,
                fontWeight: FontWeight.w700,
                color: PkTheme.muted,
                letterSpacing: 1.2,
              ),
            ),
          ),
          if (ranked.isEmpty)
            Text(
              terminal.runtime?.scanningEnabled == false
                  ? 'Intraday scanning OFF — enable SCAN in controls above'
                  : terminal.error != null
                      ? 'Cannot reach backend'
                      : 'Intraday idle — waiting for live rankings',
              style: const TextStyle(color: PkTheme.muted, fontSize: 12),
              textAlign: TextAlign.center,
            )
          else
            ...ranked.asMap().entries.map((e) => OpportunityRow(opp: e.value, rank: e.key + 1)),
          Padding(
            padding: const EdgeInsets.only(top: 14, bottom: 4),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(
                  'TOP BEARISH',
                  style: TextStyle(
                    fontSize: 11,
                    fontWeight: FontWeight.w700,
                    color: PkTheme.red.withValues(alpha: 0.9),
                    letterSpacing: 1.2,
                  ),
                ),
                const Text(
                  'Manual PUT assist · same-session',
                  style: TextStyle(fontSize: 10, color: PkTheme.muted),
                ),
              ],
            ),
          ),
          if (bearish.isEmpty)
            const Text(
              'No A/A+ bearish setups — wait for breakdown structure',
              style: TextStyle(color: PkTheme.muted, fontSize: 11),
            )
          else
            ...bearish.map((o) => BearishOpportunityCard(opp: o)),
          if (degrading.isNotEmpty) ...[
            const Padding(
              padding: EdgeInsets.only(top: 12, bottom: 6),
              child: Text(
                'DEGRADING',
                style: TextStyle(
                  fontSize: 11,
                  fontWeight: FontWeight.w700,
                  color: PkTheme.orange,
                  letterSpacing: 1.2,
                ),
              ),
            ),
            ...degrading.map((o) => OpportunityRow(opp: o, rank: 0)),
          ],
        ],
      ),
    );
  }
}
