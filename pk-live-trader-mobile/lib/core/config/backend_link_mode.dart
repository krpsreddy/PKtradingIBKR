/// How the app reaches the evolution paper backend (:8180).
enum BackendLinkMode {
  localMac,
  manual,
}

extension BackendLinkModeX on BackendLinkMode {
  String get label => switch (this) {
        BackendLinkMode.localMac => 'Laptop (Tailscale)',
        BackendLinkMode.manual => 'Manual',
      };

  String get prefValue => name;

  static BackendLinkMode fromPref(String? raw, {bool? legacyUseRemote}) {
    switch (raw) {
      case 'manual':
        return BackendLinkMode.manual;
      case 'localMac':
        return BackendLinkMode.localMac;
      // Legacy prefs
      case 'local':
      case 'tailscale':
      case 'zerotier':
        return BackendLinkMode.localMac;
      default:
        if (legacyUseRemote == true) return BackendLinkMode.localMac;
        return BackendLinkMode.localMac;
    }
  }
}
