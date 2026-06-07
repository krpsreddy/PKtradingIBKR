package com.tradingbot.swing.scanner;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/swing")
@RequiredArgsConstructor
public class SwingScannerController {

    private final SwingScannerService swingScannerService;

    @GetMapping("/scanner")
    public SwingScannerDtos.SwingScannerSnapshotDto scanner() {
        return swingScannerService.snapshot();
    }

    @PostMapping("/scanner/refresh")
    public SwingScannerDtos.SwingScannerSnapshotDto refresh() {
        return swingScannerService.refresh();
    }
}
