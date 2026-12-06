package com.tradingbot.scanner.contract;

import java.util.List;

/** A pattern family. Detection code stays in the pattern implementation. */
public interface PatternDefinition {

    String id();

    String version();

    String description();

    List<String> requiredInputs();

    List<String> timeframes();

    List<String> applicableRegimes();

    String entryConditions();

    String invalidationConditions();

    String riskRequirements();
}
