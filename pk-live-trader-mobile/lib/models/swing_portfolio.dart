class SwingPortfolioPosition {
  const SwingPortfolioPosition({
    required this.symbol,
    this.side = 'LONG',
    this.sector = 'OTHER',
    this.trendGrade = '—',
    this.entryGrade = '—',
    this.operationalAction = '',
    this.positionScore = 0,
    this.allocationPct = 0,
    this.allocationCapital = 0,
    this.expectedMove = '—',
    this.expectedHold = '—',
    this.watchlistOnly = false,
  });

  final String symbol;
  final String side;
  final String sector;
  final String trendGrade;
  final String entryGrade;
  final String operationalAction;
  final int positionScore;
  final double allocationPct;
  final double allocationCapital;
  final String expectedMove;
  final String expectedHold;
  final bool watchlistOnly;

  factory SwingPortfolioPosition.fromJson(Map<String, dynamic> json) {
    return SwingPortfolioPosition(
      symbol: json['symbol'] as String? ?? '',
      side: json['side'] as String? ?? 'LONG',
      sector: json['sector'] as String? ?? 'OTHER',
      trendGrade: json['trendGrade'] as String? ?? '—',
      entryGrade: json['entryGrade'] as String? ?? '—',
      operationalAction: json['operationalAction'] as String? ?? '',
      positionScore: (json['positionScore'] as num?)?.toInt() ?? 0,
      allocationPct: (json['allocationPct'] as num?)?.toDouble() ?? 0,
      allocationCapital: (json['allocationCapital'] as num?)?.toDouble() ?? 0,
      expectedMove: json['expectedMove'] as String? ?? '—',
      expectedHold: json['expectedHold'] as String? ?? '—',
      watchlistOnly: json['watchlistOnly'] as bool? ?? false,
    );
  }
}

class SwingPortfolioSnapshot {
  const SwingPortfolioSnapshot({
    this.capital = 25000,
    this.cashPct = 100,
    this.investedPct = 0,
    this.portfolioConfidence = 0,
    this.riskScore = 0,
    this.riskLevel = 'LOW',
    this.positions = const [],
    this.sectorExposurePct = const {},
  });

  final double capital;
  final double cashPct;
  final double investedPct;
  final int portfolioConfidence;
  final int riskScore;
  final String riskLevel;
  final List<SwingPortfolioPosition> positions;
  final Map<String, double> sectorExposurePct;

  factory SwingPortfolioSnapshot.fromJson(Map<String, dynamic> json) {
    final posRaw = json['positions'];
    final positions = posRaw is List
        ? posRaw
            .whereType<Map<String, dynamic>>()
            .map(SwingPortfolioPosition.fromJson)
            .where((p) => !p.watchlistOnly)
            .toList()
        : <SwingPortfolioPosition>[];

    final expRaw = json['sectorExposurePct'];
    final exposure = <String, double>{};
    if (expRaw is Map) {
      expRaw.forEach((k, v) {
        if (v is num) exposure[k.toString()] = v.toDouble();
      });
    }

    return SwingPortfolioSnapshot(
      capital: (json['capital'] as num?)?.toDouble() ?? 25000,
      cashPct: (json['cashPct'] as num?)?.toDouble() ?? 0,
      investedPct: (json['investedPct'] as num?)?.toDouble() ?? 0,
      portfolioConfidence: (json['portfolioConfidence'] as num?)?.toInt() ?? 0,
      riskScore: (json['riskScore'] as num?)?.toInt() ?? 0,
      riskLevel: json['riskLevel'] as String? ?? 'LOW',
      positions: positions,
      sectorExposurePct: exposure,
    );
  }
}
