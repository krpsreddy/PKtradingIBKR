package com.tradingbot.swing.validation;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/swing/validation")
@RequiredArgsConstructor
public class SwingValidationController {

    private final SwingValidationAggregationService aggregationService;
    private final SwingValidationFeedbackService feedbackService;

    @GetMapping("/summary")
    public SwingValidationDtos.SwingValidationSummaryDto summary(
            @RequestParam(defaultValue = "30") int days
    ) {
        return aggregationService.summary(days);
    }

    @GetMapping("/regimes")
    public List<SwingValidationDtos.SwingBucketStatsDto> regimes(
            @RequestParam(defaultValue = "90") int days
    ) {
        return aggregationService.byRegime(days);
    }

    @GetMapping("/entry-grades")
    public List<SwingValidationDtos.SwingBucketStatsDto> entryGrades(
            @RequestParam(defaultValue = "30") int days
    ) {
        return aggregationService.byEntryGrade(days);
    }

    @GetMapping("/actions")
    public List<SwingValidationDtos.SwingBucketStatsDto> actions(
            @RequestParam(defaultValue = "30") int days
    ) {
        return aggregationService.byAction(days);
    }

    @GetMapping("/dashboard")
    public SwingValidationDtos.SwingValidationDashboardDto dashboard(
            @RequestParam(defaultValue = "30") int days
    ) {
        return aggregationService.dashboard(days);
    }

    @GetMapping("/feedback")
    public List<SwingValidationDtos.SwingRegimeFeedbackDto> feedback(
            @RequestParam(defaultValue = "90") int days
    ) {
        return feedbackService.regimeFeedback(days);
    }
}
