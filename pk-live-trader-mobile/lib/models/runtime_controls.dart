class RuntimeControls {
  const RuntimeControls({
    required this.scanningEnabled,
    required this.telegramEnabled,
    required this.autoExecutionEnabled,
    required this.executionMode,
    required this.backgroundHydrationEnabled,
    required this.backgroundHydrationPending,
    this.killSwitchActive = false,
    this.bearishAssistMode = 'LONG_ONLY',
    this.source = const {},
  });

  final bool scanningEnabled;
  final bool telegramEnabled;
  final bool autoExecutionEnabled;
  final String executionMode;
  final bool backgroundHydrationEnabled;
  final int backgroundHydrationPending;
  final bool killSwitchActive;
  final String bearishAssistMode;

  /// Keys the backend actually sent. Absent keys stay unreported.
  final Map<String, dynamic> source;

  bool? reportedBool(String key) {
    if (!source.containsKey(key)) return null;
    final value = source[key];
    return value is bool ? value : null;
  }

  String reportedText(String key) {
    if (!source.containsKey(key)) return '—';
    final value = source[key];
    if (value is String && value.trim().isNotEmpty) return value;
    return '—';
  }

  String reportedOnOff(String key) {
    final value = reportedBool(key);
    if (value == null) return '—';
    return value ? 'ON' : 'OFF';
  }

  /// PUT ASSIST is on only when the backend sent LONG_PLUS_PUT_ASSIST.
  String reportedPutAssist() {
    final mode = reportedText('bearishAssistMode');
    if (mode == '—') return '—';
    if (mode == 'LONG_PLUS_PUT_ASSIST') return 'ON';
    if (mode == 'LONG_ONLY') return 'OFF';
    return mode;
  }

  bool get paperResearch => executionMode == 'PAPER_RESEARCH';

  /// True when the last confirmed payload has execution on.
  bool get executionEngaged =>
      autoExecutionEnabled ||
      (executionMode.isNotEmpty && executionMode.toUpperCase() != 'OFF');

  /// Execution state. This is not the broker profile.
  String get autoExecutionLabel => autoExecutionEnabled ? 'AUTO ON' : 'AUTO OFF';

  bool get putAssistEnabled => bearishAssistMode == 'LONG_PLUS_PUT_ASSIST';

  RuntimeControls copyWith({
    bool? scanningEnabled,
    bool? telegramEnabled,
    bool? autoExecutionEnabled,
    String? executionMode,
    bool? backgroundHydrationEnabled,
    int? backgroundHydrationPending,
    bool? killSwitchActive,
    String? bearishAssistMode,
  }) {
    final next = Map<String, dynamic>.from(source);
    if (scanningEnabled != null) next['scanningEnabled'] = scanningEnabled;
    if (telegramEnabled != null) next['telegramEnabled'] = telegramEnabled;
    if (autoExecutionEnabled != null) {
      next['autoExecutionEnabled'] = autoExecutionEnabled;
    }
    if (executionMode != null) next['executionMode'] = executionMode;
    if (backgroundHydrationEnabled != null) {
      next['backgroundHydrationEnabled'] = backgroundHydrationEnabled;
    }
    if (backgroundHydrationPending != null) {
      next['backgroundHydrationPending'] = backgroundHydrationPending;
    }
    if (killSwitchActive != null) next['killSwitchActive'] = killSwitchActive;
    if (bearishAssistMode != null) next['bearishAssistMode'] = bearishAssistMode;
    return RuntimeControls(
      scanningEnabled: scanningEnabled ?? this.scanningEnabled,
      telegramEnabled: telegramEnabled ?? this.telegramEnabled,
      autoExecutionEnabled: autoExecutionEnabled ?? this.autoExecutionEnabled,
      executionMode: executionMode ?? this.executionMode,
      backgroundHydrationEnabled:
          backgroundHydrationEnabled ?? this.backgroundHydrationEnabled,
      backgroundHydrationPending:
          backgroundHydrationPending ?? this.backgroundHydrationPending,
      killSwitchActive: killSwitchActive ?? this.killSwitchActive,
      bearishAssistMode: bearishAssistMode ?? this.bearishAssistMode,
      source: next,
    );
  }

  /// Applies only keys present in a scanning or runtime response.
  RuntimeControls applyConfirmed(Map<String, dynamic> json) {
    bool keepBool(String key, bool current) {
      if (!json.containsKey(key)) return current;
      final value = json[key];
      return value is bool ? value : current;
    }

    final mode = json['executionMode'];
    final assist = json['bearishAssistMode'];
    return RuntimeControls(
      scanningEnabled: keepBool('scanningEnabled', scanningEnabled),
      telegramEnabled: keepBool('telegramEnabled', telegramEnabled),
      autoExecutionEnabled: keepBool('autoExecutionEnabled', autoExecutionEnabled),
      executionMode: mode is String && mode.isNotEmpty ? mode : executionMode,
      backgroundHydrationEnabled:
          keepBool('backgroundHydrationEnabled', backgroundHydrationEnabled),
      backgroundHydrationPending: json['backgroundHydrationPending'] is num
          ? (json['backgroundHydrationPending'] as num).toInt()
          : backgroundHydrationPending,
      killSwitchActive: keepBool('killSwitchActive', killSwitchActive),
      bearishAssistMode:
          assist is String && assist.isNotEmpty ? assist : bearishAssistMode,
      source: {...source, ...json},
    );
  }

  factory RuntimeControls.fromJson(Map<String, dynamic> j) => RuntimeControls(
        scanningEnabled: j['scanningEnabled'] as bool? ?? false,
        telegramEnabled: j['telegramEnabled'] as bool? ?? false,
        autoExecutionEnabled: j['autoExecutionEnabled'] as bool? ?? false,
        executionMode: j['executionMode'] as String? ?? 'OFF',
        backgroundHydrationEnabled:
            j['backgroundHydrationEnabled'] as bool? ?? false,
        backgroundHydrationPending:
            (j['backgroundHydrationPending'] as num?)?.toInt() ?? 0,
        killSwitchActive: j['killSwitchActive'] as bool? ?? false,
        bearishAssistMode:
            j['bearishAssistMode'] as String? ?? 'LONG_ONLY',
        source: Map<String, dynamic>.from(j),
      );

  Map<String, dynamic> toPatchJson() => {
        'scanningEnabled': scanningEnabled,
        'telegramEnabled': telegramEnabled,
        'autoExecutionEnabled': autoExecutionEnabled,
        'executionMode': executionMode,
        'backgroundHydrationEnabled': backgroundHydrationEnabled,
        'bearishAssistMode': bearishAssistMode,
      };
}
