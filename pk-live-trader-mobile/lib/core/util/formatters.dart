import 'package:intl/intl.dart';

String formatPrice(double? v) {
  if (v == null || v.isNaN) return '—';
  return '\$${v.toStringAsFixed(2)}';
}

String formatPct(double? pct) {
  if (pct == null || pct.isNaN) return '—';
  final sign = pct > 0 ? '+' : '';
  return '$sign${pct.toStringAsFixed(2)}%';
}

String formatR(num? v) {
  if (v == null) return '—';
  return v.toStringAsFixed(3);
}

/// Dashboard numbers. Zero is shown only for an AVAILABLE snapshot.
String dashboardNumber(num? value, String? snapshotStatus, String Function(num value) format) {
  if (snapshotStatus == 'UNAVAILABLE' || value == null) return '—';
  if (value == 0 && snapshotStatus != 'AVAILABLE') return '—';
  return format(value);
}

String excursionCaption(String name, String? unit) {
  switch (unit) {
    case 'R':
      return '$name (R)';
    case 'ENTRY_PRICE_FRACTION':
      return '$name (entry-price fraction)';
    case null:
    case '':
      return name;
    default:
      return '$name ($unit)';
  }
}

String formatUsd(double? v) {
  if (v == null || v.isNaN) return '—';
  final sign = v >= 0 ? '+' : '';
  return '$sign\$${v.abs().toStringAsFixed(2)}';
}

String formatRegimeLabel(String raw) {
  return raw.replaceAll('_', ' ').toLowerCase().split(' ').map((w) {
    if (w.isEmpty) return w;
    return '${w[0].toUpperCase()}${w.substring(1)}';
  }).join(' ');
}

String formatTimeMs(int? ms) {
  if (ms == null) return '';
  return DateFormat.Hm().format(DateTime.fromMillisecondsSinceEpoch(ms));
}

String formatDateTimeMs(int? ms) {
  if (ms == null || ms <= 0) return '—';
  return DateFormat('yyyy-MM-dd HH:mm').format(DateTime.fromMillisecondsSinceEpoch(ms));
}

String formatLifecycleLabel(String? raw) {
  if (raw == null || raw.isEmpty) return '—';
  return raw.replaceAll('_', ' ');
}
