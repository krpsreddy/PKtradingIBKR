import 'package:flutter/material.dart';

import '../core/theme/pk_theme.dart';
import '../models/swing_opportunity.dart';

class SwingOpportunityCard extends StatelessWidget {
  const SwingOpportunityCard({
    super.key,
    required this.opp,
    this.compactMove = false,
    this.tradingFocused = false,
  });

  final SwingOpportunity opp;
  final bool compactMove;
  /// Phase 230 — discovery cards: grades, move, hold, WR, regime (no Q-scores).
  final bool tradingFocused;

  Color _gradeColorFor(String g, {required bool entryChip}) {
    if (g == 'A+' || g == 'PUT A+') {
      return opp.isShort && !entryChip
          ? const Color(0xFFFF5252)
          : const Color(0xFF00E676);
    }
    if (g == 'A' || g == 'PUT A') {
      return opp.isShort && !entryChip ? PkTheme.red : const Color(0xFF66BB6A);
    }
    if (g == 'B' || g == 'PUT B') {
      return PkTheme.yellow;
    }
    if (g == 'C' || g == 'D') {
      return PkTheme.muted;
    }
    if (g == 'WATCH') {
      return PkTheme.yellow;
    }
    return PkTheme.red;
  }

  Color get _entryChipColor {
    final label = opp.entryLabel;
    if (label == 'BUY NOW' || label == 'PUT NOW') {
      return opp.isShort ? PkTheme.red : PkTheme.green;
    }
    if (label == 'WAIT PULLBACK' || label == 'WAIT FOR BOUNCE' || label == 'WAIT') {
      return PkTheme.yellow;
    }
    if (label == 'TAKE PROFITS' || label == 'LATE SHORT') {
      return const Color(0xFFFF9800);
    }
    return PkTheme.muted;
  }

  @override
  Widget build(BuildContext context) {
    return Card(
      color: PkTheme.panel,
      margin: const EdgeInsets.only(bottom: 8),
      child: Theme(
        data: Theme.of(context).copyWith(dividerColor: Colors.transparent),
        child: ExpansionTile(
          tilePadding: const EdgeInsets.symmetric(horizontal: 12, vertical: 4),
          childrenPadding: const EdgeInsets.fromLTRB(12, 0, 12, 12),
          title: Row(
            children: [
              Text(
                opp.symbol,
                style: const TextStyle(
                  fontSize: 16,
                  fontWeight: FontWeight.w700,
                  color: PkTheme.text,
                ),
              ),
              const Spacer(),
              _gradeChip('Trend', opp.trendGradeLabel, entryChip: false),
              const SizedBox(width: 6),
              _gradeChip('Entry', opp.entryGradeLabel, entryChip: true),
            ],
          ),
          subtitle: tradingFocused ? _tradingSubtitle() : _legacySubtitle(),
          children: [
            ..._tradePlanRows(opp),
            if (opp.summary.isNotEmpty)
              Padding(
                padding: const EdgeInsets.only(top: 6),
                child: Text(opp.summary, style: const TextStyle(color: PkTheme.muted, fontSize: 11)),
              ),
          ],
        ),
      ),
    );
  }

  Widget _tradingSubtitle() {
    final move = opp.expectedMoveDisplay != '—'
        ? (compactMove ? opp.compactExpectedMove : opp.expectedMoveDisplay)
        : null;
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        const SizedBox(height: 4),
        Container(
          padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 3),
          decoration: BoxDecoration(
            color: _entryChipColor.withValues(alpha: 0.2),
            borderRadius: BorderRadius.circular(4),
            border: Border.all(color: _entryChipColor.withValues(alpha: 0.5)),
          ),
          child: Text(
            opp.entryLabel,
            style: TextStyle(
              fontSize: 11,
              fontWeight: FontWeight.w700,
              color: _entryChipColor,
              letterSpacing: 0.5,
            ),
          ),
        ),
        const SizedBox(height: 4),
        Text(
          opp.dailyRegime.replaceAll('_', ' '),
          style: const TextStyle(color: PkTheme.muted, fontSize: 11),
        ),
        if (move != null)
          Text(
            'Move: $move',
            style: const TextStyle(color: PkTheme.green, fontSize: 11, fontWeight: FontWeight.w600),
          ),
        Text(
          'Hold: ${opp.holdTimeDisplay} · ${opp.historicalWrDisplay}',
          style: const TextStyle(color: PkTheme.text, fontSize: 11),
        ),
      ],
    );
  }

  Widget _legacySubtitle() {
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        const SizedBox(height: 4),
        Text(
          opp.dailyRegime.replaceAll('_', ' '),
          style: const TextStyle(color: PkTheme.muted, fontSize: 12),
        ),
        const SizedBox(height: 6),
        Container(
          padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 3),
          decoration: BoxDecoration(
            color: _entryChipColor.withValues(alpha: 0.2),
            borderRadius: BorderRadius.circular(4),
            border: Border.all(color: _entryChipColor.withValues(alpha: 0.5)),
          ),
          child: Text(
            opp.entryLabel,
            style: TextStyle(
              fontSize: 11,
              fontWeight: FontWeight.w700,
              color: _entryChipColor,
              letterSpacing: 0.5,
            ),
          ),
        ),
        if (opp.expectedMoveDisplay != '—') ...[
          const SizedBox(height: 4),
          Text(
            'Expected Move: ${compactMove ? opp.compactExpectedMove : opp.expectedMoveDisplay}',
            style: const TextStyle(
              color: PkTheme.green,
              fontSize: 11,
              fontWeight: FontWeight.w600,
            ),
          ),
        ],
        if (!compactMove) ...[
          const SizedBox(height: 4),
          Text(
            'Entry Q ${opp.entryQualityScore} · Trend Q ${opp.trendQualityScore} · Risk Q ${opp.riskQualityScore}',
            style: const TextStyle(color: PkTheme.muted, fontSize: 11),
          ),
        ],
        Text(
          'EMA20 ${opp.distanceFromEma20Pct.toStringAsFixed(1)}% · EMA50 ${opp.distanceFromEma50Pct.toStringAsFixed(1)}%',
          style: const TextStyle(color: PkTheme.text, fontSize: 11),
        ),
        if (opp.isShort)
          Text(
            'Breakdown ${opp.breakdownStrength} · Reclaim ${opp.reclaimFailure}',
            style: const TextStyle(color: PkTheme.muted, fontSize: 11),
          ),
      ],
    );
  }

  Widget _gradeChip(String prefix, String grade, {required bool entryChip}) {
    final color = _gradeColorFor(grade, entryChip: entryChip);
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 6, vertical: 2),
      decoration: BoxDecoration(
        color: color.withValues(alpha: 0.25),
        borderRadius: BorderRadius.circular(4),
      ),
      child: Text(
        '$prefix: $grade',
        style: TextStyle(fontSize: 10, fontWeight: FontWeight.w700, color: color),
      ),
    );
  }

  List<Widget> _tradePlanRows(SwingOpportunity opp) {
    final plan = opp.activeTradePlan;
    if (plan == null || !plan.hasPlan) {
      return [
        _detailRow('Trend grade', opp.trendGradeLabel),
        _detailRow('Entry grade', opp.entryGradeLabel),
        _detailRow('Entry', opp.entryLabel),
      ];
    }
    final wait = opp.longEntryState == 'WAIT' || opp.putEntryState == 'LATE_SHORT';
    final rows = <Widget>[];
    if (plan.currentPrice > 0) {
      rows.add(_detailRow('Current price', _fmtPrice(plan.currentPrice)));
    }
    if (wait && plan.pullbackZone != null && plan.pullbackZone!.isNotEmpty) {
      rows.add(_detailRow('Pullback zone', plan.pullbackZone!));
    }
    if (plan.zoneReason != null && plan.zoneReason!.isNotEmpty) {
      rows.add(_detailRow('Reason', plan.zoneReason!));
    }
    if (plan.suggestedAction != null && plan.suggestedAction!.isNotEmpty) {
      rows.add(_detailRow('Suggested action', plan.suggestedAction!));
    }
    if (plan.idealEntryRange != '—') {
      rows.add(_detailRow('Ideal entry', plan.idealEntryRange));
    }
    if (plan.aggressiveEntry != '—') {
      rows.add(_detailRow('Aggressive entry', plan.aggressiveEntry));
    }
    if (!wait && plan.pullbackZone != null && plan.pullbackZone!.isNotEmpty) {
      rows.add(_detailRow('Pullback zone', plan.pullbackZone!));
    }
    if (plan.riskStop != '—') {
      final stop = plan.riskStopPrice != null
          ? '${plan.riskStop} (${_fmtPrice(plan.riskStopPrice!)})'
          : plan.riskStop;
      rows.add(_detailRow('Risk stop', stop));
    }
    if (plan.profitTarget != '—') {
      rows.add(_detailRow('Profit target', plan.profitTarget));
    }
    if (plan.expectedHold != '—') {
      rows.add(_detailRow('Expected hold', plan.expectedHold));
    }
    if (plan.expectedMove != '—') {
      rows.add(_detailRow('Expected move', plan.expectedMove));
    }
    if (plan.riskReward != '—') {
      rows.add(_detailRow('Risk / reward', plan.riskReward));
    }
    rows.addAll([
      _detailRow('Trend grade', opp.trendGradeLabel),
      _detailRow('Entry grade', opp.entryGradeLabel),
      _detailRow('Entry', opp.entryLabel),
    ]);
    return rows;
  }

  String _fmtPrice(double v) => v >= 200 ? v.toStringAsFixed(0) : v.toStringAsFixed(2);

  Widget _detailRow(String label, String value) {
    return Padding(
      padding: const EdgeInsets.only(bottom: 4),
      child: Row(
        children: [
          SizedBox(
            width: 120,
            child: Text(label, style: const TextStyle(color: PkTheme.muted, fontSize: 11)),
          ),
          Expanded(
            child: Text(value, style: const TextStyle(color: PkTheme.text, fontSize: 12)),
          ),
        ],
      ),
    );
  }
}
