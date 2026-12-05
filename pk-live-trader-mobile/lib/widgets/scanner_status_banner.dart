import 'package:flutter/material.dart';

import '../core/theme/pk_theme.dart';

class ScannerStatusBanner extends StatelessWidget {
  const ScannerStatusBanner({
    super.key,
    this.scannerError,
    this.stale = false,
    this.marketClosed = false,
  });

  final String? scannerError;
  final bool stale;
  final bool marketClosed;

  @override
  Widget build(BuildContext context) {
    final lines = <String>[
      if (scannerError != null) scannerError!,
      if (stale) 'Scanner response stale',
      if (marketClosed) 'Market closed',
    ];
    if (lines.isEmpty) return const SizedBox.shrink();
    return Padding(
      padding: const EdgeInsets.only(bottom: 8),
      child: Wrap(
        spacing: 6,
        runSpacing: 4,
        children: [
          for (final line in lines)
            Container(
              padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 4),
              decoration: BoxDecoration(
                color: PkTheme.orange.withValues(alpha: 0.15),
                borderRadius: BorderRadius.circular(4),
              ),
              child: Text(
                line,
                style: const TextStyle(fontSize: 11, fontWeight: FontWeight.w700, color: PkTheme.orange),
              ),
            ),
        ],
      ),
    );
  }
}
