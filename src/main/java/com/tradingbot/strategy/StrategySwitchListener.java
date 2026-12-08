package com.tradingbot.strategy;

/** Notified after the active strategy changes, so a strategy can stop queuing new work. */
public interface StrategySwitchListener {

    void onStrategySwitch(String fromStrategyId, String toStrategyId);
}