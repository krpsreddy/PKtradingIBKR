package com.tradingbot.api.dto;

import java.math.BigDecimal;

public final class PositionExitDtos {

    private PositionExitDtos() {}

    public record ExitLimitRequest(BigDecimal limitPrice) {}
}
