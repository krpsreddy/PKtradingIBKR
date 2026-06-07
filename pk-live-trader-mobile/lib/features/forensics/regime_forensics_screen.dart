import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../core/theme/pk_theme.dart';
import '../../core/util/formatters.dart';
import '../../models/regime_decision_audit.dart';
import '../../services/api/scanner_audit_api.dart';

/// Phase 237 — regime evolution timeline + score breakdown for one symbol.
class RegimeForensicsScreen extends ConsumerStatefulWidget {
  const RegimeForensicsScreen({super.key, required this.symbol});

  final String symbol;

  @override
  ConsumerState<RegimeForensicsScreen> createState() => _RegimeForensicsScreenState();
}

class _RegimeForensicsScreenState extends ConsumerState<RegimeForensicsScreen> {
  RegimeDecisionAudit? _audit;
  String? _error;
  bool _loading = true;

  @override
  void initState() {
    super.initState();
    _load();
  }

  Future<void> _load() async {
    setState(() {
      _loading = true;
      _error = null;
    });
    try {
      final audit = await ref.read(scannerAuditApiProvider).decisionAudit(widget.symbol);
      if (!mounted) return;
      setState(() {
        _audit = audit;
        _loading = false;
      });
    } catch (e) {
      if (!mounted) return;
      setState(() {
        _error = e.toString();
        _loading = false;
      });
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      backgroundColor: PkTheme.bg,
      appBar: AppBar(
        title: Text('${widget.symbol} Regime Forensics',
            style: const TextStyle(fontSize: 16, fontWeight: FontWeight.w700)),
        backgroundColor: PkTheme.bg,
        actions: [
          IconButton(icon: const Icon(Icons.refresh), onPressed: _load),
        ],
      ),
      body: _loading
          ? const Center(child: CircularProgressIndicator(strokeWidth: 2))
          : _error != null
              ? Center(child: Text(_error!, style: const TextStyle(color: PkTheme.red)))
              : _audit?.latest == null
                  ? const Center(
                      child: Text(
                        'No regime audit yet — enable scanning and wait for a scan cycle.',
                        style: TextStyle(color: PkTheme.muted, fontSize: 12),
                        textAlign: TextAlign.center,
                      ),
                    )
                  : ListView(
                      padding: const EdgeInsets.all(12),
                      children: [
                        _detailCard(_audit!.latest!),
                        const SizedBox(height: 12),
                        const Text(
                          'REGIME TIMELINE',
                          style: TextStyle(
                            fontSize: 11,
                            fontWeight: FontWeight.w700,
                            color: PkTheme.muted,
                            letterSpacing: 1.2,
                          ),
                        ),
                        const SizedBox(height: 8),
                        ..._audit!.timeline.reversed.map(_timelineRow),
                      ],
                    ),
    );
  }

  Widget _detailCard(RegimeDecisionDetail d) {
    return Container(
      padding: const EdgeInsets.all(12),
      decoration: BoxDecoration(
        color: PkTheme.panel,
        borderRadius: BorderRadius.circular(8),
        border: Border.all(color: PkTheme.border),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Text(
            'Selected: ${formatRegimeLabel(d.finalRegime)}',
            style: const TextStyle(fontSize: 15, fontWeight: FontWeight.w800),
          ),
          Text(
            '${d.winningEngine} · score ${d.winningScore} · rank #${d.scannerRank}',
            style: const TextStyle(fontSize: 10, color: PkTheme.muted),
          ),
          const SizedBox(height: 8),
          Text(
            'Bullish display ${formatRegimeLabel(d.bullishDisplayRegime)} · '
            'Bearish ${formatLifecycleLabel(d.bearishLifecycle)}',
            style: const TextStyle(fontSize: 10, color: PkTheme.muted),
          ),
          const SizedBox(height: 10),
          _scoreLine('Compression Breakout', d.bullish.compressionBreakoutScore),
          _scoreLine('Early Expansion', d.bullish.earlyExpansionScore),
          _scoreLine('Continuation', d.bullish.continuationScore),
          _scoreLine('Second Leg', d.bullish.secondLegScore),
          const Divider(height: 16),
          _scoreLine('Early Weakness', d.bearish.earlyWeaknessScore, bearish: true),
          _scoreLine('Failed Trend', d.bearish.failedTrendScore, bearish: true),
          _scoreLine('Distribution', d.bearish.distributionScore, bearish: true),
          _scoreLine('Rollover', d.bearish.rolloverScore, bearish: true),
          const Divider(height: 16),
          Text(
            'PM ${d.premarket.pmState} · score ${d.premarket.pmScore} · penalty ${d.premarket.pmPenalty} · gap ${d.premarket.gapPct.toStringAsFixed(1)}%',
            style: const TextStyle(fontSize: 10, color: PkTheme.muted),
          ),
          Text(
            'Rank inputs: conviction ${d.ranking.conviction} · dominance ${d.ranking.dominance} · '
            'persist ${d.ranking.persistence}s · RVOL ${d.ranking.rvol.toStringAsFixed(2)} · integrity ${d.ranking.integrity}',
            style: const TextStyle(fontSize: 10, color: PkTheme.muted),
          ),
          if (d.trace.penaltyReasons.isNotEmpty) ...[
            const SizedBox(height: 8),
            const Text('Penalties', style: TextStyle(fontSize: 10, fontWeight: FontWeight.w700)),
            ...d.trace.penaltyReasons.map(
              (p) => Text('• $p', style: const TextStyle(fontSize: 10, color: PkTheme.orange)),
            ),
          ],
          const SizedBox(height: 8),
          Text(d.trace.summaryReason, style: const TextStyle(fontSize: 10, color: PkTheme.muted)),
        ],
      ),
    );
  }

  Widget _scoreLine(String label, int score, {bool bearish = false}) {
    return Padding(
      padding: const EdgeInsets.symmetric(vertical: 2),
      child: Row(
        children: [
          Expanded(child: Text(label, style: const TextStyle(fontSize: 11))),
          Text(
            '$score',
            style: TextStyle(
              fontSize: 12,
              fontWeight: FontWeight.w700,
              color: score > 70
                  ? (bearish ? PkTheme.red : PkTheme.green)
                  : PkTheme.muted,
            ),
          ),
        ],
      ),
    );
  }

  Widget _timelineRow(RegimeTimelineEntry e) {
    return Container(
      margin: const EdgeInsets.only(bottom: 6),
      padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 8),
      decoration: BoxDecoration(
        color: PkTheme.panel,
        borderRadius: BorderRadius.circular(6),
        border: Border.all(color: PkTheme.border),
      ),
      child: Row(
        children: [
          Text(e.timeLabel, style: const TextStyle(fontSize: 11, fontWeight: FontWeight.w700)),
          const SizedBox(width: 8),
          Expanded(
            child: Text(
              '${formatRegimeLabel(e.finalRegime)} · ${e.winningEngine}',
              style: const TextStyle(fontSize: 10),
            ),
          ),
          Text(
            'B${e.topBullishScore}/R${e.topBearishScore}',
            style: const TextStyle(fontSize: 10, color: PkTheme.muted),
          ),
        ],
      ),
    );
  }
}
