import 'backend_link_mode.dart';

/// Backend URLs — paper evolution Java API on :8180 only
/// (port 4300 is the laptop dashboard UI, not used by this app).
class AppConfig {
  AppConfig._();

  /// Default preset: Windows laptop over Tailscale (Java backend).
  /// Override with --dart-define=API_BASE=... or a Manual IP in settings.
  static const String localMacLanApiBase = 'http://100.82.103.68:8180';

  static const String apiBaseOverride = String.fromEnvironment('API_BASE');

  static String get defaultLocalBase {
    if (apiBaseOverride.isNotEmpty) return apiBaseOverride;
    return localMacLanApiBase;
  }

  /// Phase 231 — viewer dashboard refresh (backend producer).
  static const Duration intradayRefreshInterval = Duration(seconds: 30);
  static const Duration positionsRefreshInterval = Duration(seconds: 30);

  /// Live marks from GET /api/quotes (IBKR ticks).
  static const Duration quotesInterval = Duration(seconds: 5);
  static const Duration monitorInterval = Duration(seconds: 15);

  @Deprecated('Use intradayRefreshInterval')
  static const Duration tier1Interval = intradayRefreshInterval;
  @Deprecated('Use intradayRefreshInterval')
  static const Duration intradayScanInterval = intradayRefreshInterval;
  @Deprecated('Use intradayRefreshInterval')
  static const Duration scannerInterval = intradayRefreshInterval;
  @Deprecated('Use monitorInterval')
  static const Duration snapshotInterval = monitorInterval;
  static const Duration marketInterval = Duration(seconds: 15);
  static const Duration tradingViewInterval = Duration(seconds: 5);

  static const int intradayRowLimit = 8;

  @Deprecated('Use intradayRowLimit')
  static const int scannerRowLimit = intradayRowLimit;
  static const int tradingViewRowLimit = 10;
  static const int topBearishLimit = 5;

  static const int paperPort = 8180;

  static String apiBaseForLink(BackendLinkMode mode, {String? manualBase}) {
    switch (mode) {
      case BackendLinkMode.localMac:
        return localMacLanApiBase;
      case BackendLinkMode.manual:
        return manualBase ?? defaultLocalBase;
    }
  }

  static String hostPortLabel(String base) {
    final uri = Uri.tryParse(base);
    if (uri == null || uri.host.isEmpty) return base;
    final port = uri.hasPort ? uri.port : paperPort;
    return '${uri.host}:$port';
  }

  static ({String label, String address, String base}) get localMacLanPreset =>
      (
        label: 'Laptop (Tailscale)',
        address: hostPortLabel(localMacLanApiBase),
        base: localMacLanApiBase,
      );

  static bool isLocalMacLanBase(String apiBase) {
    final uri = Uri.tryParse(apiBase);
    if (uri == null || uri.host.isEmpty) return false;
    return uri.host == '100.82.103.68' &&
        (uri.hasPort ? uri.port : paperPort) == paperPort;
  }

  /// Normalize user input to `http://host:8180`.
  static String? normalizeManualBase(String input,
      {int defaultPort = paperPort}) {
    var s = input.trim();
    if (s.isEmpty) return null;
    if (!s.contains('://')) s = 'http://$s';
    final uri = Uri.tryParse(s);
    if (uri == null || uri.host.isEmpty) return null;
    final port = uri.hasPort ? uri.port : defaultPort;
    return '${uri.scheme}://${uri.host}:$port';
  }
}
