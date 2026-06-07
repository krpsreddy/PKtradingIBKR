import 'app_config.dart';
import 'backend_endpoint_probe.dart';
import 'backend_link_mode.dart';

class ResolveResult {
  const ResolveResult({
    required this.apiBase,
    required this.linkMode,
  });

  final String apiBase;
  final BackendLinkMode linkMode;
}

/// Find a backend URL the device can reach for the selected link mode.
Future<ResolveResult?> resolveReachableEndpoint({
  required BackendLinkMode linkMode,
  String? manualApiBase,
}) async {
  switch (linkMode) {
    case BackendLinkMode.manual:
      final base = manualApiBase ?? AppConfig.defaultLocalBase;
      if (await probeBackend(base) == null) {
        return ResolveResult(apiBase: base, linkMode: BackendLinkMode.manual);
      }
      return null;
    case BackendLinkMode.localMac:
      final base = AppConfig.localMacLanApiBase;
      if (await probeBackend(base) == null) {
        return ResolveResult(apiBase: base, linkMode: BackendLinkMode.localMac);
      }
      return null;
  }
}
