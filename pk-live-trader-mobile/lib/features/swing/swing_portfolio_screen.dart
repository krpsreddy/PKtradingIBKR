import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../core/theme/pk_theme.dart';
import '../../core/util/list_padding.dart';
import '../../models/swing_portfolio.dart';
import '../../services/polling/swing_portfolio_repository.dart';

class SwingPortfolioScreen extends ConsumerWidget {
  const SwingPortfolioScreen({super.key});

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final state = ref.watch(swingPortfolioProvider);

    return RefreshIndicator(
      onRefresh: () => ref.read(swingPortfolioProvider.notifier).rebuild(),
      child: ListView(
        padding: screenListPadding(context),
        physics: const AlwaysScrollableScrollPhysics(),
        children: [
          Row(
            children: [
              const Text(
                'MODEL PORTFOLIO',
                style: TextStyle(
                  fontSize: 11,
                  fontWeight: FontWeight.w700,
                  color: PkTheme.muted,
                  letterSpacing: 1.2,
                ),
              ),
              const Spacer(),
              TextButton(
                onPressed: state.loading
                    ? null
                    : () => ref.read(swingPortfolioProvider.notifier).rebuild(),
                child: Text(state.loading ? 'Building…' : 'Rebuild'),
              ),
            ],
          ),
          if (state.loading && state.snapshot == null)
            const Padding(
              padding: EdgeInsets.all(32),
              child: Center(child: CircularProgressIndicator(strokeWidth: 2)),
            )
          else if (state.error != null)
            Text(state.error!, style: const TextStyle(color: PkTheme.red, fontSize: 12))
          else if (state.snapshot != null) ...[
            _header(state.snapshot!),
            const SizedBox(height: 12),
            ...state.snapshot!.positions.map(_positionCard),
            if (state.snapshot!.sectorExposurePct.isNotEmpty) ...[
              const SizedBox(height: 12),
              const Text('Sector allocation', style: TextStyle(fontSize: 12, fontWeight: FontWeight.w600, color: PkTheme.muted)),
              const SizedBox(height: 2),
              const Text(
                'Share of the invested research slice.',
                style: TextStyle(fontSize: 10, color: PkTheme.muted),
              ),
              const SizedBox(height: 6),
              ...state.snapshot!.sectorExposurePct.entries.map(
                (e) => Text(
                  '${e.key.replaceAll('_', ' ')}: ${e.value.toStringAsFixed(1)}%',
                  style: const TextStyle(color: PkTheme.text, fontSize: 11),
                ),
              ),
            ],
          ],
        ],
      ),
    );
  }

  Widget _header(SwingPortfolioSnapshot s) {
    return Card(
      color: PkTheme.panel,
      child: Padding(
        padding: const EdgeInsets.all(12),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Text(
              'Portfolio Risk: ${s.riskScore} · ${s.riskLevel}',
              style: const TextStyle(fontWeight: FontWeight.w700, color: PkTheme.text),
            ),
            const SizedBox(height: 4),
            const Text(
              'Research book only. Portfolio Risk is the model score. Sector allocation is that model\'s share of the invested slice, not a live account.',
              style: TextStyle(color: PkTheme.yellow, fontSize: 11, height: 1.3),
            ),
            Text('Cash allocation: ${s.cashPct.toStringAsFixed(0)}%', style: const TextStyle(color: PkTheme.muted, fontSize: 12)),
            Text('Positions: ${s.positions.length}', style: const TextStyle(color: PkTheme.muted, fontSize: 12)),
            Text(
              'Confidence: ${s.portfolioConfidence}%',
              style: const TextStyle(color: PkTheme.green, fontSize: 12, fontWeight: FontWeight.w600),
            ),
            Text(
              'Capital: \$${s.capital.toStringAsFixed(0)}',
              style: const TextStyle(color: PkTheme.muted, fontSize: 11),
            ),
          ],
        ),
      ),
    );
  }

  Widget _positionCard(SwingPortfolioPosition p) {
    return Card(
      color: PkTheme.panel,
      margin: const EdgeInsets.only(bottom: 8),
      child: Padding(
        padding: const EdgeInsets.all(12),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Row(
              children: [
                Text(p.symbol, style: const TextStyle(fontSize: 16, fontWeight: FontWeight.w700, color: PkTheme.text)),
                const Spacer(),
                Text(
                  '${p.allocationPct.toStringAsFixed(0)}%',
                  style: const TextStyle(fontSize: 14, fontWeight: FontWeight.w700, color: PkTheme.green),
                ),
              ],
            ),
            Text(
              'Position Score: ${p.positionScore} · Trend: ${p.trendGrade} · Entry: ${p.entryGrade}',
              style: const TextStyle(color: PkTheme.muted, fontSize: 11),
            ),
            Text(
              '${p.operationalAction.replaceAll('_', ' ')} · ${p.sector}',
              style: const TextStyle(color: PkTheme.muted, fontSize: 11),
            ),
            if (p.expectedMove != '—')
              Text(
                'Expected Move: ${p.expectedMove} · Hold: ${p.expectedHold}',
                style: const TextStyle(color: PkTheme.text, fontSize: 11),
              ),
            Text(
              '\$${p.allocationCapital.toStringAsFixed(0)}',
              style: const TextStyle(color: PkTheme.muted, fontSize: 10),
            ),
          ],
        ),
      ),
    );
  }
}
