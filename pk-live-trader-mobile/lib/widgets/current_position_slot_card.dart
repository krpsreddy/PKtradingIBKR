import 'package:flutter/material.dart';

import '../core/theme/pk_theme.dart';
import '../core/util/formatters.dart';
import '../models/current_position_slot.dart';

/// Phase 233/234 — explains which symbol occupies the single paper slot.
class CurrentPositionSlotCard extends StatelessWidget {
  const CurrentPositionSlotCard({super.key, required this.slot});

  final CurrentPositionSlot? slot;

  @override
  Widget build(BuildContext context) {
    if (slot == null) {
      return const _Shell(
        child: Text(
          'No active position — slot available for next entry',
          style: TextStyle(fontSize: 11, color: PkTheme.muted),
        ),
      );
    }

    final s = slot!;
    final pnlColor = (s.unrealizedPnL ?? 0) >= 0 ? PkTheme.green : PkTheme.red;
    final fill = s.fillPrice ?? s.entryPrice;

    return _Shell(
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          const Text(
            'CURRENT POSITION SLOT',
            style: TextStyle(fontSize: 10, fontWeight: FontWeight.w700, color: PkTheme.muted, letterSpacing: 1),
          ),
          const SizedBox(height: 8),
          Text(s.symbol, style: const TextStyle(fontSize: 18, fontWeight: FontWeight.w800)),
          Text(formatRegimeLabel(s.regime), style: const TextStyle(fontSize: 10, color: PkTheme.muted)),
          const SizedBox(height: 8),
          _row('Source', formatLifecycleLabel(s.executionSource)),
          _row('Status', formatLifecycleLabel(s.orderStatus)),
          _row('Broker Order', s.brokerOrderId ?? 'N/A'),
          _row('Fill', formatPrice(fill)),
          _row('Current', formatPrice(s.currentPrice)),
          if (s.unrealizedPnLPercent != null) ...[
            const SizedBox(height: 4),
            Text(
              'PnL: ${formatPct(s.unrealizedPnLPercent)}',
              style: TextStyle(fontSize: 13, fontWeight: FontWeight.w700, color: pnlColor),
            ),
          ],
          _row('Open', '${s.daysOpen}d'),
          _row('Telegram', s.telegramEntryAlertSent ? 'SENT' : 'pending'),
        ],
      ),
    );
  }

  Widget _row(String k, String v) {
    return Padding(
      padding: const EdgeInsets.symmetric(vertical: 2),
      child: Row(
        mainAxisAlignment: MainAxisAlignment.spaceBetween,
        children: [
          Text(k, style: const TextStyle(fontSize: 11, color: PkTheme.muted)),
          Text(v, style: const TextStyle(fontSize: 11, fontWeight: FontWeight.w600)),
        ],
      ),
    );
  }
}

class _Shell extends StatelessWidget {
  const _Shell({required this.child});

  final Widget child;

  @override
  Widget build(BuildContext context) {
    return Container(
      width: double.infinity,
      padding: const EdgeInsets.all(12),
      decoration: BoxDecoration(
        color: PkTheme.panel,
        borderRadius: BorderRadius.circular(10),
        border: Border.all(color: PkTheme.border),
      ),
      child: child,
    );
  }
}
