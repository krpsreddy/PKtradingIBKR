/// Scanner v2 web UI on the Windows laptop (Tailscale).
/// Research / decision support only. This client never places orders.
class ScannerUiConfig {
  ScannerUiConfig._();

  /// Hardcoded default: laptop Tailscale IP, port of the FastAPI web UI.
  static const String defaultBaseUrl = 'http://100.82.103.68:8765';
  static const int defaultPort = 8765;
  /// While a scan is running; idle screens do not tightly poll.
  static const Duration pollInterval = Duration(seconds: 3);
  static const Duration connectTimeout = Duration(seconds: 10);
  /// /api/status can be large; too short a timeout is shown as 'cannot reach'.
  static const Duration receiveTimeout = Duration(seconds: 45);

  static const String prefBaseUrl = 'pk_scanner_v2_base_url';
  static const String prefPin = 'pk_scanner_v2_pin';
  static const String prefSessionCookie = 'pk_scanner_v2_session_cookie';
  /// Morning Qualified rows kept on the phone so READY can be checked
  /// after an intraday run replaces /api/status. Display only.
  static const String prefMorningQualified = 'pk_scanner_v2_morning_qualified';

  static const String cookieName = 'web_ui_session';

  /// Normalize user input to `http://host:8765` (default port 8765, not 8180).
  static String? normalizeBase(String input) {
    var s = input.trim();
    if (s.isEmpty) return null;
    if (!s.contains('://')) s = 'http://$s';
    final uri = Uri.tryParse(s);
    if (uri == null || uri.host.isEmpty) return null;
    final port = uri.hasPort ? uri.port : defaultPort;
    return '${uri.scheme}://${uri.host}:$port';
  }

  static String hostPortLabel(String base) {
    final uri = Uri.tryParse(base);
    if (uri == null || uri.host.isEmpty) return base;
    final port = uri.hasPort ? uri.port : defaultPort;
    return '${uri.host}:$port';
  }
}
