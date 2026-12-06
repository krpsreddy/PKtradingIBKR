import '../core/util/formatters.dart';
import 'paper_position.dart';

/// How a position price should be read. Missing fields stay unavailable.
class MarkProvenance {
  const MarkProvenance({
    required this.caption,
    required this.live,
    required this.candleClose,
    required this.stale,
  });

  final String caption;
  final bool live;
  final bool candleClose;
  final bool stale;

  static MarkProvenance from(PaperPosition position) {
    final source = position.markSource?.trim() ?? '';
    final fresh = position.markFreshness?.trim() ?? '';
    if (source.isEmpty && fresh.isEmpty) {
      return const MarkProvenance(
        caption: 'Mark source unavailable',
        live: false,
        candleClose: false,
        stale: false,
      );
    }
    final sourceKey = source.toUpperCase();
    final freshKey = fresh.toUpperCase();
    final stale = freshKey == 'STALE' ||
        freshKey == 'UNAVAILABLE' ||
        sourceKey == 'UNAVAILABLE' ||
        sourceKey == 'STALE';
    final candle = !stale &&
        (sourceKey.contains('CANDLE') ||
            sourceKey.contains('CLOSE') ||
            sourceKey == 'LAST_COMPLETED_BAR' ||
            sourceKey == 'BAR_CLOSE');
    final live = !stale &&
        !candle &&
        (sourceKey.contains('IBKR') || freshKey == 'LIVE' || freshKey == 'CURRENT');
    final asOf = position.markAsOfEpochMs;
    final when = asOf == null ? '' : ' · ${formatDateTimeMs(asOf)}';
    if (stale) {
      final name = fresh.isEmpty ? source : fresh;
      return MarkProvenance(
        caption: 'Stale mark · $name$when',
        live: false,
        candleClose: false,
        stale: true,
      );
    }
    if (candle) {
      return MarkProvenance(
        caption: 'Candle close. Not a live price.$when',
        live: false,
        candleClose: true,
        stale: false,
      );
    }
    if (live) {
      return MarkProvenance(
        caption: 'Live IBKR mark$when',
        live: true,
        candleClose: false,
        stale: false,
      );
    }
    return MarkProvenance(
      caption: source.isEmpty ? fresh : source,
      live: false,
      candleClose: false,
      stale: false,
    );
  }
}
