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

/// How a quote move should be labeled.
/// Only CURRENT or LIVE freshness is colored as a market move.
class SessionMoveLabel {
  const SessionMoveLabel({
    required this.live,
    required this.lastSession,
    required this.text,
  });

  final bool live;
  final bool lastSession;
  final String text;
}

SessionMoveLabel sessionMoveLabel({
  required double? changePercent,
  required bool? marketClosed,
  required String freshness,
  bool? quoteStale,
}) {
  final label = freshness.trim().toUpperCase();
  final lastSession = marketClosed == true ||
      label == 'LAST_SESSION_CLOSE' ||
      label == 'MARKET_CLOSED';
  final liveFresh = (label == 'CURRENT' || label == 'LIVE') &&
      quoteStale != true &&
      !lastSession;
  if (liveFresh) {
    return SessionMoveLabel(live: true, lastSession: false, text: formatPct(changePercent));
  }
  if (lastSession) {
    if (changePercent == null || changePercent == 0) {
      final text = label == 'LAST_SESSION_CLOSE' ? 'Last session' : 'Market closed';
      return SessionMoveLabel(live: false, lastSession: true, text: text);
    }
    return SessionMoveLabel(
      live: false,
      lastSession: true,
      text: 'Last session ${formatPct(changePercent)}',
    );
  }
  if (changePercent == null || changePercent == 0) {
    return SessionMoveLabel(
      live: false,
      lastSession: false,
      text: label.isEmpty || label == 'CURRENT' || label == 'LIVE' ? 'Not live' : label,
    );
  }
  final prefix = label.isEmpty || label == 'CURRENT' || label == 'LIVE' ? 'Not live' : label;
  return SessionMoveLabel(
    live: false,
    lastSession: false,
    text: '$prefix ${formatPct(changePercent)}',
  );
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
