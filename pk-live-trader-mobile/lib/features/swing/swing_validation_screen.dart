import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../core/theme/pk_theme.dart';
import '../../models/swing_validation.dart';
import '../../services/polling/swing_validation_repository.dart';

/// Phase 230 — model confidence diagnostics (Monitor → AI Accuracy).
class SwingValidationScreen extends ConsumerStatefulWidget {
  const SwingValidationScreen({super.key, this.embedded = false});

  /// When true, renders inside Monitor ListView (no nested scroll).
  final bool embedded;

  @override
  ConsumerState<SwingValidationScreen> createState() => _SwingValidationScreenState();
}

class _SwingValidationScreenState extends ConsumerState<SwingValidationScreen> {
  @override
  void initState() {
    super.initState();
    Future.microtask(() => ref.read(swingValidationProvider.notifier).load());
  }

  @override
  Widget build(BuildContext context) {
    final state = ref.watch(swingValidationProvider);
    final body = _buildBody(state);

    if (widget.embedded) {
      return Column(
        crossAxisAlignment: CrossAxisAlignment.stretch,
        children: body,
      );
    }

    return RefreshIndicator(
      onRefresh: () => ref.read(swingValidationProvider.notifier).load(),
      child: ListView(
        padding: const EdgeInsets.all(12),
        physics: const AlwaysScrollableScrollPhysics(),
        children: body,
      ),
    );
  }

  List<Widget> _buildBody(SwingValidationState state) {
    return [
      if (state.loading && state.dashboard == null)
        const Padding(
          padding: EdgeInsets.all(32),
          child: Center(child: CircularProgressIndicator(strokeWidth: 2)),
        )
      else if (state.error != null)
        Text(state.error!, style: const TextStyle(color: PkTheme.red, fontSize: 12))
      else if (state.dashboard != null) ...[
        if (!widget.embedded)
          const Text(
            'Is the model working? Outcome stats from captured swing signals.',
            style: TextStyle(fontSize: 11, color: PkTheme.muted, height: 1.35),
          ),
        if (!widget.embedded) const SizedBox(height: 12),
        ..._buildDashboard(state.dashboard!),
      ],
    ];
  }

  List<Widget> _buildDashboard(SwingValidationDashboard d) {
    final widgets = <Widget>[
      _summaryCard('30-Day Performance', d.summary30d),
      _summaryCard('90-Day Performance', d.scannerBanner90d),
    ];

    final buyNow = _findBucket(d.byAction, 'BUY_NOW');
    if (buyNow != null) {
      widgets.add(_bucketCard('BUY NOW', buyNow));
    }
    final putNow = _findBucket(d.byAction, 'PUT_NOW');
    if (putNow != null) {
      widgets.add(_bucketCard('PUT NOW', putNow));
    }

    if (d.byEntryGrade.isNotEmpty) {
      widgets.add(const SizedBox(height: 8));
      widgets.add(const Text(
        'Entry Grade Performance',
        style: TextStyle(fontSize: 12, fontWeight: FontWeight.w600, color: PkTheme.muted),
      ));
      for (final g in d.byEntryGrade) {
        widgets.add(_bucketCard(g.bucket.replaceAll('_', ' '), g));
      }
    }

    if (d.byRegime.isNotEmpty) {
      widgets.add(const SizedBox(height: 8));
      widgets.add(const Text(
        'Regime Performance',
        style: TextStyle(fontSize: 12, fontWeight: FontWeight.w600, color: PkTheme.muted),
      ));
      if (d.bestRegime != null) {
        widgets.add(_line('Best', '${d.bestRegime!.bucket.replaceAll('_', ' ')} · ${d.bestRegime!.accuracyText}'));
      }
      if (d.worstRegime != null) {
        widgets.add(_line('Worst', '${d.worstRegime!.bucket.replaceAll('_', ' ')} · ${d.worstRegime!.accuracyText}'));
      }
      for (final r in d.byRegime) {
        widgets.add(_line(
          r.bucket.replaceAll('_', ' '),
          '${r.accuracyText} · avg ${r.averageReturn.toStringAsFixed(1)}% · resolved ${r.predictions}',
        ));
      }
    }

    return widgets;
  }

  SwingBucketStats? _findBucket(List<SwingBucketStats> list, String bucket) {
    for (final b in list) {
      if (b.bucket == bucket) return b;
    }
    return null;
  }

  Widget _summaryCard(String title, SwingValidationSummary s) {
    return _statCard(title, [
      _line('Accuracy', s.accuracyText),
      _line('Average Return', '${s.averageReturn.toStringAsFixed(1)}%'),
      _line('Target Hit', s.completedTrades > 0 ? '${s.targetHitRate.toStringAsFixed(0)}%' : 'Undefined'),
      _line('Evaluated', '${s.signalsEvaluated}'),
      _line('Resolved', countOrDash(s.accuracyDenominator ?? s.completedTrades)),
      _line('Unresolved', countOrDash(s.unresolvedSignals ?? s.openTrades)),
      _line('Excluded', countOrDash(s.excludedSignals)),
      const Text(
        'Unresolved and excluded signals are not losses.',
        style: TextStyle(fontSize: 10, height: 1.3, color: PkTheme.muted),
      ),
    ]);
  }

  Widget _bucketCard(String title, SwingBucketStats b) {
    final side = b.side == 'OTHER' ? title : '${b.side} · $title';
    return _statCard(side, [
      _line('Accuracy', b.accuracyText),
      _line('Average Return', '${b.averageReturn.toStringAsFixed(1)}%'),
      _line('Resolved', '${b.predictions}'),
      _line('Unresolved', countOrDash(b.unresolvedSignals)),
      _line('Excluded', countOrDash(b.excludedSignals)),
    ]);
  }

  Widget _statCard(String title, List<Widget> lines) {
    return Card(
      color: PkTheme.panel,
      margin: const EdgeInsets.only(bottom: 8),
      child: Padding(
        padding: const EdgeInsets.all(12),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Text(title, style: const TextStyle(fontWeight: FontWeight.w700, color: PkTheme.text)),
            const SizedBox(height: 6),
            ...lines,
          ],
        ),
      ),
    );
  }

  Widget _line(String label, String value) {
    return Padding(
      padding: const EdgeInsets.only(bottom: 4),
      child: Row(
        children: [
          Expanded(child: Text(label, style: const TextStyle(color: PkTheme.muted, fontSize: 12))),
          Text(value, style: const TextStyle(color: PkTheme.text, fontSize: 12, fontWeight: FontWeight.w600)),
        ],
      ),
    );
  }
}
