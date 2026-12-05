import 'dart:convert';

import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../../core/config/scanner_ui_config.dart';
import '../../core/config/scanner_ui_settings.dart';
import '../../core/theme/pk_theme.dart';
import '../../models/scanner_v2_models.dart';
import 'scanner_v2_controller.dart';

/// Stock Scanner (Python Scanner v2). Research / decision support.
/// Does not place orders. During the regular session it reads existing
/// /api/quotes so the morning Qualified plan can show READY or WAIT.
class ScannerV2Screen extends ConsumerStatefulWidget {
  const ScannerV2Screen({super.key});

  @override
  ConsumerState<ScannerV2Screen> createState() => _ScannerV2ScreenState();
}

class _ScannerV2ScreenState extends ConsumerState<ScannerV2Screen> {
  final _pinController = TextEditingController();
  final _urlController = TextEditingController();
  final _searchController = TextEditingController();
  bool _settingsOpen = false;

  @override
  void dispose() {
    _pinController.dispose();
    _urlController.dispose();
    _searchController.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final view = ref.watch(scannerV2ControllerProvider);
    final settings = ref.watch(scannerUiSettingsProvider);
    final latest = view.status?.latest;
    final runner = view.runner;
    final counts = latest?.counts;
    final sections = uniqueSections(view.status?.rows ?? const []);

    return ListView(
      padding: const EdgeInsets.fromLTRB(12, 8, 12, 24),
      children: [
        _Header(dotKind: view.dotKind, dotLabel: view.dotLabel),
        const SizedBox(height: 12),
        if (view.pinRequired)
          _PinCard(
            controller: _pinController,
            busy: view.connecting,
            error: view.error,
            onSubmit: () {
              ref
                  .read(scannerV2ControllerProvider.notifier)
                  .submitPin(_pinController.text);
              _pinController.clear();
            },
          ),
        if (view.authorized) ...[
          _ScanSection(
            lastScan: latest?.scanTimeEt,
            statusLabel: view.statusLabel,
            running: view.isRunning,
            enabled: view.scanButtonEnabled,
            elapsedS: runner?.elapsedS,
            intraday: runner?.intraday,
            logTail: runner?.logTail ?? const [],
            marketNote: _marketNote(view),
            error: view.error,
            onScan: () =>
                ref.read(scannerV2ControllerProvider.notifier).startScan(),
          ),
          const SizedBox(height: 12),
          _GrokToggle(
            enabled: view.status?.settings.grokNewsCheck == true,
            saving: view.savingGrok,
            banner: view.status?.grokNews.bannerText,
            stale: view.status?.grokNews.ageWarning == true,
            onChanged: (v) => ref
                .read(scannerV2ControllerProvider.notifier)
                .setGrokNewsCheck(v),
          ),
          const SizedBox(height: 12),
          if (latest != null && !latest.available)
            _UnavailableBanner(banner: latest.banner, reason: latest.reason),
          _SummaryCards(counts: counts),
          if (_extraCounts(counts) != null) ...[
            const SizedBox(height: 6),
            Text(
              _extraCounts(counts)!,
              style: const TextStyle(fontSize: 11, color: PkTheme.muted),
            ),
          ],
          if (_marketLine(latest) != null) ...[
            const SizedBox(height: 4),
            Text(
              _marketLine(latest)!,
              style: const TextStyle(fontSize: 11, color: PkTheme.muted),
            ),
          ],
          const SizedBox(height: 12),
          _Filters(
            searchController: _searchController,
            category: view.category,
            sections: sections,
            onSearch: (v) => ref
                .read(scannerV2ControllerProvider.notifier)
                .setSymbolQuery(v),
            onCategory: (v) =>
                ref.read(scannerV2ControllerProvider.notifier).setCategory(v),
          ),
          const SizedBox(height: 8),
          Text(
            '${view.visibleRows.length} of ${view.status?.rows.length ?? 0} rows',
            style: const TextStyle(fontSize: 11, color: PkTheme.muted),
          ),
          const SizedBox(height: 6),
          _ResultsTable(
            rows: view.visibleRows,
            regime: view.status?.latest.meta['regime']?.toString(),
            showGrok: view.status?.settings.grokNewsCheck == true,
            onMore: (row) => _openDetails(
              context,
              row,
              view.status?.scorePartLabels ?? const {},
              showGrok: view.status?.settings.grokNewsCheck == true,
            ),
          ),
        ] else if (view.offline) ...[
          Card(
            margin: EdgeInsets.zero,
            child: Padding(
              padding: const EdgeInsets.all(12),
              child: Text(
                view.error ?? 'Cannot reach ${settings.baseUrl}',
                style: const TextStyle(fontSize: 13, color: PkTheme.red),
              ),
            ),
          ),
          const SizedBox(height: 8),
          OutlinedButton(
            onPressed: view.connecting
                ? null
                : () =>
                    ref.read(scannerV2ControllerProvider.notifier).reconnect(),
            child: const Text('Retry'),
          ),
        ],
        const SizedBox(height: 16),
        _SettingsSection(
          open: _settingsOpen,
          onToggle: () {
            setState(() {
              _settingsOpen = !_settingsOpen;
              if (_settingsOpen && _urlController.text.isEmpty) {
                _urlController.text = settings.baseUrl;
              }
            });
          },
          settings: settings,
          urlController: _urlController,
        ),
      ],
    );
  }

  String _marketNote(ScannerV2ViewState view) {
    final market = view.status?.market;
    final base = market?.intradayWillBeUsed == true
        ? 'Regular session: the next scan will use --intraday (provisional; nothing can qualify).'
        : 'Next scan: routine command (scan.py --top 15), no --intraday. Session: ${market?.phase ?? 'n/a'}.';
    if (!view.usingMorningQualified) return base;
    return '$base Qualified names are the morning plan. Live quotes are checked against it.';
  }

  String? _extraCounts(ScannerCounts? c) {
    if (c == null) return null;
    final extras = <String>[];
    if (c.waitForPullback != null) {
      extras.add('Wait for pullback: ${c.waitForPullback}');
    }
    if (c.breakoutExtended != null) {
      extras.add('Breakout / extended: ${c.breakoutExtended}');
    }
    if (c.watchlistNames != null) {
      extras.add('Watchlist names: ${c.watchlistNames}');
    }
    return extras.isEmpty ? null : extras.join('  ·  ');
  }

  String? _marketLine(ScannerLatest? latest) {
    if (latest == null) return null;
    final meta = latest.meta;
    final bits = <String>[];
    if (meta['regime'] != null) bits.add('Regime ${meta['regime']}');
    if (meta['spy_close'] != null) {
      bits.add('SPY ${formatScannerValue(meta['spy_close'])}');
    }
    if (meta['last_bar'] != null) bits.add('last bar ${meta['last_bar']}');
    if (meta['run_status'] != null) bits.add('run ${meta['run_status']}');
    if (meta['intraday'] == true) bits.add('intraday');
    if (meta['runtime_s'] != null) bits.add('runtime ${meta['runtime_s']}s');
    return bits.isEmpty ? null : bits.join('  ·  ');
  }

  void _openDetails(
    BuildContext context,
    ScannerV2Row row,
    Map<String, String> scoreLabels, {
    bool showGrok = false,
  }) {
    showModalBottomSheet<void>(
      context: context,
      isScrollControlled: true,
      isDismissible: true,
      enableDrag: true,
      backgroundColor: PkTheme.panel,
      shape: const RoundedRectangleBorder(
        borderRadius: BorderRadius.vertical(top: Radius.circular(14)),
      ),
      builder: (_) => DraggableScrollableSheet(
        expand: false,
        initialChildSize: 0.75,
        minChildSize: 0.4,
        maxChildSize: 0.9,
        builder: (context, scroll) => _DetailsSheet(
          row: row,
          scoreLabels: scoreLabels,
          showGrok: showGrok,
          scrollController: scroll,
        ),
      ),
    );
  }
}

class _Header extends StatelessWidget {
  const _Header({required this.dotKind, required this.dotLabel});

  final ScannerDotKind dotKind;
  final String dotLabel;

  Color get _color => switch (dotKind) {
        ScannerDotKind.green => PkTheme.green,
        ScannerDotKind.yellow => PkTheme.yellow,
        ScannerDotKind.red => PkTheme.red,
        ScannerDotKind.gray => PkTheme.muted,
      };

  @override
  Widget build(BuildContext context) {
    return Row(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        const Expanded(
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Text(
                'Stock Scanner',
                style: TextStyle(
                    fontSize: 20,
                    fontWeight: FontWeight.w700,
                    color: PkTheme.text),
              ),
              SizedBox(height: 2),
              Text(
                'Python Scanner v2',
                style: TextStyle(fontSize: 13, color: PkTheme.muted),
              ),
            ],
          ),
        ),
        Row(
          children: [
            Container(
              width: 9,
              height: 9,
              decoration: BoxDecoration(color: _color, shape: BoxShape.circle),
            ),
            const SizedBox(width: 6),
            Text(dotLabel, style: TextStyle(fontSize: 12, color: _color)),
          ],
        ),
      ],
    );
  }
}

class _PinCard extends StatelessWidget {
  const _PinCard({
    required this.controller,
    required this.busy,
    required this.onSubmit,
    this.error,
  });

  final TextEditingController controller;
  final bool busy;
  final VoidCallback onSubmit;
  final String? error;

  @override
  Widget build(BuildContext context) {
    return Card(
      margin: const EdgeInsets.only(bottom: 12),
      child: Padding(
        padding: const EdgeInsets.all(12),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            const Text(
              'Enter the web UI PIN (stored on this phone, never hardcoded).',
              style: TextStyle(fontSize: 13, color: PkTheme.muted),
            ),
            const SizedBox(height: 8),
            TextField(
              controller: controller,
              obscureText: true,
              keyboardType: TextInputType.number,
              enabled: !busy,
              onSubmitted: (_) => onSubmit(),
              style: const TextStyle(color: PkTheme.text),
              decoration: const InputDecoration(
                labelText: 'PIN',
                isDense: true,
                border: OutlineInputBorder(),
              ),
            ),
            if (error != null) ...[
              const SizedBox(height: 6),
              Text(error!,
                  style: const TextStyle(fontSize: 12, color: PkTheme.red)),
            ],
            const SizedBox(height: 8),
            SizedBox(
              width: double.infinity,
              child: FilledButton(
                onPressed: busy ? null : onSubmit,
                child: Text(busy ? 'Signing in…' : 'Sign in'),
              ),
            ),
          ],
        ),
      ),
    );
  }
}

class _GrokToggle extends StatelessWidget {
  const _GrokToggle({
    required this.enabled,
    required this.saving,
    required this.onChanged,
    this.banner,
    this.stale = false,
  });

  final bool enabled;
  final bool saving;
  final ValueChanged<bool> onChanged;
  final String? banner;
  final bool stale;

  @override
  Widget build(BuildContext context) {
    return Card(
      margin: EdgeInsets.zero,
      child: Padding(
        padding: const EdgeInsets.fromLTRB(12, 4, 8, 10),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            SwitchListTile(
              contentPadding: EdgeInsets.zero,
              title: const Text(
                'Grok news check',
                style: TextStyle(
                    fontSize: 14,
                    fontWeight: FontWeight.w600,
                    color: PkTheme.text),
              ),
              subtitle: Text(
                enabled ? 'On' : 'Off',
                style: const TextStyle(fontSize: 12, color: PkTheme.muted),
              ),
              value: enabled,
              onChanged: saving ? null : onChanged,
              activeThumbColor: PkTheme.green,
            ),
            if (enabled && banner != null && banner!.isNotEmpty)
              Container(
                width: double.infinity,
                padding: const EdgeInsets.all(8),
                decoration: BoxDecoration(
                  color: stale
                      ? PkTheme.yellow.withValues(alpha: 0.12)
                      : PkTheme.bg,
                  borderRadius: BorderRadius.circular(6),
                  border: Border.all(
                    color: stale
                        ? PkTheme.yellow.withValues(alpha: 0.4)
                        : PkTheme.border,
                  ),
                ),
                child: Text(
                  banner!,
                  style: TextStyle(
                    fontSize: 12,
                    color: stale ? PkTheme.yellow : PkTheme.muted,
                  ),
                ),
              ),
          ],
        ),
      ),
    );
  }
}

class _ScanSection extends StatelessWidget {
  const _ScanSection({
    required this.lastScan,
    required this.statusLabel,
    required this.running,
    required this.enabled,
    required this.onScan,
    this.elapsedS,
    this.intraday,
    this.logTail = const [],
    this.marketNote,
    this.error,
  });

  final String? lastScan;
  final String statusLabel;
  final bool running;
  final bool enabled;
  final VoidCallback onScan;
  final num? elapsedS;
  final bool? intraday;
  final List<String> logTail;
  final String? marketNote;
  final String? error;

  @override
  Widget build(BuildContext context) {
    return Card(
      margin: EdgeInsets.zero,
      child: Padding(
        padding: const EdgeInsets.all(12),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            SizedBox(
              width: double.infinity,
              height: 48,
              child: FilledButton(
                onPressed: enabled ? onScan : null,
                style: FilledButton.styleFrom(
                  backgroundColor: PkTheme.green,
                  disabledBackgroundColor: PkTheme.border,
                  textStyle: const TextStyle(
                      fontSize: 16, fontWeight: FontWeight.w700),
                ),
                child: Text(running ? 'SCANNING…' : 'SCAN NOW'),
              ),
            ),
            const SizedBox(height: 10),
            Text('Last scan: ${lastScan ?? '—'}',
                style: const TextStyle(fontSize: 13, color: PkTheme.text)),
            const SizedBox(height: 2),
            Text('Status: $statusLabel',
                style: const TextStyle(fontSize: 13, color: PkTheme.text)),
            if (marketNote != null) ...[
              const SizedBox(height: 4),
              Text(marketNote!,
                  style: const TextStyle(fontSize: 11, color: PkTheme.muted)),
            ],
            if (running) ...[
              const SizedBox(height: 10),
              const LinearProgressIndicator(color: PkTheme.green, minHeight: 3),
              const SizedBox(height: 6),
              Text(
                '${elapsedS != null ? '${elapsedS!.round()}s elapsed' : 'Running'}${intraday == true ? ' (intraday)' : ''}',
                style: const TextStyle(fontSize: 12, color: PkTheme.muted),
              ),
              if (logTail.isNotEmpty) ...[
                const SizedBox(height: 6),
                Container(
                  width: double.infinity,
                  padding: const EdgeInsets.all(8),
                  decoration: BoxDecoration(
                    color: PkTheme.bg,
                    borderRadius: BorderRadius.circular(6),
                    border: Border.all(color: PkTheme.border),
                  ),
                  child: Text(
                    logTail.length <= 8
                        ? logTail.join('\n')
                        : logTail.sublist(logTail.length - 8).join('\n'),
                    style: const TextStyle(
                        fontSize: 10,
                        fontFamily: 'monospace',
                        color: PkTheme.muted),
                  ),
                ),
              ],
            ],
            if (error != null && error!.isNotEmpty) ...[
              const SizedBox(height: 8),
              Text(error!,
                  style: const TextStyle(fontSize: 12, color: PkTheme.red)),
            ],
          ],
        ),
      ),
    );
  }
}

class _UnavailableBanner extends StatelessWidget {
  const _UnavailableBanner({this.banner, this.reason});

  final String? banner;
  final String? reason;

  @override
  Widget build(BuildContext context) {
    return Padding(
      padding: const EdgeInsets.only(bottom: 12),
      child: Container(
        width: double.infinity,
        padding: const EdgeInsets.all(10),
        decoration: BoxDecoration(
          color: PkTheme.red.withValues(alpha: 0.12),
          borderRadius: BorderRadius.circular(8),
          border: Border.all(color: PkTheme.red.withValues(alpha: 0.4)),
        ),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Text(
              banner ?? 'V2 DATA UNAVAILABLE',
              style: const TextStyle(
                  fontSize: 13,
                  fontWeight: FontWeight.w700,
                  color: PkTheme.red),
            ),
            if (reason != null && reason!.isNotEmpty) ...[
              const SizedBox(height: 2),
              Text(reason!,
                  style: const TextStyle(fontSize: 12, color: PkTheme.muted)),
            ],
          ],
        ),
      ),
    );
  }
}

class _SummaryCards extends StatelessWidget {
  const _SummaryCards({this.counts});

  final ScannerCounts? counts;

  @override
  Widget build(BuildContext context) {
    String n(int? v) => v == null ? '—' : '$v';
    return Row(
      children: [
        Expanded(
            child: _CountCard(
                label: 'Qualified',
                value: n(counts?.qualified),
                color: PkTheme.green)),
        const SizedBox(width: 8),
        Expanded(
            child: _CountCard(
                label: 'Watchlist',
                value: n(counts?.watch),
                color: PkTheme.blue)),
        const SizedBox(width: 8),
        Expanded(
          child: _CountCard(
            label: 'Demoted / filtered',
            value: n(counts?.demotedFiltered),
            color: PkTheme.orange,
          ),
        ),
      ],
    );
  }
}

class _CountCard extends StatelessWidget {
  const _CountCard(
      {required this.label, required this.value, required this.color});

  final String label;
  final String value;
  final Color color;

  @override
  Widget build(BuildContext context) {
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 10),
      decoration: BoxDecoration(
        color: PkTheme.panel,
        borderRadius: BorderRadius.circular(10),
        border: Border.all(color: PkTheme.border),
      ),
      child: Column(
        children: [
          Text(
            value,
            style: TextStyle(
                fontSize: 22, fontWeight: FontWeight.w700, color: color),
          ),
          const SizedBox(height: 2),
          Text(
            label,
            textAlign: TextAlign.center,
            style: const TextStyle(
                fontSize: 10, color: PkTheme.muted, height: 1.2),
          ),
        ],
      ),
    );
  }
}

class _Filters extends StatelessWidget {
  const _Filters({
    required this.searchController,
    required this.category,
    required this.sections,
    required this.onSearch,
    required this.onCategory,
  });

  final TextEditingController searchController;
  final String category;
  final List<String> sections;
  final ValueChanged<String> onSearch;
  final ValueChanged<String> onCategory;

  @override
  Widget build(BuildContext context) {
    return Column(
      children: [
        TextField(
          controller: searchController,
          onChanged: onSearch,
          style: const TextStyle(color: PkTheme.text, fontSize: 14),
          decoration: const InputDecoration(
            isDense: true,
            prefixIcon: Icon(Icons.search, size: 18),
            hintText: 'Search symbol',
            border: OutlineInputBorder(),
          ),
        ),
        const SizedBox(height: 8),
        InputDecorator(
          decoration: const InputDecoration(
            isDense: true,
            labelText: 'Category',
            border: OutlineInputBorder(),
            contentPadding: EdgeInsets.symmetric(horizontal: 12, vertical: 4),
          ),
          child: DropdownButtonHideUnderline(
            child: DropdownButton<String>(
              isExpanded: true,
              value: category,
              dropdownColor: PkTheme.panel,
              style: const TextStyle(color: PkTheme.text, fontSize: 14),
              items: [
                const DropdownMenuItem(value: '', child: Text('All sections')),
                for (final sec in sections)
                  DropdownMenuItem(value: sec, child: Text(sec)),
                const DropdownMenuItem(
                    value: '__watchlist__',
                    child: Text('Watchlist names only')),
              ],
              onChanged: (v) => onCategory(v ?? ''),
            ),
          ),
        ),
      ],
    );
  }
}

class _ResultsTable extends StatefulWidget {
  const _ResultsTable({
    required this.rows,
    required this.onMore,
    this.regime,
    this.showGrok = false,
  });

  final List<ScannerV2Row> rows;
  final ValueChanged<ScannerV2Row> onMore;
  final String? regime;
  final bool showGrok;

  @override
  State<_ResultsTable> createState() => _ResultsTableState();
}

class _ResultsTableState extends State<_ResultsTable> {
  /// Sections whose 'Show all (N)' toggle is on. Default is top 10.
  final Set<String> _showAll = <String>{};

  @override
  Widget build(BuildContext context) {
    if (widget.rows.isEmpty) {
      return const Padding(
        padding: EdgeInsets.symmetric(vertical: 16),
        child: Center(
          child: Text('No rows match.', style: TextStyle(color: PkTheme.muted)),
        ),
      );
    }
    final groups = groupScannerRowsBySection(
      widget.rows,
      regime: widget.regime,
    );
    return Container(
      decoration: BoxDecoration(
        border: Border.all(color: PkTheme.border),
        borderRadius: BorderRadius.circular(8),
      ),
      child: Column(
        children: [
          Padding(
            padding: const EdgeInsets.fromLTRB(8, 6, 8, 6),
            child: Row(
              children: [
                const Expanded(flex: 3, child: Text('Symbol', style: _h)),
                const Expanded(flex: 3, child: Text('Pattern', style: _h)),
                const Expanded(
                    flex: 2,
                    child:
                        Text('Score', style: _h, textAlign: TextAlign.right)),
                const Expanded(
                    flex: 2,
                    child:
                        Text('Entry', style: _h, textAlign: TextAlign.right)),
                const Expanded(
                    flex: 2,
                    child: Text('Stop', style: _h, textAlign: TextAlign.right)),
                const Expanded(
                    flex: 2,
                    child:
                        Text('Target', style: _h, textAlign: TextAlign.right)),
                if (widget.showGrok)
                  const Expanded(flex: 3, child: Text('Grok news', style: _h)),
              ],
            ),
          ),
          for (final group in groups) ...[
            const Divider(height: 1),
            _GroupHeader(
              title: scannerSectionTitle(group.section),
              total: group.total,
            ),
            for (final row in group.visibleRows(
              showAll: _showAll.contains(group.section),
            )) ...[
              const Divider(height: 1),
              _ResultRow(
                row: row,
                badge: scannerBuyBadge(row, regime: widget.regime),
                showGrok: widget.showGrok,
                onMore: () => widget.onMore(row),
              ),
            ],
            if (group.total > kScannerGroupTopN)
              Align(
                alignment: Alignment.centerLeft,
                child: TextButton(
                  onPressed: () {
                    setState(() {
                      if (_showAll.contains(group.section)) {
                        _showAll.remove(group.section);
                      } else {
                        _showAll.add(group.section);
                      }
                    });
                  },
                  style: TextButton.styleFrom(
                    visualDensity: VisualDensity.compact,
                    padding: const EdgeInsets.fromLTRB(8, 0, 8, 4),
                  ),
                  child: Text(
                    _showAll.contains(group.section)
                        ? 'Show top 10'
                        : 'Show all (${group.total})',
                    style: const TextStyle(fontSize: 12),
                  ),
                ),
              ),
          ],
        ],
      ),
    );
  }
}

class _GroupHeader extends StatelessWidget {
  const _GroupHeader({required this.title, required this.total});

  final String title;
  final int total;

  @override
  Widget build(BuildContext context) {
    return Padding(
      padding: const EdgeInsets.fromLTRB(8, 8, 8, 4),
      child: Row(
        children: [
          Expanded(
            child: Text(
              title,
              style: const TextStyle(
                fontSize: 13,
                fontWeight: FontWeight.w700,
                color: PkTheme.text,
              ),
            ),
          ),
          Text(
            '$total',
            style: const TextStyle(
              fontSize: 13,
              fontWeight: FontWeight.w700,
              color: PkTheme.muted,
            ),
          ),
        ],
      ),
    );
  }
}

const _h =
    TextStyle(fontSize: 10, color: PkTheme.muted, fontWeight: FontWeight.w700);

class _ResultRow extends StatelessWidget {
  const _ResultRow({
    required this.row,
    required this.onMore,
    this.badge,
    this.showGrok = false,
  });

  final ScannerV2Row row;
  final VoidCallback onMore;
  final ScannerBuyBadge? badge;
  final bool showGrok;

  @override
  Widget build(BuildContext context) {
    return InkWell(
      onTap: onMore,
      child: Padding(
        padding: const EdgeInsets.fromLTRB(8, 8, 4, 8),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            Row(
              children: [
                Expanded(
                  flex: 3,
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Text(
                        row.symbol,
                        style: const TextStyle(
                            fontSize: 13,
                            fontWeight: FontWeight.w700,
                            color: PkTheme.text),
                      ),
                      if (badge != null) ...[
                        const SizedBox(height: 3),
                        _BuyBadge(badge: badge!),
                      ],
                      if (scannerRowStatusLine(row) != null) ...[
                        const SizedBox(height: 2),
                        Text(
                          scannerRowStatusLine(row)!,
                          style: const TextStyle(
                              fontSize: 9, color: PkTheme.muted),
                          maxLines: 1,
                          overflow: TextOverflow.ellipsis,
                        ),
                      ],
                      if (row.section != null)
                        Text(row.section!,
                            style: const TextStyle(
                                fontSize: 9, color: PkTheme.muted)),
                    ],
                  ),
                ),
                Expanded(
                  flex: 3,
                  child: Text(
                    row.pattern ?? '—',
                    style: const TextStyle(fontSize: 11, color: PkTheme.text),
                    maxLines: 2,
                    overflow: TextOverflow.ellipsis,
                  ),
                ),
                Expanded(
                  flex: 2,
                  child: Text(formatScannerValue(row.score),
                      style: _num, textAlign: TextAlign.right),
                ),
                Expanded(
                  flex: 2,
                  child: Text(formatScannerValue(row.entry),
                      style: _num, textAlign: TextAlign.right),
                ),
                Expanded(
                  flex: 2,
                  child: Text(formatScannerValue(row.stop),
                      style: _num, textAlign: TextAlign.right),
                ),
                Expanded(
                  flex: 2,
                  child: Text(formatScannerValue(row.target),
                      style: _num, textAlign: TextAlign.right),
                ),
                if (showGrok)
                  Expanded(
                    flex: 3,
                    child: _GrokBadge(
                      label: row.grokNewsLabel,
                      verified: row.grokNewsVerified,
                    ),
                  ),
              ],
            ),
            Align(
              alignment: Alignment.centerRight,
              child: TextButton(
                onPressed: onMore,
                style: TextButton.styleFrom(
                  visualDensity: VisualDensity.compact,
                  padding: const EdgeInsets.symmetric(horizontal: 8),
                ),
                child: const Text('View More', style: TextStyle(fontSize: 12)),
              ),
            ),
          ],
        ),
      ),
    );
  }
}

const _num = TextStyle(
    fontSize: 11,
    color: PkTheme.text,
    fontFeatures: [FontFeature.tabularFigures()]);

class _SettingsSection extends ConsumerWidget {
  const _SettingsSection({
    required this.open,
    required this.onToggle,
    required this.settings,
    required this.urlController,
  });

  final bool open;
  final VoidCallback onToggle;
  final ScannerUiSettingsState settings;
  final TextEditingController urlController;

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    return Card(
      margin: EdgeInsets.zero,
      child: Padding(
        padding: const EdgeInsets.all(12),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            InkWell(
              onTap: onToggle,
              child: Row(
                children: [
                  const Expanded(
                    child: Text(
                      'SCANNER SERVER',
                      style: TextStyle(
                        fontSize: 11,
                        fontWeight: FontWeight.w700,
                        color: PkTheme.muted,
                        letterSpacing: 1.2,
                      ),
                    ),
                  ),
                  Icon(open ? Icons.expand_less : Icons.expand_more,
                      color: PkTheme.muted, size: 20),
                ],
              ),
            ),
            const SizedBox(height: 6),
            Text(
              settings.baseUrl,
              style: const TextStyle(fontSize: 12, color: PkTheme.text),
            ),
            Text(
              settings.isDefaultUrl
                  ? 'Default (laptop Tailscale IP)'
                  : 'Custom override',
              style: const TextStyle(fontSize: 11, color: PkTheme.muted),
            ),
            if (open) ...[
              const SizedBox(height: 10),
              const Text(
                'Default is hardcoded to http://100.82.103.68:8765. Override only if the laptop IP changes.',
                style: TextStyle(fontSize: 12, color: PkTheme.muted),
              ),
              const SizedBox(height: 8),
              TextField(
                controller: urlController,
                style: const TextStyle(color: PkTheme.text, fontSize: 14),
                decoration: const InputDecoration(
                  isDense: true,
                  labelText: 'Server URL',
                  border: OutlineInputBorder(),
                ),
              ),
              const SizedBox(height: 8),
              Row(
                children: [
                  FilledButton(
                    onPressed: () async {
                      final err = await ref
                          .read(scannerUiSettingsProvider.notifier)
                          .setBaseUrl(urlController.text);
                      if (!context.mounted) return;
                      ScaffoldMessenger.of(context).showSnackBar(
                        SnackBar(
                            content: Text(
                                err ?? 'Saved ${urlController.text.trim()}')),
                      );
                    },
                    child: const Text('Save URL'),
                  ),
                  const SizedBox(width: 8),
                  OutlinedButton(
                    onPressed: () async {
                      await ref
                          .read(scannerUiSettingsProvider.notifier)
                          .resetBaseUrl();
                      urlController.text = ScannerUiConfig.defaultBaseUrl;
                      if (!context.mounted) return;
                      ScaffoldMessenger.of(context).showSnackBar(
                        const SnackBar(
                            content:
                                Text('Reset to default 100.82.103.68:8765')),
                      );
                    },
                    child: const Text('Reset'),
                  ),
                ],
              ),
              const SizedBox(height: 8),
              OutlinedButton(
                onPressed: settings.hasSavedPin
                    ? () async {
                        await ref
                            .read(scannerUiSettingsProvider.notifier)
                            .clearPin();
                        if (!context.mounted) return;
                        ScaffoldMessenger.of(context).showSnackBar(
                          const SnackBar(content: Text('Saved PIN cleared')),
                        );
                      }
                    : null,
                child: Text(settings.hasSavedPin
                    ? 'Clear saved PIN'
                    : 'No PIN saved on this phone'),
              ),
            ],
          ],
        ),
      ),
    );
  }
}

class _DetailsSheet extends StatelessWidget {
  const _DetailsSheet({
    required this.row,
    required this.scoreLabels,
    required this.scrollController,
    this.showGrok = false,
  });

  final ScannerV2Row row;
  final Map<String, String> scoreLabels;
  final ScrollController scrollController;
  final bool showGrok;

  @override
  Widget build(BuildContext context) {
    final title = row.company == null || row.company!.isEmpty
        ? row.symbol
        : '${row.symbol} — ${row.company}';
    return Column(
      children: [
        Padding(
          padding: const EdgeInsets.fromLTRB(8, 8, 4, 0),
          child: Column(
            children: [
              Center(
                child: Container(
                  width: 36,
                  height: 4,
                  margin: const EdgeInsets.only(bottom: 4),
                  decoration: BoxDecoration(
                    color: PkTheme.border,
                    borderRadius: BorderRadius.circular(2),
                  ),
                ),
              ),
              Row(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Expanded(
                    child: Padding(
                      padding: const EdgeInsets.fromLTRB(8, 8, 8, 0),
                      child: Text(
                        title,
                        style: const TextStyle(
                          fontSize: 18,
                          fontWeight: FontWeight.w700,
                          color: PkTheme.text,
                        ),
                      ),
                    ),
                  ),
                  IconButton(
                    tooltip: 'Close',
                    icon: const Icon(Icons.close, color: PkTheme.text),
                    onPressed: () => Navigator.of(context).pop(),
                  ),
                ],
              ),
            ],
          ),
        ),
        const Divider(height: 1),
        Expanded(
          child: ListView(
            controller: scrollController,
            padding: const EdgeInsets.fromLTRB(16, 8, 16, 32),
            children: _blocks(),
          ),
        ),
      ],
    );
  }

  List<Widget> _blocks() {
    const patternKeys = [
      'pattern',
      'pattern_name',
      'section',
      'label',
      'label_text',
      'status',
      'tier',
      'type',
      'hold',
      'hold_days',
      'condition',
      'trigger',
    ];
    const levelKeys = [
      'price_close',
      'close',
      'signal_close',
      'live',
      'live_time',
      'price_status',
      'price_label',
      'price_verified',
      'price_time_et',
      'price_source',
      'price_note',
      'entry',
      'scanner_entry',
      'stop',
      't1',
      't2',
      't1_basis',
    ];
    const trendKeys = [
      'vs_sma200',
      'rs_spy_pct',
      'rs_sector_pct',
      'rsi14',
      'from_52w_high',
      'ext_atr'
    ];
    const chaseKeys = ['chasing', 'chase_why', 'chase_rules', 'knife_flags'];
    const otherKeys = [
      'sector',
      'growth',
      'growth_verified',
      'growth_source',
      'growth_note',
      'earnings',
      'earnings_date',
      'earnings_status',
      'earnings_cell',
      'days_until',
      'crosses_hold',
      'earnings_in_score',
      'shares',
      'cost',
      'dollar_risk',
      'pct_risk',
      'risk_usd_pct',
      'size_note',
      'in_watchlist',
      'scan_time_et',
    ];

    final widgets = <Widget>[
      _kvBlock('Pattern', {
        for (final k in patternKeys)
          if (row.field(k) != null) k: row.field(k)
      }),
      _kvBlock('Qualification reasons and flags', {
        if (_present(row.raw['reasons']) != null)
          'reasons': _present(row.raw['reasons']),
        if (_present(row.raw['detail']) != null) 'detail': row.raw['detail'],
        if (_present(row.raw['flags']) != null)
          'flags': _present(row.raw['flags']),
      }),
      _scoreBlock(),
      _kvBlock('Entry, stop and targets', {
        for (final k in levelKeys)
          if (row.field(k) != null) k: row.field(k)
      }),
      _kvBlock('R:R', {
        for (final k in ['rr', 'rr1', 'rr2'])
          if (row.field(k) != null) k: row.field(k),
      }),
      _kvBlock('Trend / RS', {
        for (final k in trendKeys)
          if (row.field(k) != null) k: row.field(k)
      }),
      _kvBlock(
          'Volume', {if (row.field('rvol') != null) 'rvol': row.field('rvol')}),
      _kvBlock('Chase / extension flags', {
        for (final k in chaseKeys)
          if (row.field(k) != null) k: row.field(k),
        if (row.raw['refs'] != null) 'refs': row.raw['refs'],
        if (row.raw['ref_ema20'] != null) 'ref_ema20': row.raw['ref_ema20'],
        if (row.raw['ref_sma50'] != null) 'ref_sma50': row.raw['ref_sma50'],
      }),
      _kvBlock('Other measures', {
        for (final k in otherKeys)
          if (row.field(k) != null) k: row.field(k)
      }),
    ];
    if (showGrok) {
      final gn = row.grokNews;
      if (gn == null) {
        widgets.add(
          const Padding(
            padding: EdgeInsets.only(top: 12),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(
                  'Grok news (catalyst scanner)',
                  style: TextStyle(
                    fontSize: 14,
                    fontWeight: FontWeight.w700,
                    color: PkTheme.text,
                  ),
                ),
                SizedBox(height: 6),
                Text(
                  'No Grok news data for this symbol',
                  style: TextStyle(fontSize: 12, color: PkTheme.muted),
                ),
              ],
            ),
          ),
        );
      } else {
        const keys = [
          'decision',
          'catalyst_label',
          'catalyst_verified',
          'verification',
          'gate',
          'reasons',
          'flags',
          'quality',
          'earliness',
        ];
        final news = <String, dynamic>{
          for (final k in keys)
            if (gn[k] != null && gn[k] != '') k: gn[k],
        };
        if (gn['buzz'] != null) news['buzz'] = gn['buzz'];
        widgets.add(_kvBlock('Grok news (catalyst scanner)', news));
      }
    }
    if (row.raw['vplan'] is Map) {
      widgets.add(_kvBlock('Verified plan (vplan)',
          Map<String, dynamic>.from(row.raw['vplan'] as Map)));
    }
    return widgets;
  }

  Widget _scoreBlock() {
    final score = <String, dynamic>{};
    if (row.field('score') != null) score['score'] = row.field('score');
    for (final k in [
      's_hist',
      's_trend',
      's_vol',
      's_dist',
      's_rr',
      's_mkt',
      's_ext',
      's_knife',
      'tier_rank'
    ]) {
      final v = row.field(k);
      if (v == null) continue;
      final label = scoreLabels[k];
      score[label != null ? '$k ($label)' : k] = v;
    }
    return _kvBlock('Score breakdown', score);
  }

  Widget _kvBlock(String title, Map<String, dynamic> values) {
    final entries = <MapEntry<String, String>>[];
    values.forEach((k, v) {
      final shown = _present(v);
      if (shown == null) return;
      if (shown is Map ||
          (shown is List && shown.isNotEmpty && shown.first is Map)) {
        entries.add(
            MapEntry(k, const JsonEncoder.withIndent('  ').convert(shown)));
      } else if (shown is List) {
        entries.add(MapEntry(k, shown.join('; ')));
      } else {
        entries.add(MapEntry(k, shown.toString()));
      }
    });
    if (entries.isEmpty) return const SizedBox.shrink();
    return Padding(
      padding: const EdgeInsets.only(top: 12),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Text(title,
              style: const TextStyle(
                  fontSize: 14,
                  fontWeight: FontWeight.w700,
                  color: PkTheme.text)),
          const SizedBox(height: 6),
          for (final e in entries)
            Padding(
              padding: const EdgeInsets.only(bottom: 6),
              child: Row(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  SizedBox(
                    width: 140,
                    child: Text(e.key,
                        style: const TextStyle(
                            fontSize: 12, color: PkTheme.muted)),
                  ),
                  Expanded(
                    child: Text(e.value,
                        style:
                            const TextStyle(fontSize: 12, color: PkTheme.text)),
                  ),
                ],
              ),
            ),
        ],
      ),
    );
  }
}

dynamic _present(dynamic v) {
  if (v == null || v == '') return null;
  if (v is List && v.isEmpty) return null;
  return v;
}

class _BuyBadge extends StatelessWidget {
  const _BuyBadge({required this.badge});

  final ScannerBuyBadge badge;

  @override
  Widget build(BuildContext context) {
    final color = switch (badge) {
      ScannerBuyBadge.readyToBuy => PkTheme.green,
      ScannerBuyBadge.waitForEntry => PkTheme.yellow,
      ScannerBuyBadge.priceNotLive => PkTheme.blue,
    };
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 6, vertical: 2),
      decoration: BoxDecoration(
        color: color.withValues(alpha: 0.18),
        borderRadius: BorderRadius.circular(4),
        border: Border.all(color: color),
      ),
      child: Text(
        badge.label,
        style: TextStyle(
          fontSize: 9,
          fontWeight: FontWeight.w700,
          color: color,
          letterSpacing: 0.3,
        ),
      ),
    );
  }
}

class _GrokBadge extends StatelessWidget {
  const _GrokBadge({this.label, this.verified});

  final String? label;
  final bool? verified;

  @override
  Widget build(BuildContext context) {
    if (label == null || label!.isEmpty) {
      return const Text('—',
          style: TextStyle(fontSize: 11, color: PkTheme.muted));
    }
    final color = verified == true
        ? PkTheme.green
        : (verified == false ? PkTheme.yellow : PkTheme.muted);
    final tag =
        verified == true ? 'verified' : (verified == false ? 'unverified' : '');
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Text(
          label!,
          style: TextStyle(
              fontSize: 11, fontWeight: FontWeight.w600, color: color),
          maxLines: 2,
          overflow: TextOverflow.ellipsis,
        ),
        if (tag.isNotEmpty)
          Text(tag, style: TextStyle(fontSize: 9, color: color)),
      ],
    );
  }
}
