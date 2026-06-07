package com.tradingbot.api;

import com.tradingbot.system.DatabaseConnectivityService;
import com.tradingbot.system.DbTestResult;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/system")
@RequiredArgsConstructor
public class SystemDbTestController {

    private final DatabaseConnectivityService databaseConnectivityService;

    @GetMapping("/db-test")
    public DbTestResult dbTest() {
        return databaseConnectivityService.test();
    }
}
