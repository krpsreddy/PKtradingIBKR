package com.tradingbot.strategy.daily;

import java.time.LocalDate;

/** One completed daily candle as used by daily strategies. */
public record DailyBar(LocalDate date, double open, double high, double low, double close) {
}