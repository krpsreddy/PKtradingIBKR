/// Phase 233 — active portfolio slot on Monitor.
class CurrentPositionSlot {
  const CurrentPositionSlot({
    required this.symbol,
    required this.regime,
    this.entryPrice,
    this.fillPrice,
    this.currentPrice,
    this.unrealizedPnL,
    this.unrealizedPnLPercent,
    this.daysOpen = 0,
    this.entryPriceSource,
    this.telegramEntryAlertSent = false,
    this.executionSource,
    this.orderStatus,
    this.brokerOrderId,
    this.limitPrice,
  });

  final String symbol;
  final String regime;
  final double? entryPrice;
  final double? fillPrice;
  final double? currentPrice;
  final double? unrealizedPnL;
  final double? unrealizedPnLPercent;
  final int daysOpen;
  final String? entryPriceSource;
  final bool telegramEntryAlertSent;
  final String? executionSource;
  final String? orderStatus;
  final String? brokerOrderId;
  final double? limitPrice;

  factory CurrentPositionSlot.fromJson(Map<String, dynamic> j) {
    return CurrentPositionSlot(
      symbol: j['symbol'] as String? ?? '',
      regime: j['regime'] as String? ?? '',
      entryPrice: (j['entryPrice'] as num?)?.toDouble(),
      fillPrice: (j['fillPrice'] as num?)?.toDouble(),
      currentPrice: (j['currentPrice'] as num?)?.toDouble(),
      unrealizedPnL: (j['unrealizedPnL'] as num?)?.toDouble(),
      unrealizedPnLPercent: (j['unrealizedPnLPercent'] as num?)?.toDouble(),
      daysOpen: (j['daysOpen'] as num?)?.toInt() ?? 0,
      entryPriceSource: j['entryPriceSource'] as String?,
      telegramEntryAlertSent: j['telegramEntryAlertSent'] as bool? ?? false,
      executionSource: j['executionSource'] as String?,
      orderStatus: j['orderStatus'] as String?,
      brokerOrderId: j['brokerOrderId'] as String?,
      limitPrice: (j['limitPrice'] as num?)?.toDouble(),
    );
  }
}
