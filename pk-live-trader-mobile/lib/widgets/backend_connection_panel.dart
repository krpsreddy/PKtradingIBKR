import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../core/config/app_config.dart';
import '../core/config/backend_config.dart';
import '../core/config/backend_link_mode.dart';
import '../core/theme/pk_theme.dart';

/// Local Mac preset + manual IP — Monitor screen.
class BackendConnectionPanel extends ConsumerStatefulWidget {
  const BackendConnectionPanel({super.key});

  @override
  ConsumerState<BackendConnectionPanel> createState() =>
      _BackendConnectionPanelState();
}

class _BackendConnectionPanelState
    extends ConsumerState<BackendConnectionPanel> {
  final _manualController = TextEditingController();

  @override
  void dispose() {
    _manualController.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final cfg = ref.watch(backendConfigProvider);
    final notifier = ref.read(backendConfigProvider.notifier);
    final macLan = AppConfig.localMacLanPreset;
    final macLanSelected = cfg.linkMode == BackendLinkMode.localMac;

    if (cfg.linkMode == BackendLinkMode.manual &&
        _manualController.text.isEmpty) {
      _manualController.text = cfg.addressLabel;
    }

    Future<void> selectLocalMac() async {
      if (cfg.switching) return;
      if (macLanSelected) return;
      final result =
          await notifier.trySetManualHost(AppConfig.localMacLanApiBase);
      if (!context.mounted) return;
      _showResult(context, result.error, result.info);
    }

    Future<void> connectManual() async {
      final result = await notifier.trySetManualHost(_manualController.text);
      if (!context.mounted) return;
      _showResult(context, result.error, result.info);
    }

    return Card(
      color: PkTheme.panel,
      margin: EdgeInsets.zero,
      child: Padding(
        padding: const EdgeInsets.all(12),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            const Text(
              'BACKEND CONNECTION',
              style: TextStyle(
                fontSize: 11,
                fontWeight: FontWeight.w700,
                color: PkTheme.muted,
                letterSpacing: 1.2,
              ),
            ),
            const SizedBox(height: 8),
            if (cfg.switching)
              const Padding(
                padding: EdgeInsets.only(bottom: 8),
                child: Row(
                  children: [
                    SizedBox(
                      width: 14,
                      height: 14,
                      child: CircularProgressIndicator(
                          strokeWidth: 2, color: PkTheme.green),
                    ),
                    SizedBox(width: 8),
                    Text('Connecting…',
                        style: TextStyle(fontSize: 12, color: PkTheme.muted)),
                  ],
                ),
              ),
            Container(
              width: double.infinity,
              padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 8),
              decoration: BoxDecoration(
                color: PkTheme.bg,
                borderRadius: BorderRadius.circular(6),
                border: Border.all(color: PkTheme.green.withValues(alpha: 0.4)),
              ),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(
                    'Connected · ${cfg.modeLabel}',
                    style: const TextStyle(
                        fontSize: 11,
                        color: PkTheme.green,
                        fontWeight: FontWeight.w600),
                  ),
                  const SizedBox(height: 2),
                  Text(
                    cfg.apiBase,
                    style: const TextStyle(fontSize: 11, color: PkTheme.text),
                  ),
                  Text(
                    'IP ${cfg.addressLabel}',
                    style: const TextStyle(fontSize: 11, color: PkTheme.muted),
                  ),
                ],
              ),
            ),
            if (cfg.lastError != null) ...[
              const SizedBox(height: 6),
              Text(cfg.lastError!,
                  style: const TextStyle(fontSize: 11, color: PkTheme.red)),
            ],
            const SizedBox(height: 10),
            _PresetTile(
              label: macLan.label,
              address: macLan.address,
              selected: macLanSelected,
              onTap: cfg.ready && !cfg.switching ? selectLocalMac : null,
            ),
            const SizedBox(height: 12),
            const Text('Manual IP',
                style: TextStyle(
                    fontSize: 11,
                    fontWeight: FontWeight.w600,
                    color: PkTheme.muted)),
            const SizedBox(height: 6),
            Row(
              children: [
                Expanded(
                  child: TextField(
                    controller: _manualController,
                    style: const TextStyle(fontSize: 13, color: PkTheme.text),
                    decoration: const InputDecoration(
                      hintText: '100.82.103.68 or host:8180',
                      hintStyle: TextStyle(fontSize: 12, color: PkTheme.muted),
                      isDense: true,
                      contentPadding:
                          EdgeInsets.symmetric(horizontal: 10, vertical: 10),
                      border: OutlineInputBorder(),
                    ),
                    keyboardType: TextInputType.url,
                    textInputAction: TextInputAction.done,
                    onSubmitted: (_) => connectManual(),
                  ),
                ),
                const SizedBox(width: 8),
                FilledButton(
                  onPressed: cfg.switching ? null : connectManual,
                  style: FilledButton.styleFrom(
                    backgroundColor: PkTheme.green,
                    foregroundColor: Colors.black,
                    padding: const EdgeInsets.symmetric(
                        horizontal: 14, vertical: 12),
                  ),
                  child: const Text('Connect',
                      style:
                          TextStyle(fontSize: 12, fontWeight: FontWeight.w700)),
                ),
              ],
            ),
            if (cfg.linkMode == BackendLinkMode.manual)
              Padding(
                padding: const EdgeInsets.only(top: 6),
                child: Text(
                  'Using manual host ${cfg.addressLabel}',
                  style: const TextStyle(fontSize: 10, color: PkTheme.green),
                ),
              ),
          ],
        ),
      ),
    );
  }

  void _showResult(BuildContext context, String? error, String? info) {
    if (error != null) {
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(
          content: Text(error, style: const TextStyle(fontSize: 12)),
          backgroundColor: PkTheme.red.withValues(alpha: 0.9),
          duration: const Duration(seconds: 5),
        ),
      );
    } else if (info != null) {
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(
          content: Text(info, style: const TextStyle(fontSize: 12)),
          duration: const Duration(seconds: 3),
        ),
      );
    }
  }
}

class _PresetTile extends StatelessWidget {
  const _PresetTile({
    required this.label,
    required this.address,
    required this.selected,
    required this.onTap,
  });

  final String label;
  final String address;
  final bool selected;
  final VoidCallback? onTap;

  @override
  Widget build(BuildContext context) {
    return Padding(
      padding: const EdgeInsets.only(bottom: 6),
      child: Material(
        color: selected ? PkTheme.green.withValues(alpha: 0.12) : PkTheme.bg,
        borderRadius: BorderRadius.circular(6),
        child: InkWell(
          onTap: onTap,
          borderRadius: BorderRadius.circular(6),
          child: Container(
            padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 8),
            decoration: BoxDecoration(
              borderRadius: BorderRadius.circular(6),
              border: Border.all(
                color: selected
                    ? PkTheme.green
                    : PkTheme.muted.withValues(alpha: 0.25),
              ),
            ),
            child: Row(
              children: [
                Icon(
                  selected
                      ? Icons.radio_button_checked
                      : Icons.radio_button_off,
                  size: 18,
                  color: selected ? PkTheme.green : PkTheme.muted,
                ),
                const SizedBox(width: 10),
                Expanded(
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Text(
                        label,
                        style: TextStyle(
                          fontSize: 13,
                          fontWeight: FontWeight.w600,
                          color: selected ? PkTheme.green : PkTheme.text,
                        ),
                      ),
                      Text(
                        address,
                        style:
                            const TextStyle(fontSize: 12, color: PkTheme.muted),
                      ),
                    ],
                  ),
                ),
              ],
            ),
          ),
        ),
      ),
    );
  }
}
