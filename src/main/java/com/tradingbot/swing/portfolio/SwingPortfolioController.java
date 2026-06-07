package com.tradingbot.swing.portfolio;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/swing/portfolio")
@RequiredArgsConstructor
public class SwingPortfolioController {

    private final SwingPortfolioService portfolioService;

    @GetMapping
    public SwingPortfolioDtos.SwingPortfolioResponseDto portfolio(
            @RequestParam(required = false) Double capital
    ) {
        return portfolioService.portfolio(capital);
    }

    @GetMapping("/risk")
    public SwingPortfolioDtos.PortfolioRiskDto risk() {
        return portfolioService.risk();
    }

    @GetMapping("/exposure")
    public SwingPortfolioDtos.SectorExposureDto exposure() {
        return portfolioService.exposure();
    }

    @PostMapping("/rebuild")
    public SwingPortfolioDtos.SwingPortfolioResponseDto rebuild(
            @RequestParam(required = false) Double capital
    ) {
        return portfolioService.rebuild(capital);
    }
}
