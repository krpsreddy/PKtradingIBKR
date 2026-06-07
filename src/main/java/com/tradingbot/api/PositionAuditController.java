package com.tradingbot.api;

import com.tradingbot.execution.PositionAuditDtos;
import com.tradingbot.execution.PositionAuditService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/execution")
@RequiredArgsConstructor
public class PositionAuditController {

    private final PositionAuditService positionAuditService;

    @GetMapping("/position-audit/{symbol}")
    public ResponseEntity<PositionAuditDtos.PositionAuditDto> positionAudit(@PathVariable String symbol) {
        return positionAuditService.audit(symbol)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }
}
