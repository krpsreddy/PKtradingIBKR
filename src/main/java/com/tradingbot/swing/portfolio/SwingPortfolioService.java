package com.tradingbot.swing.portfolio;

import com.tradingbot.swing.scanner.DailySwingScannerService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

@Service
@RequiredArgsConstructor
public class SwingPortfolioService {

    private final SwingPortfolioProperties properties;
    private final SwingPortfolioBuilder builder;
    private final DailySwingScannerService scannerService;
    private final PortfolioRiskEngine riskEngine;
    private final SectorExposureEngine sectorEngine;

    private final AtomicReference<SwingPortfolioDtos.SwingPortfolioResponseDto> cache =
            new AtomicReference<>();

    public SwingPortfolioDtos.SwingPortfolioResponseDto portfolio(Double capitalOverride) {
        if (capitalOverride != null) {
            return rebuild(capitalOverride);
        }
        SwingPortfolioDtos.SwingPortfolioResponseDto c = cache.get();
        return c != null ? c : rebuild(null);
    }

    public synchronized SwingPortfolioDtos.SwingPortfolioResponseDto rebuild(Double capitalOverride) {
        double capital = capitalOverride != null && capitalOverride > 0
                ? capitalOverride
                : properties.getDefaultCapital();
        var built = builder.build(
                scannerService.cachedLongs(),
                scannerService.cachedShorts(),
                capital
        );
        cache.set(built);
        return built;
    }

    public SwingPortfolioDtos.PortfolioRiskDto risk() {
        SwingPortfolioDtos.SwingPortfolioResponseDto p = portfolio(null);
        return new SwingPortfolioDtos.PortfolioRiskDto(
                p.riskScore(),
                p.riskLevel(),
                p.riskContributors(),
                p.cashPct(),
                p.positions().size()
        );
    }

    public SwingPortfolioDtos.SectorExposureDto exposure() {
        SwingPortfolioDtos.SwingPortfolioResponseDto p = portfolio(null);
        Map<String, Integer> counts = new HashMap<>();
        for (SwingPortfolioPosition pos : p.positions()) {
            counts.merge(pos.sector(), 1, Integer::sum);
        }
        return new SwingPortfolioDtos.SectorExposureDto(
                p.sectorExposurePct(),
                counts,
                properties.getMaxPositionsPerSector()
        );
    }
}
