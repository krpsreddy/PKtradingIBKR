import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../core/theme/pk_theme.dart';
import '../../core/util/formatters.dart';
import '../../models/mark_provenance.dart';
import '../../models/paper_position.dart';
import '../../services/api/paper_execution_api.dart';
import '../../services/polling/live_trader_repository.dart';

class PositionDetailScreen extends ConsumerStatefulWidget {
  const PositionDetailScreen({super.key, required this.position});

  final PaperPosition position;

  @override
  ConsumerState<PositionDetailScreen> createState() => _PositionDetailScreenState();
}

class _PositionDetailScreenState extends ConsumerState<PositionDetailScreen> {
  bool _busy = false;
  String? _error;

  PaperPosition get _position {
    final snap = ref.watch(liveTerminalProvider).snapshot;
    final list = snap?.activePositions ?? [];
    for (final p in list) {
      if (p.id == widget.position.id) return p;
    }
    return widget.position;
  }

  Future<void> _exitMarket() async {
    setState(() {
      _busy = true;
      _error = null;
    });
    try {
      await ref.read(paperExecutionApiProvider).exitMarket(_position.id);
      await ref.read(liveTerminalProvider.notifier).refreshNow();
      if (mounted) Navigator.of(context).pop();
    } catch (e) {
      setState(() => _error = e.toString());
    } finally {
      if (mounted) setState(() => _busy = false);
    }
  }

  Future<void> _exitLimit() async {
    final controller = TextEditingController(
      text: _position.currentPrice?.toStringAsFixed(2) ?? '',
    );
    final price = await showDialog<double>(
      context: context,
      builder: (ctx) => AlertDialog(
        title: const Text('Exit Limit'),
        content: TextField(
          controller: controller,
          keyboardType: const TextInputType.numberWithOptions(decimal: true),
          decoration: const InputDecoration(labelText: 'Limit Price'),
        ),
        actions: [
          TextButton(onPressed: () => Navigator.pop(ctx), child: const Text('Cancel')),
          FilledButton(
            onPressed: () {
              final v = double.tryParse(controller.text.trim());
              if (v == null || v <= 0) return;
              Navigator.pop(ctx, v);
            },
            child: const Text('Submit'),
          ),
        ],
      ),
    );
    if (price == null) return;
    setState(() {
      _busy = true;
      _error = null;
    });
    try {
      await ref.read(paperExecutionApiProvider).exitLimit(_position.id, price);
      await ref.read(liveTerminalProvider.notifier).refreshNow();
    } catch (e) {
      setState(() => _error = e.toString());
    } finally {
      if (mounted) setState(() => _busy = false);
    }
  }

  Future<void> _cancelExit() async {
    setState(() {
      _busy = true;
      _error = null;
    });
    try {
      await ref.read(paperExecutionApiProvider).cancelExit(_position.id);
      await ref.read(liveTerminalProvider.notifier).refreshNow();
    } catch (e) {
      setState(() => _error = e.toString());
    } finally {
      if (mounted) setState(() => _busy = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    final p = _position;
    final hasExit = p.exitIbkrOrderId != null;
    final exitCancellable = hasExit &&
        p.exitOrderLifecycle != null &&
        !{'FILLED', 'CANCELLED', 'REJECTED'}.contains(p.exitOrderLifecycle);

    return Scaffold(
      appBar: AppBar(title: Text(p.symbol)),
      body: ListView(
        padding: const EdgeInsets.all(12),
        children: [
          Text('${formatLifecycleLabel(p.executionSource)} · ${formatLifecycleLabel(p.orderStatus ?? p.status)}',
              style: const TextStyle(fontSize: 11, color: PkTheme.muted)),
          if (p.simulatedFill == true)
            const Padding(
              padding: EdgeInsets.only(top: 6),
              child: Text('Simulated fill. Not an IBKR fill.', style: TextStyle(fontSize: 12, color: PkTheme.orange)),
            ),
          const SizedBox(height: 12),
          _row('Source', p.executionSource == null || p.executionSource!.trim().isEmpty ? '—' : formatLifecycleLabel(p.executionSource)),
          _row('Order Status', formatLifecycleLabel(p.orderStatus)),
          if ((p.ibkrOrderId?.trim().isNotEmpty ?? false) && p.ibkrOrderId != 'N/A')
            _row('IBKR order', p.ibkrOrderId!.trim()),
          _row('Qty', p.quantity == null ? '—' : '${p.quantity}'),
          _row('Entry', formatPrice(p.avgEntry)),
          _row('Current', formatPrice(p.currentPrice)),
          _row('Mark', MarkProvenance.from(p).caption),
          if (p.unrealizedPnL != null) _row('PnL', formatUsd(p.unrealizedPnL)),
          const SizedBox(height: 16),
          const Text('MANUAL EXIT', style: TextStyle(fontSize: 11, fontWeight: FontWeight.w700, color: PkTheme.muted, letterSpacing: 1.2)),
          const SizedBox(height: 8),
          if (_error != null) ...[
            Text(_error!, style: const TextStyle(fontSize: 11, color: PkTheme.red)),
            const SizedBox(height: 8),
          ],
          FilledButton(
            onPressed: _busy || hasExit ? null : _exitMarket,
            style: FilledButton.styleFrom(backgroundColor: PkTheme.red),
            child: const Text('EXIT MARKET'),
          ),
          const SizedBox(height: 8),
          OutlinedButton(
            onPressed: _busy || hasExit ? null : _exitLimit,
            child: const Text('EXIT LIMIT'),
          ),
          const SizedBox(height: 20),
          const Text('OPEN EXIT ORDERS', style: TextStyle(fontSize: 11, fontWeight: FontWeight.w700, color: PkTheme.muted, letterSpacing: 1.2)),
          const SizedBox(height: 8),
          if (!hasExit)
            const Text('No open exit orders', style: TextStyle(color: PkTheme.muted, fontSize: 12))
          else ...[
            _row('Order Id', '${p.exitIbkrOrderId}'),
            _row('Type', p.exitOrderType ?? '—'),
            _row('Status', formatLifecycleLabel(p.exitOrderLifecycle ?? p.exitOrderStatus)),
            if (p.exitLimitPrice != null) _row('Limit', formatPrice(p.exitLimitPrice)),
            if (exitCancellable) ...[
              const SizedBox(height: 8),
              OutlinedButton(
                onPressed: _busy ? null : _cancelExit,
                child: const Text('CANCEL ORDER'),
              ),
            ],
          ],
        ],
      ),
    );
  }

  Widget _row(String k, String v) {
    return Padding(
      padding: const EdgeInsets.symmetric(vertical: 4),
      child: Row(
        mainAxisAlignment: MainAxisAlignment.spaceBetween,
        children: [
          Text(k, style: const TextStyle(fontSize: 12, color: PkTheme.muted)),
          Flexible(child: Text(v, style: const TextStyle(fontSize: 12, fontWeight: FontWeight.w600), textAlign: TextAlign.end)),
        ],
      ),
    );
  }
}
