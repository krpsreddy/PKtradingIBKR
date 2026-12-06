import 'package:flutter/material.dart';

import '../core/theme/pk_theme.dart';
import '../core/util/formatters.dart';
import '../features/positions/position_detail_screen.dart';
import '../models/mark_provenance.dart';
import '../models/paper_position.dart';

class PositionCard extends StatefulWidget {
  const PositionCard({super.key, required this.position, this.advisory});

  final PaperPosition position;
  final String? advisory;

  @override
  State<PositionCard> createState() => _PositionCardState();
}

class _PositionCardState extends State<PositionCard> {
  bool _expanded = false;

  @override
  Widget build(BuildContext context) {
    final position = widget.position;
    final entry = position.avgEntry;
    final current = position.currentPrice;
    final qty = position.quantity ?? 0;
    final pnl = position.unrealizedPnL;
    final pct = position.unrealizedPnLPercent;
    final mark = MarkProvenance.from(position);
    final pnlColor = mark.live ? ((pnl ?? 0) >= 0 ? PkTheme.green : PkTheme.red) : PkTheme.text;
    final days = position.daysOpen;
    final simulated = position.recordKind == 'Simulated research';
    final ibkr = position.recordKind == 'IBKR paper';
    final accent = simulated ? PkTheme.orange : (ibkr ? PkTheme.green : PkTheme.border);
    final source = _supplied(position.executionSource);
    final orderId = _supplied(position.ibkrOrderId) ?? _supplied(position.brokerOrderId);

    return Card(
      margin: const EdgeInsets.only(bottom: 8),
      shape: RoundedRectangleBorder(
        borderRadius: BorderRadius.circular(PkTheme.radius),
        side: BorderSide(color: accent.withValues(alpha: simulated || ibkr ? 0.8 : 0.4), width: simulated || ibkr ? 1.4 : 1),
      ),
      child: InkWell(
        onTap: () => Navigator.of(context).push(
          MaterialPageRoute<void>(
            builder: (_) => PositionDetailScreen(position: position),
          ),
        ),
        borderRadius: BorderRadius.circular(PkTheme.radius),
        child: Padding(
        padding: const EdgeInsets.all(PkTheme.cardPad),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Row(
              children: [
                Container(width: 4, height: 16, color: accent),
                const SizedBox(width: 8),
                Text(position.symbol, style: const TextStyle(fontSize: 16, fontWeight: FontWeight.w800)),
                const Spacer(),
                if (position.recordKind != null)
                  Text(
                    position.recordKind!,
                    style: TextStyle(
                      fontSize: 11,
                      fontWeight: FontWeight.w700,
                      color: simulated ? PkTheme.orange : (ibkr ? PkTheme.green : PkTheme.muted),
                    ),
                  ),
              ],
            ),
            if (simulated || position.simulatedFill == true)
              const Padding(
                padding: EdgeInsets.only(top: 2),
                child: Text(
                  'Simulated fill. Not an IBKR fill.',
                  style: TextStyle(fontSize: 10, color: PkTheme.orange),
                ),
              ),
            Text(
              '${formatLifecycleLabel(position.orderStatus ?? position.status)} · ${formatRegimeLabel(position.regime)}',
              style: const TextStyle(fontSize: 10, color: PkTheme.muted),
            ),
            const SizedBox(height: 10),
            _row('Entry', formatPrice(entry)),
            _row(mark.live ? 'Live price' : 'Price', formatPrice(current)),
            Text(mark.caption, style: const TextStyle(fontSize: 10, height: 1.3, color: PkTheme.muted)),
            if (pnl != null) ...[
              const SizedBox(height: 6),
              Text(mark.live ? 'Live PnL' : 'Snapshot PnL', style: const TextStyle(fontSize: 11, color: PkTheme.muted)),
              Text(
                '${formatUsd(pnl)} (${formatPct(pct)})',
                style: TextStyle(fontSize: 15, fontWeight: FontWeight.w700, color: pnlColor),
              ),
            ],
            _row('Open', days == null ? '—' : '${days}d'),
            if (position.quantity != null) _row('Qty', '$qty'),
            if (position.realizedR != null) _row('Realized', '${formatR(position.realizedR)}R'),
            if ((position.exitSuggestion ?? widget.advisory)?.isNotEmpty == true) ...[
              const SizedBox(height: 8),
              Text(
                position.exitSuggestion ?? widget.advisory!,
                style: const TextStyle(fontSize: 11, color: PkTheme.orange),
              ),
            ],
            const SizedBox(height: 4),
            InkWell(
              onTap: () => setState(() => _expanded = !_expanded),
              child: Row(
                children: [
                  Text(
                    'Execution Details',
                    style: TextStyle(fontSize: 11, fontWeight: FontWeight.w700, color: PkTheme.muted.withValues(alpha: 0.9)),
                  ),
                  const Spacer(),
                  Icon(_expanded ? Icons.expand_less : Icons.expand_more, size: 18, color: PkTheme.muted),
                ],
              ),
            ),
            if (_expanded) ...[
              const SizedBox(height: 8),
              if (source != null) _row('Source', formatLifecycleLabel(source)),
              if (position.orderStatus != null && position.orderStatus!.trim().isNotEmpty)
                _row('Order Status', formatLifecycleLabel(position.orderStatus)),
              if (orderId != null) _row('IBKR order', orderId),
              if (position.exitIbkrOrderId != null) ...[
                _row('Exit Order', '${position.exitIbkrOrderId}'),
                _row('Exit Status', formatLifecycleLabel(position.exitOrderLifecycle ?? position.exitOrderStatus)),
              ],
              if (position.brokerPermId != null) _row('Perm Id', position.brokerPermId!),
              _row('Submitted', formatDateTimeMs(position.submittedTimeMs)),
              _row('Filled', formatDateTimeMs(position.filledTimeMs)),
              _row('Fill Price', formatPrice(position.fillPrice)),
              _row('Limit Price', formatPrice(position.limitPrice ?? position.limitEntryPrice)),
            ],
          ],
        ),
      ),
      ),
    );
  }

  static String? _supplied(String? raw) {
    final value = raw?.trim();
    if (value == null || value.isEmpty || value == 'N/A' || value == 'null') return null;
    return value;
  }

  Widget _row(String k, String v) {
    return Padding(
      padding: const EdgeInsets.symmetric(vertical: 3),
      child: Row(
        mainAxisAlignment: MainAxisAlignment.spaceBetween,
        children: [
          Text(k, style: const TextStyle(fontSize: 12, color: PkTheme.muted)),
          Flexible(
            child: Text(v, style: const TextStyle(fontSize: 12, fontWeight: FontWeight.w600), textAlign: TextAlign.end),
          ),
        ],
      ),
    );
  }
}
