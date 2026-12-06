import 'package:flutter/material.dart';

import '../core/theme/pk_theme.dart';
import '../core/util/formatters.dart';
import '../features/positions/position_detail_screen.dart';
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
    final pnlColor = (pnl ?? 0) >= 0 ? PkTheme.green : PkTheme.red;
    final days = position.daysOpen ?? 0;

    return Card(
      margin: const EdgeInsets.only(bottom: 8),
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
                Text(position.symbol, style: const TextStyle(fontSize: 16, fontWeight: FontWeight.w800)),
                const Spacer(),
                if (position.recordKind != null)
                  Text(
                    position.recordKind!,
                    style: TextStyle(
                      fontSize: 11,
                      fontWeight: FontWeight.w700,
                      color: position.recordKind == 'Simulated research' ? PkTheme.orange : PkTheme.green,
                    ),
                  ),
              ],
            ),
            Text(
              '${formatLifecycleLabel(position.orderStatus ?? position.status)} · ${formatRegimeLabel(position.regime)}',
              style: const TextStyle(fontSize: 10, color: PkTheme.muted),
            ),
            const SizedBox(height: 10),
            _row('Entry', formatPrice(entry)),
            _row('Current', formatPrice(current)),
            if (pnl != null) ...[
              const SizedBox(height: 6),
              const Text('PnL:', style: TextStyle(fontSize: 11, color: PkTheme.muted)),
              Text(
                '${formatUsd(pnl)} (${formatPct(pct)})',
                style: TextStyle(fontSize: 15, fontWeight: FontWeight.w700, color: pnlColor),
              ),
            ],
            _row('Open', '${days}d'),
            if (qty > 0) _row('Qty', '$qty'),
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
              _row('Source', formatLifecycleLabel(position.executionSource)),
              _row('Order Status', formatLifecycleLabel(position.orderStatus)),
              _row('Order Id', position.brokerOrderId ?? 'N/A'),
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
