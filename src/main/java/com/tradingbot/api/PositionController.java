package com.tradingbot.api;

import com.tradingbot.api.dto.PaperExecutionDtos;
import com.tradingbot.api.dto.PositionExitDtos;
import com.tradingbot.paper.ActivePositionViewService;
import com.tradingbot.paper.PaperPositionExitService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/** Phase 239 — manual IBKR paper exits from mobile / API. */
@RestController
@RequestMapping("/api/positions")
@RequiredArgsConstructor
public class PositionController {

    private final PaperPositionExitService exitService;
    private final ActivePositionViewService activePositionViewService;

    @PostMapping("/{id}/exit-market")
    public PaperExecutionDtos.PaperExecutionRecordDto exitMarket(@PathVariable Long id) {
        return activePositionViewService.enrich(exitService.exitMarket(id));
    }

    @PostMapping("/{id}/exit-limit")
    public PaperExecutionDtos.PaperExecutionRecordDto exitLimit(
            @PathVariable Long id,
            @RequestBody PositionExitDtos.ExitLimitRequest request) {
        if (request == null || request.limitPrice() == null) {
            throw new IllegalArgumentException("limitPrice required");
        }
        return activePositionViewService.enrich(exitService.exitLimit(id, request.limitPrice()));
    }

    @PostMapping("/{id}/exit-cancel")
    public PaperExecutionDtos.PaperExecutionRecordDto cancelExit(@PathVariable Long id) {
        return activePositionViewService.enrich(exitService.cancelExitOrder(id));
    }
}
